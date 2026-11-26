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
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
                    secondary = Color(0xFFA78BFA),
                    background = Color(0xFF03050D),
                    surface = Color(0xFF0B1120)
                )
            ) {
                SpatialLiquidGlassDesktop(bridge = bridge)
            }
        }
    }
}

/**
 * Apple-style Liquid Glass surface:
 * Translucent refraction gradient + bright top-left specular rim + subtle cyan/violet chromatic edge
 */
fun Modifier.appleLiquidGlass(
    cornerRadius: Dp = 28.dp,
    tintAlpha: Float = 0.16f
): Modifier = this
    .shadow(
        elevation = 16.dp,
        shape = RoundedCornerShape(cornerRadius),
        ambientColor = Color(0x6638BDF8),
        spotColor = Color(0x66818CF8)
    )
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = tintAlpha + 0.08f),
                Color(0xFF38BDF8).copy(alpha = 0.06f),
                Color(0xFF0F172A).copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.07f)
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 800f)
        )
    )
    .border(
        width = 1.4.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                Color(0xFF7DD3FC).copy(alpha = 0.35f),
                Color(0xFFC4B5FD).copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.38f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

@Composable
fun BlurredAuroraWallpaper() {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03050F))
    ) {
        // Real GPU-blurred vibrant plasma orbs so Apple Liquid Glass visibly refracts rich color
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(56.dp)
        ) {
            val w = size.width
            val h = size.height

            val p1 = Offset(w * (0.24f + 0.10f * cos(phase)), h * (0.30f + 0.08f * sin(phase)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xCC06B6D4), Color(0x443B82F6), Color.Transparent),
                    center = p1,
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = p1
            )

            val p2 = Offset(w * (0.76f - 0.09f * sin(phase * 0.8f)), h * (0.28f + 0.09f * cos(phase * 0.8f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xCC8B5CF6), Color(0x44EC4899), Color.Transparent),
                    center = p2,
                    radius = w * 0.40f
                ),
                radius = w * 0.40f,
                center = p2
            )

            val p3 = Offset(w * (0.50f + 0.12f * cos(phase * 1.2f)), h * (0.82f - 0.07f * sin(phase * 1.2f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xBB10B981), Color(0x330EA5E9), Color.Transparent),
                    center = p3,
                    radius = w * 0.36f
                ),
                radius = w * 0.36f,
                center = p3
            )
        }

        // Crisp futuristic spatial HUD horizon rings (unblurred overlay)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.46f
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.minDimension * 0.44f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.07f),
                radius = size.minDimension * 0.62f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun HolographicAiCore(
    timeText: String,
    isListeningOrBusy: Boolean,
    statusMessage: String
) {
    val infinite = rememberInfiniteTransition(label = "core")
    val rot1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isListeningOrBusy) 2200 else 12000, easing = LinearEasing)),
        label = "rot1"
    )
    val rot2 by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(if (isListeningOrBusy) 3000 else 18000, easing = LinearEasing)),
        label = "rot2"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().scale(breathe)) {
                val strokeOuter = 3.dp.toPx()
                val strokeInner = 5.dp.toPx()

                // Outer segmented HUD ring
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color(0xFF38BDF8), Color.Transparent, Color(0xFFA78BFA), Color.Transparent, Color(0xFF38BDF8))
                    ),
                    startAngle = rot1,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                )

                // Inner counter-rotating energy arc
                val inset = 16.dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color.Transparent, Color(0xFF34D399))
                    ),
                    startAngle = rot2,
                    sweepAngle = 210f,
                    useCenter = false,
                    style = Stroke(width = strokeInner, cap = StrokeCap.Round),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2)
                )
            }

            // Center Liquid Glass Sphere
            Column(
                modifier = Modifier
                    .size(152.dp)
                    .appleLiquidGlass(cornerRadius = 999.dp, tintAlpha = 0.20f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isListeningOrBusy) Color(0xFF38BDF8) else Color(0xFF34D399))
                    )
                    Text(
                        text = if (isListeningOrBusy) "NEURAL SYNC" else "CORE ONLINE",
                        color = Color(0xFFBAE6FD),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        // Single floating holographic status capsule (replaces list logs)
        Box(
            modifier = Modifier
                .appleLiquidGlass(cornerRadius = 999.dp, tintAlpha = 0.14f)
                .padding(horizontal = 16.dp, vertical = 7.dp)
        ) {
            Text(
                text = statusMessage,
                color = Color(0xFFE0F2FE),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SpatialLiquidGlassDesktop(bridge: SystemBridge) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    val installedApps = remember { bridge.getInstalledLaunchableApps() }
    var batteryLevel by remember { mutableIntStateOf(bridge.getBatteryLevel()) }
    var volumeRatio by remember { mutableFloatStateOf(bridge.getMediaVolumeRatio()) }
    var dndActive by remember { mutableStateOf(bridge.isDndEnabled()) }
    var currentTime by remember { mutableStateOf("00:00") }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("空间中枢就绪 · 已挂载 ${installedApps.size} 个应用节点") }

    val totalFocusSeconds = 25 * 60
    var focusSeconds by remember { mutableIntStateOf(totalFocusSeconds) }
    var focusRunning by remember { mutableStateOf(false) }
    var showAppPortal by remember { mutableStateOf(false) }
    var activeMission by remember { mutableStateOf("长按语音或输入意图，直接调度硬件与应用") }

    val dockApps = remember(installedApps) { installedApps.take(7) }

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
            statusMessage = "能量环周期完成，系统通知已恢复"
        }
    }

    fun runCommand(text: String) {
        if (text.isBlank()) return
        isProcessing = true
        val result = bridge.executeNaturalLanguage(text, installedApps)
        statusMessage = result.log
        result.startFocusMinutes?.let { mins ->
            focusSeconds = mins * 60
            focusRunning = true
        }
        result.addTodoText?.let { todo ->
            activeMission = todo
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
                    statusMessage = "正在聆听空间语音指令..."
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
                    statusMessage = "语音通道已关闭"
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
        BlurredAuroraWallpaper()

        if (showAppPortal) {
            // 全息应用星阵浮层
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleLiquidGlass(cornerRadius = 999.dp)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("空间应用星阵 (${installedApps.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    GlassOrbButton(icon = Icons.Rounded.Close, label = "返回空间桌面") { showAppPortal = false }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 128.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .appleLiquidGlass(cornerRadius = 32.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(installedApps) { app ->
                        GlassAppOrb(app = app) {
                            bridge.launchApp(app.packageName)
                            statusMessage = "已启动「${app.label}」"
                            showAppPortal = false
                        }
                    }
                }
            }
        } else {
            // 16:10 空间控制台布局（非列表结构）
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 顶部：左右悬浮液态玻璃胶囊（非通栏条）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左上：硬件能量 & 音量胶囊
                    Row(
                        modifier = Modifier
                            .appleLiquidGlass(cornerRadius = 999.dp, tintAlpha = 0.18f)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                        Text("$batteryLevel%", color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        Slider(
                            value = volumeRatio,
                            onValueChange = {
                                volumeRatio = it
                                bridge.setMediaVolumeRatio(it)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF38BDF8),
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.width(120.dp).height(24.dp)
                        )
                    }

                    // 右上：系统控制胶囊组
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassOrbButton(
                            icon = Icons.Rounded.Shield,
                            label = if (dndActive) "勿扰开" else "勿扰关",
                            active = dndActive
                        ) {
                            val (_, msg) = bridge.setDoNotDisturb(!dndActive)
                            dndActive = bridge.isDndEnabled()
                            statusMessage = msg
                        }
                        GlassOrbButton(
                            icon = Icons.Rounded.Tune,
                            label = "分屏授权",
                            active = AgentAccessibilityService.instance != null
                        ) {
                            bridge.openAccessibilitySettings()
                        }
                        GlassOrbButton(
                            icon = Icons.Rounded.Home,
                            label = "设为桌面"
                        ) {
                            bridge.openHomeLauncherSettings()
                        }
                    }
                }

                // 中央空间场：左侧专注微球 + 中央全息AI核心 + 右侧当前意图胶囊
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 左翼悬浮液态玻璃：专注能量微球
                    Column(
                        modifier = Modifier
                            .width(210.dp)
                            .appleLiquidGlass(cornerRadius = 32.dp, tintAlpha = 0.16f)
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("FOCUS ORB", color = Color(0xFF7DD3FC), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.5.sp)
                        val mm = (focusSeconds / 60).toString().padStart(2, '0')
                        val ss = (focusSeconds % 60).toString().padStart(2, '0')
                        Text("$mm:$ss", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassOrbButton(
                                icon = if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                label = if (focusRunning) "暂停" else "启动",
                                active = focusRunning
                            ) { focusRunning = !focusRunning }
                            GlassOrbButton(icon = Icons.Rounded.Refresh, label = "重置") {
                                focusRunning = false
                                focusSeconds = totalFocusSeconds
                            }
                        }
                    }

                    // 中心：全息 AI Core + 悬浮意图输入胶囊
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.widthIn(max = 480.dp)
                    ) {
                        HolographicAiCore(
                            timeText = currentTime,
                            isListeningOrBusy = isProcessing,
                            statusMessage = statusMessage
                        )

                        // Apple Liquid Glass 悬浮命令输入胶囊
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleLiquidGlass(cornerRadius = 999.dp, tintAlpha = 0.22f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "语音", tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (commandText.isEmpty()) {
                                    Text(
                                        "说出或输入指令，例如“打开微信”、“触发分屏”...",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
                                    )
                                    .clickable {
                                        runCommand(commandText)
                                        commandText = ""
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "执行", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // 右翼悬浮液态玻璃：当前任务焦点卡片 + 快捷空间动作
                    Column(
                        modifier = Modifier
                            .width(220.dp)
                            .appleLiquidGlass(cornerRadius = 32.dp, tintAlpha = 0.16f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("ACTIVE NODE", color = Color(0xFFC4B5FD), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.5.sp)
                        Text(
                            text = activeMission,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOrbButton(icon = Icons.Rounded.AutoAwesome, label = "分屏") {
                                runCommand("触发分屏")
                            }
                            GlassOrbButton(icon = Icons.Rounded.Apps, label = "应用") {
                                showAppPortal = true
                            }
                        }
                    }
                }

                // 底部：Apple 风格悬浮液态玻璃 Dock
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    LazyRow(
                        modifier = Modifier
                            .appleLiquidGlass(cornerRadius = 30.dp, tintAlpha = 0.22f)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(dockApps) { app ->
                            GlassDockIcon(app = app) {
                                bridge.launchApp(app.packageName)
                                statusMessage = "已启动「${app.label}」"
                            }
                        }
                        item {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .appleLiquidGlass(cornerRadius = 16.dp, tintAlpha = 0.26f)
                                    .clickable { showAppPortal = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Apps, contentDescription = "全部应用", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassOrbButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "orbBtn")

    Row(
        modifier = Modifier
            .scale(scale)
            .appleLiquidGlass(
                cornerRadius = 999.dp,
                tintAlpha = if (active) 0.30f else 0.14f
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) Color(0xFF7DD3FC) else Color.White, modifier = Modifier.size(14.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun GlassDockIcon(app: InstalledApp, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 1.18f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "dockScale")

    Box(
        modifier = Modifier
            .scale(scale)
            .size(48.dp)
            .appleLiquidGlass(cornerRadius = 16.dp, tintAlpha = 0.20f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
            )
        } else {
            Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = Color.White)
        }
    }
}

@Composable
fun GlassAppOrb(app: InstalledApp, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "appOrb")

    Column(
        modifier = Modifier
            .scale(scale)
            .appleLiquidGlass(cornerRadius = 24.dp, tintAlpha = 0.16f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
            )
        } else {
            Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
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
