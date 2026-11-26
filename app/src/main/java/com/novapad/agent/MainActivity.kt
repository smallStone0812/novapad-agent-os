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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val bridge = SystemBridge(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    secondary = Color(0xFF818CF8),
                    background = Color(0xFF040711),
                    surface = Color(0xFF0B1120)
                )
            ) {
                NovaPadLiquidGlassScreen(bridge = bridge)
            }
        }
    }
}

fun Modifier.liquidGlass(
    cornerRadius: Dp = 24.dp,
    highlightAlpha: Float = 0.28f,
    fillAlphaTop: Float = 0.13f,
    fillAlphaBottom: Float = 0.04f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = fillAlphaTop),
                Color(0xFF1E293B).copy(alpha = 0.35f),
                Color.White.copy(alpha = fillAlphaBottom)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                Color(0xFF38BDF8).copy(alpha = 0.22f),
                Color(0xFF818CF8).copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.05f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

@Composable
fun LiquidAmbientBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030612))
    ) {
        val w = size.width
        val h = size.height

        // Fluid Cyan-Indigo Plasma Orbs
        val orb1Center = Offset(
            x = w * (0.22f + 0.08f * cos(phase)),
            y = h * (0.25f + 0.07f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x6638BDF8), Color(0x110EA5E9), Color.Transparent),
                center = orb1Center,
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.78f - 0.07f * sin(phase * 0.8f)),
            y = h * (0.72f + 0.08f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66818CF8), Color(0x186366F1), Color.Transparent),
                center = orb2Center,
                radius = w * 0.46f
            ),
            radius = w * 0.46f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.52f + 0.06f * cos(phase * 1.3f)),
            y = h * (0.85f - 0.05f * sin(phase * 1.3f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4410B981), Color.Transparent),
                center = orb3Center,
                radius = w * 0.35f
            ),
            radius = w * 0.35f,
            center = orb3Center
        )

        // Subtle HUD Micro-Grid
        val step = 64.dp.toPx()
        var x = 0f
        while (x < w) {
            drawLine(
                color = Color.White.copy(alpha = 0.025f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(
                color = Color.White.copy(alpha = 0.025f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}

@Composable
fun AnimatedAiOrb(isActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 1800 else 6000, easing = LinearEasing)
        ),
        label = "rot"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().scale(pulse)) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFF34D399), Color(0xFF22D3EE))
                ),
                startAngle = rotation,
                sweepAngle = 250f,
                useCenter = false,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isActive) Color(0xAA22D3EE) else Color(0x66818CF8),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.36f
            )
        }
        Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun NovaPadLiquidGlassScreen(bridge: SystemBridge) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    val installedApps = remember { bridge.getInstalledLaunchableApps() }
    var batteryLevel by remember { mutableIntStateOf(bridge.getBatteryLevel()) }
    var volumeRatio by remember { mutableFloatStateOf(bridge.getMediaVolumeRatio()) }
    var dndActive by remember { mutableStateOf(bridge.isDndEnabled()) }
    var currentTime by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    var logs by remember {
        mutableStateOf(
            listOf("SYS // NovaPad 液态玻璃内核已挂载 · 识别到 ${installedApps.size} 个本机能力模块")
        )
    }
    var todos by remember {
        mutableStateOf(listOf("开启无障碍服务以解锁 AI 全局分屏", "长按或语音指令直接拉起本机应用"))
    }
    val totalFocusSeconds = 25 * 60
    var focusSeconds by remember { mutableIntStateOf(totalFocusSeconds) }
    var focusRunning by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }

    val quickPrompts = remember {
        listOf(
            "开启25分钟专注模式",
            "开启勿扰模式",
            "触发分屏",
            "添加待办：体验液态玻璃桌面"
        )
    }

    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTime = sdf.format(Date())
            batteryLevel = bridge.getBatteryLevel()
            delay(15_000L)
        }
    }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000L)
            focusSeconds -= 1
        }
        if (focusRunning && focusSeconds == 0) {
            focusRunning = false
            bridge.setDoNotDisturb(false)
            dndActive = bridge.isDndEnabled()
            logs = listOf("DONE // 专注周期结束，已恢复系统通知通道") + logs
        }
    }

    fun runCommand(text: String) {
        if (text.isBlank()) return
        isProcessing = true
        val result = bridge.executeNaturalLanguage(text, installedApps)
        logs = listOf("CMD // $text → ${result.log}") + logs.take(19)
        result.startFocusMinutes?.let { mins ->
            focusSeconds = mins * 60
            focusRunning = true
        }
        result.addTodoText?.let { todo ->
            todos = listOf(todo) + todos
        }
        dndActive = bridge.isDndEnabled()
        volumeRatio = bridge.getMediaVolumeRatio()
        isProcessing = false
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
                    isProcessing = true
                    logs = listOf("MIC // 正在聆听语音指令...") + logs.take(19)
                }
                override fun onResults(results: Bundle?) {
                    isProcessing = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        runCommand(spoken)
                    }
                    recognizer.destroy()
                }
                override fun onError(error: Int) {
                    isProcessing = false
                    logs = listOf("MIC // 语音通道结束 (code=$error)") + logs.take(19)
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

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 顶部液态玻璃 HUD 状态栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 22.dp, highlightAlpha = 0.32f)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399))
                    )
                    Text(
                        "NOVAPAD OS",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        "LIQUID GLASS · ${installedApps.size} APPS",
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidPillButton(
                        text = if (showAppDrawer) "返回 HUD 桌面" else "全部应用矩阵",
                        icon = if (showAppDrawer) Icons.Rounded.Dashboard else Icons.Rounded.Apps,
                        active = showAppDrawer,
                        onClick = { showAppDrawer = !showAppDrawer }
                    )
                    LiquidPillButton(
                        text = if (dndActive) "勿扰已开" else "开启勿扰",
                        icon = Icons.Rounded.DoNotDisturbOn,
                        active = dndActive,
                        onClick = {
                            val (_, msg) = bridge.setDoNotDisturb(!dndActive)
                            dndActive = bridge.isDndEnabled()
                            logs = listOf("SYS // $msg") + logs.take(19)
                        }
                    )
                    LiquidPillButton(
                        text = "设为默认桌面",
                        icon = Icons.Rounded.Home,
                        active = false,
                        onClick = { bridge.openHomeLauncherSettings() }
                    )
                    Box(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 14.dp, fillAlphaTop = 0.1f, fillAlphaBottom = 0.03f)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "$currentTime · $batteryLevel%",
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. 中央悬浮意图命令舱
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 26.dp, highlightAlpha = 0.38f, fillAlphaTop = 0.16f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AnimatedAiOrb(isActive = isProcessing)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x55030712))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (commandText.isEmpty()) {
                            Text(
                                "输入或语音指令，如“打开微信”、“开启25分钟专注”、“触发分屏”...",
                                color = Color(0xFF94A3B8),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = commandText,
                            onValueChange = { commandText = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                runCommand(commandText)
                                commandText = ""
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    IconButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .liquidGlass(cornerRadius = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "语音", tint = Color(0xFF38BDF8))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF0EA5E9), Color(0xFF6366F1))
                                )
                            )
                            .clickable {
                                runCommand(commandText)
                                commandText = ""
                            }
                            .padding(horizontal = 20.dp, vertical = 11.dp)
                    ) {
                        Text("执行指令", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                // 快捷意图胶囊
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        Box(
                            modifier = Modifier
                                .liquidGlass(cornerRadius = 999.dp, fillAlphaTop = 0.08f, fillAlphaBottom = 0.02f)
                                .clickable { runCommand(prompt) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(prompt, color = Color(0xFFBAE6FD), fontSize = 11.sp)
                        }
                    }
                }
            }

            // 3. 主内容区：应用矩阵 OR 16:10 液态玻璃三栏 HUD
            if (showAppDrawer) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = 26.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(installedApps) { app ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "appScale")

                        Column(
                            modifier = Modifier
                                .scale(scale)
                                .liquidGlass(cornerRadius = 20.dp, fillAlphaTop = 0.11f)
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    bridge.launchApp(app.packageName)
                                    logs = listOf("APP // 已拉起「${app.label}」") + logs.take(19)
                                }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x3338BDF8)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White)
                                }
                            }
                            Text(
                                app.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 左栏：系统遥测日志
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .liquidGlass(cornerRadius = 26.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AGENT 调度总线", color = Color(0xFF7DD3FC), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("LIVE", color = Color(0xFF34D399), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(logs) { item ->
                                Text(
                                    text = item,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x44030712))
                                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                )
                            }
                        }
                    }

                    // 中栏：发光环形专注 HUD + 硬件音量滑块
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .liquidGlass(cornerRadius = 26.dp, highlightAlpha = 0.35f)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("系统专注能量环", color = Color(0xFFA5B4FC), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                        Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                            val progress = focusSeconds.toFloat() / totalFocusSeconds.toFloat()
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 10.dp.toPx()
                                drawArc(
                                    color = Color.White.copy(alpha = 0.08f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFF34D399), Color(0xFF22D3EE))
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, size.height)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val mm = (focusSeconds / 60).toString().padStart(2, '0')
                                val ss = (focusSeconds % 60).toString().padStart(2, '0')
                                Text(
                                    "$mm:$ss",
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    if (focusRunning) "ACTIVE" else "STANDBY",
                                    color = if (focusRunning) Color(0xFF34D399) else Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidPillButton(
                                text = if (focusRunning) "暂停" else "启动专注",
                                icon = if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                active = focusRunning,
                                onClick = { focusRunning = !focusRunning }
                            )
                            LiquidPillButton(
                                text = "重置",
                                icon = Icons.Rounded.Refresh,
                                active = false,
                                onClick = {
                                    focusRunning = false
                                    focusSeconds = totalFocusSeconds
                                }
                            )
                        }

                        // 硬件媒体音量实时滑块
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x44030712))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                            Slider(
                                value = volumeRatio,
                                onValueChange = {
                                    volumeRatio = it
                                    bridge.setMediaVolumeRatio(it)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF38BDF8),
                                    activeTrackColor = Color(0xFF38BDF8),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.15f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 右栏：语义待办 + 无障碍分屏入口
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .liquidGlass(cornerRadius = 26.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("语义任务栈 (${todos.size})", color = Color(0xFF34D399), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            LiquidPillButton(
                                text = "无障碍授权",
                                icon = Icons.Rounded.AccessibilityNew,
                                active = AgentAccessibilityService.instance != null,
                                onClick = { bridge.openAccessibilitySettings() }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).animateContentSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(todos) { todo ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(cornerRadius = 14.dp, fillAlphaTop = 0.08f, fillAlphaBottom = 0.02f)
                                        .clickable { todos = todos - todo }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(todo, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = "完成", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidPillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "pillScale")

    Row(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (active) Brush.horizontalGradient(listOf(Color(0x5522D3EE), Color(0x556366F1)))
                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.04f)))
            )
            .border(
                1.dp,
                if (active) Color(0xAA38BDF8) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(999.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Color(0xFF7DD3FC) else Color(0xFFE2E8F0), modifier = Modifier.size(15.dp))
        Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
