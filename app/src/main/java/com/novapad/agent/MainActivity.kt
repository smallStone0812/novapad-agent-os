package com.novapad.agent

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bridge = SystemBridge(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF6366F1),
                    background = Color(0xFF090D16),
                    surface = Color(0xFF111827)
                )
            ) {
                NovaPadLauncherScreen(bridge = bridge)
            }
        }
    }
}

@Composable
fun NovaPadLauncherScreen(bridge: SystemBridge) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf(bridge.getInstalledLaunchableApps()) }
    var batteryLevel by remember { mutableIntStateOf(bridge.getBatteryLevel()) }
    var logs by remember {
        mutableStateOf(listOf("NovaPad 原生系统桌面已就绪，已扫描本机 ${installedApps.size} 个可调度应用。"))
    }
    var todos by remember {
        mutableStateOf(listOf("在小米设置中将 NovaPad 设为默认桌面", "授予勿扰权限与无障碍服务"))
    }
    var focusSeconds by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000L)
            focusSeconds -= 1
        }
        if (focusRunning && focusSeconds == 0) {
            focusRunning = false
            bridge.setDoNotDisturb(false)
            logs = listOf("专注计时完成，已自动恢复系统通知。") + logs
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            batteryLevel = bridge.getBatteryLevel()
            delay(30_000L)
        }
    }

    fun runCommand(text: String) {
        val result = bridge.executeNaturalLanguage(text, installedApps)
        logs = listOf("[指令] $text → ${result.log}") + logs.take(19)
        result.startFocusMinutes?.let { mins ->
            focusSeconds = mins * 60
            focusRunning = true
        }
        result.addTodoText?.let { todo ->
            todos = listOf(todo) + todos
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    logs = listOf("正在聆听语音指令...") + logs.take(19)
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        commandText = spoken
                        runCommand(spoken)
                        commandText = ""
                    }
                    recognizer.destroy()
                }
                override fun onError(error: Int) {
                    logs = listOf("语音识别结束或未检测到声音 (code=$error)") + logs.take(19)
                    recognizer.destroy()
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer.startListening(intent)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1E1B4B), Color(0xFF090D16)),
                    radius = 1600f
                )
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部系统状态栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xAA111827))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF818CF8))
                Text("NovaPad Native Agent OS", fontWeight = FontWeight.SemiBold, color = Color.White, fontSize = 16.sp)
                Text("本机应用: ${installedApps.size}", color = Color(0xFF34D399), fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { showAppDrawer = !showAppDrawer }) {
                    Text(if (showAppDrawer) "返回 Agent 桌面" else "全部系统应用", color = Color(0xFFC7D2FE))
                }
                TextButton(onClick = { bridge.openHomeLauncherSettings() }) {
                    Text("设为默认桌面", color = Color(0xFF93C5FD))
                }
                Text("电量 $batteryLevel%", color = Color(0xFFE2E8F0), fontSize = 13.sp)
            }
        }

        // 中央原生语音与意图输入栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xCC111827))
                .border(1.dp, Color(0x336366F1), RoundedCornerShape(22.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                placeholder = { Text("输入或语音说出指令，如“打开微信”、“开启25分钟专注”、“增大音量”...", fontSize = 14.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (commandText.isNotBlank()) {
                        runCommand(commandText)
                        commandText = ""
                    }
                }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }) {
                Icon(Icons.Rounded.Mic, contentDescription = "语音输入", tint = Color(0xFFA5B4FC))
            }
            Button(onClick = {
                if (commandText.isNotBlank()) {
                    runCommand(commandText)
                    commandText = ""
                }
            }) {
                Text("执行")
            }
        }

        if (showAppDrawer) {
            // 本机真实安装的应用网格
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xAA111827))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(installedApps) { app ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B))
                            .clickable {
                                bridge.launchApp(app.packageName)
                                logs = listOf("已启动「${app.label}」") + logs.take(19)
                            }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(app.label, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            // 16:10 横屏三栏：系统调度日志 + 硬件专注控制 + 语义待办
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 左栏：系统执行轨迹
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xAA111827))
                        .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("系统调度日志", color = Color.White, fontWeight = FontWeight.SemiBold)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(logs) { item ->
                            Text(
                                text = item,
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F172A))
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                // 中栏：系统硬件控制 & 专注计时
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xAA111827))
                        .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("系统专注与硬件控制", color = Color(0xFFA5B4FC), fontWeight = FontWeight.SemiBold)
                    val mm = (focusSeconds / 60).toString().padStart(2, '0')
                    val ss = (focusSeconds % 60).toString().padStart(2, '0')
                    Text("$mm:$ss", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { focusRunning = !focusRunning }) {
                            Text(if (focusRunning) "暂停" else "开始专注")
                        }
                        OutlinedButton(onClick = {
                            focusRunning = false
                            focusSeconds = 25 * 60
                        }) {
                            Text("重置")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val (_, msg) = bridge.setDoNotDisturb(true)
                            logs = listOf(msg) + logs.take(19)
                        }) { Text("开启勿扰") }
                        FilledTonalButton(onClick = {
                            bridge.openAccessibilitySettings()
                        }) { Text("无障碍授权") }
                    }
                }

                // 右栏：语义待办
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xAA111827))
                        .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("语义待办 (${todos.size})", color = Color(0xFF34D399), fontWeight = FontWeight.SemiBold)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(todos) { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F172A))
                                    .clickable { todos = todos - todo }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(todo, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.Check, contentDescription = "完成", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
