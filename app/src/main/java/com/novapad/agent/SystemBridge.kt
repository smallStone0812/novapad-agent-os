package com.novapad.agent

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class InstalledApp(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap? = null
)

data class AgentActionResult(
    val success: Boolean,
    val log: String,
    val startFocusMinutes: Int? = null,
    val addTodoText: String? = null
)

class SystemBridge(private val context: Context) {

    fun getBatteryLevel(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    fun getMediaVolumeRatio(): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return cur.toFloat() / max.toFloat()
    }

    fun setMediaVolumeRatio(ratio: Float): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (ratio.coerceIn(0f, 1f) * max).toInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return target
    }

    fun isDndEnabled(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun getInstalledLaunchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos
            .map { info ->
                val bmp = try {
                    info.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                } catch (_: Exception) {
                    null
                }
                InstalledApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = bmp
                )
            }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }

    fun setDoNotDisturb(enabled: Boolean): Pair<Boolean, String> {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false to "请先在系统设置中授予 NovaPad「勿扰权限」"
        }
        val filter = if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(filter)
        return true to if (enabled) "已开启系统级勿扰模式 (DND)" else "已关闭系统级勿扰模式"
    }

    fun adjustVolume(delta: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return "媒体音量已调整至 $current / $max"
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun executeNaturalLanguage(rawInput: String, apps: List<InstalledApp>): AgentActionResult {
        val input = rawInput.trim()
        if (input.isEmpty()) return AgentActionResult(false, "请输入自然语言指令")

        if (input.contains("勿扰") || input.contains("静音") || input.contains("免打扰")) {
            val turnOff = input.contains("关闭") || input.contains("取消")
            val (_, msg) = setDoNotDisturb(!turnOff)
            return AgentActionResult(true, msg)
        }

        if (input.contains("音量")) {
            val delta = if (input.contains("小") || input.contains("降") || input.contains("低")) -1 else 1
            return AgentActionResult(true, adjustVolume(delta))
        }

        if (input.contains("分屏")) {
            val service = AgentAccessibilityService.instance
            return if (service != null && service.triggerSplitScreen()) {
                AgentActionResult(true, "已通过系统无障碍服务触发平板分屏")
            } else {
                openAccessibilitySettings()
                AgentActionResult(false, "触发分屏需要开启 NovaPad 无障碍服务，已为你跳转设置")
            }
        }

        if (input.contains("专注") || input.contains("番茄")) {
            val regex = Regex("(\\\\d+)\\\\s*分钟")
            val mins = regex.find(input)?.groupValues?.get(1)?.toIntOrNull() ?: 25
            val (dndOk, dndMsg) = setDoNotDisturb(true)
            val prefix = if (dndOk) "已开启系统勿扰并启动" else "已启动"
            return AgentActionResult(
                success = true,
                log = "$prefix ${mins} 分钟专注引擎（$dndMsg）",
                startFocusMinutes = mins
            )
        }

        if (input.contains("待办") || input.contains("提醒") || input.contains("任务")) {
            val clean = input
                .replace(Regex("^(帮我)?(添加|新建|记一下)?(待办|任务|提醒)[：: ]*"), "")
                .ifBlank { input }
            return AgentActionResult(
                success = true,
                log = "已写入本地语义待办：$clean",
                addTodoText = clean
            )
        }

        val cleanedQuery = input
            .replace(Regex("^(帮我)?(打开|启动|运行|进入)"), "")
            .trim()
            .lowercase()

        val matched = apps.firstOrNull {
            it.label.lowercase().contains(cleanedQuery) || cleanedQuery.contains(it.label.lowercase())
        }
        if (matched != null && cleanedQuery.isNotEmpty()) {
            val launched = launchApp(matched.packageName)
            return if (launched) {
                AgentActionResult(true, "已直接调用系统 Intent 拉起「${matched.label}」(${matched.packageName})")
            } else {
                AgentActionResult(false, "找到应用「${matched.label}」，但无法直接启动")
            }
        }

        return AgentActionResult(
            success = true,
            log = "未匹配到特定系统动作，已记录为语义待办：$input",
            addTodoText = input
        )
    }
}
