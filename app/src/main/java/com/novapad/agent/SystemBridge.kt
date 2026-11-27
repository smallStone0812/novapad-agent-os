package com.novapad.agent

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject

data class InstalledApp(
    val label: String,
    val packageName: String
)

class SystemBridge(private val context: Context) {

    fun getBatteryLevel(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    fun getInstalledLaunchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos
            .map { info ->
                InstalledApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName
                )
            }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getAppsJson(): String {
        val apps = getInstalledLaunchableApps()
        val arr = JSONArray()
        for (app in apps) {
            val obj = JSONObject()
            obj.put("label", app.label)
            obj.put("packageName", app.packageName)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }

    fun setDoNotDisturb(enabled: Boolean): String {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return "请先授予 NovaPad「勿扰权限」"
        }
        val filter = if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(filter)
        return if (enabled) "已开启系统级勿扰模式" else "已恢复系统通知通道"
    }

    fun adjustVolume(delta: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return "媒体音量已调至 $current / $max"
    }

    fun isAccessibilityEnabledInSettings(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(context.packageName, ignoreCase = true)
    }

    fun triggerSplitScreen(): String {
        val service = AgentAccessibilityService.instance
        if (service != null) {
            val ok = service.triggerSplitScreen()
            return if (ok) "已触发系统分屏" else "当前系统不允许从桌面直接分屏"
        }
        if (isAccessibilityEnabledInSettings()) {
            return "无障碍已开启，等待系统重新连接服务（请勿重复跳转）"
        }
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "请开启 NovaPad 无障碍服务"
    }

    fun executeNaturalLanguage(rawInput: String): String {
        val input = rawInput.trim()
        if (input.isEmpty()) return "请输入自然语言指令"

        if (input.contains("勿扰") || input.contains("静音") || input.contains("免打扰")) {
            val turnOff = input.contains("关闭") || input.contains("取消")
            return setDoNotDisturb(!turnOff)
        }
        if (input.contains("音量")) {
            val delta = if (input.contains("小") || input.contains("降") || input.contains("低")) -1 else 1
            return adjustVolume(delta)
        }
        if (input.contains("分屏")) {
            return triggerSplitScreen()
        }
        if (input.contains("设置默认桌面") || input.contains("默认桌面")) {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return "已打开默认桌面设置"
        }

        val cleanedQuery = input
            .replace(Regex("^(帮我)?(打开|启动|运行|进入)"), "")
            .trim()
            .lowercase()

        val apps = getInstalledLaunchableApps()
        val matched = apps.firstOrNull {
            it.label.lowercase().contains(cleanedQuery) || cleanedQuery.contains(it.label.lowercase())
        }
        if (matched != null && cleanedQuery.isNotEmpty()) {
            val launched = launchApp(matched.packageName)
            return if (launched) "已启动本机应用「${matched.label}」" else "无法启动「${matched.label}」"
        }

        return "神经核心已接收指令：「$input」"
    }
}
