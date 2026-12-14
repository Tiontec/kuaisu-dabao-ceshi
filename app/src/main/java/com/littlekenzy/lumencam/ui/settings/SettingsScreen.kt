package com.littlekenzy.lumencam.ui.settings

import com.littlekenzy.lumencam.designsystem.theme.ChengyingUi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.littlekenzy.lumencam.BuildConfig
import com.littlekenzy.lumencam.designsystem.components.GlassChip
import com.littlekenzy.lumencam.designsystem.components.GlassIconButton
import com.littlekenzy.lumencam.designsystem.components.LabeledSlider
import com.littlekenzy.lumencam.designsystem.glass.GlassSwitch
import com.littlekenzy.lumencam.designsystem.glass.liquidGlass
import com.littlekenzy.lumencam.domain.model.CameraCapabilities
import com.littlekenzy.lumencam.domain.model.CleanShotDuration
import com.littlekenzy.lumencam.domain.model.DeviceTier
import com.littlekenzy.lumencam.domain.model.ProcessingQuality
import com.littlekenzy.lumencam.domain.model.ShutterSoundStyle
import com.littlekenzy.lumencam.domain.model.StabilizationMode
import com.littlekenzy.lumencam.domain.model.SuperResZoomMode
import com.littlekenzy.lumencam.domain.model.ThemeMode
import com.littlekenzy.lumencam.domain.model.VideoResolution
import com.littlekenzy.lumencam.feature.eraser.data.ModelCatalog
import com.littlekenzy.lumencam.feature.eraser.data.ModelDownloadState
import com.littlekenzy.lumencam.rendering.vulkan.VulkanPreviewRenderer
import com.littlekenzy.lumencam.ui.permissions.Permissions
import com.littlekenzy.lumencam.util.ShutterSoundEngine
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    checkingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenLutStudio: () -> Unit = {},
    vm: SettingsViewModel = hiltViewModel(),
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val modelStates by vm.modelStates.collectAsStateWithLifecycle()
    val ltvPresets by vm.ltvPresets.collectAsStateWithLifecycle()
    val ltvCacheBytes by vm.ltvCacheBytes.collectAsStateWithLifecycle()
    val lutCacheBytes by vm.lutCacheBytes.collectAsStateWithLifecycle()
    val hasGitHubToken by vm.hasGitHubToken.collectAsStateWithLifecycle()
    var showCloudConsent by remember { mutableStateOf(false) }
    var showGitHubTokenDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val previewSound = remember { ShutterSoundEngine(context) }
    DisposableEffect(Unit) { onDispose { previewSound.release() } }
    LaunchedEffect(Unit) { vm.loadProfile() }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        vm.update { it.copy(geotag = r.values.any { granted -> granted }) }
    }
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(top = insets.calculateTopPadding() + 8.dp, bottom = insets.calculateBottomPadding() + 24.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack, overGpuGlass = false, tint = onSurface)
            Text("设置", style = MaterialTheme.typography.headlineSmall, color = onSurface)
        }

        Section("性能") {
            val detected = profile?.detectedTier
            Text(
                "Detected tier: ${detected?.name ?: "…"}  (score ${vm.tierScore}/100)",
                style = MaterialTheme.typography.bodyMedium, color = onSurface,
            )
            profile?.specs?.let { sp ->
                Text(
                    "${"%.1f".format(sp.totalRamMb / 1024f)} GB RAM · ${sp.cpuCores} cores${if (sp.maxCpuFreqMhz > 0) " @ ${sp.maxCpuFreqMhz} MHz" else ""} · camera HAL ${sp.bestHardwareLevel} · GLES ${sp.glesVersionMajor}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip("Auto", s.tierOverride == null, { vm.update { it.copy(tierOverride = null) } }, overGpuGlass = false, contentDescription = "画质自动")
                DeviceTier.entries.forEach { t ->
                    GlassChip(t.name.lowercase().replaceFirstChar { it.uppercase() }, s.tierOverride == t, { vm.update { it.copy(tierOverride = t) } },
                        overGpuGlass = false, contentDescription = "Quality ${t.name.lowercase()}")
                }
            }
            Text(
                "Low: 720p preview, no refraction/grain/portrait blur, Live Photo off. Mid: 1080p, refraction. High: heavy shaders (grain, sharpen, double blur).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToggleRow("Performance HUD (measured fps)", s.showPerformanceHud) { v -> vm.update { it.copy(showPerformanceHud = v) } }
        }

        Section("照片") {
            ToggleRow("实况照片", s.livePhoto) { v -> vm.update { it.copy(livePhoto = v) } }
            Text("超分辨率变焦", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuperResZoomMode.entries.forEach { mode ->
                    GlassChip(
                        text = mode.label,
                        selected = s.superResZoomMode == mode,
                        onClick = { vm.update { it.copy(superResZoomMode = mode) } },
                        overGpuGlass = false,
                        contentDescription = "Super-Resolution Zoom ${mode.label}",
                    )
                }
            }
            Text(
                "Captures a rapid handheld burst and fuses natural sub-pixel hand-shake shifts for crisp 2×–3× optical-grade digital zoom.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToggleRow("Force 100× Zoom", s.force100xZoom) { v -> vm.update { it.copy(force100xZoom = v) } }
            Text(
                "Unlocks up to 100× hybrid zoom on any phone lens (max hardware lens zoom + live GPU/Super-Res multi-frame crop for photos and video).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToggleRow("Save RAW (DNG) + JPEG in Pro mode", s.saveRawWithJpeg) { v -> vm.update { it.copy(saveRawWithJpeg = v) } }
            ToggleRow("Prefer Camera2 engine in Pro mode", s.preferCamera2) { v -> vm.update { it.copy(preferCamera2 = v) } }
            ToggleRow("前置照片镜像", s.mirrorFrontPhotos) { v -> vm.update { it.copy(mirrorFrontPhotos = v) } }
            LabeledSlider(
                "JPEG quality", s.jpegQuality.toFloat(), { v -> vm.update { it.copy(jpegQuality = v.roundToInt()) } },
                "${s.jpegQuality}", range = 70f..100f,
            )
            ToggleRow("照片添加位置信息", s.geotag) { v ->
                if (v && !Permissions.LOCATION.any { Permissions.granted(context, it) }) locationLauncher.launch(Permissions.LOCATION)
                else vm.update { it.copy(geotag = v) }
            }
        }

        Section("魔法橡皮擦与干净拍摄") {
            ToggleRow("Auto-detect distractions on open", s.eraserAutoDetect) { v ->
                vm.update { it.copy(eraserAutoDetect = v) }
            }
            Text("干净拍摄默认时长", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CleanShotDuration.entries.forEach { d ->
                    GlassChip(d.label, s.cleanShotDuration == d, { vm.update { it.copy(cleanShotDuration = d) } }, overGpuGlass = false)
                }
            }
            Text("处理画质", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProcessingQuality.entries.forEach { q ->
                    GlassChip(q.label, s.processingQuality == q, { vm.update { it.copy(processingQuality = q) } }, overGpuGlass = false)
                }
            }
            ToggleRow("保存原图副本", s.eraserSaveOriginal) { v ->
                vm.update { it.copy(eraserSaveOriginal = v) }
            }
            ToggleRow("显示 AI 填充叠加层", s.showAiFilledOverlay) { v ->
                vm.update { it.copy(showAiFilledOverlay = v) }
            }
            ToggleRow("镜头脏污提示", s.lensDirtWarning) { v ->
                vm.update { it.copy(lensDirtWarning = v) }
            }
            ToggleRow("Cloud enhancement (optional)", s.cloudEnhancementEnabled) { v ->
                if (v && !s.cloudConsentAccepted) {
                    showCloudConsent = true
                } else {
                    vm.update { it.copy(cloudEnhancementEnabled = v) }
                }
            }
            Text(
                "All Magic Eraser and Clean Shot processing runs on-device by default. Cloud enhancement is strictly opt-in.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(4.dp))
            val usedMb = vm.totalModelBytes() / (1024f * 1024f)
            Text(
                "On-device AI models (${"%.1f".format(usedMb)} MB stored)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ModelCatalog.ALL.forEach { spec ->
                val st = modelStates[spec.id] ?: ModelDownloadState.NotDownloaded
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(spec.displayName, style = MaterialTheme.typography.labelLarge, color = onSurface)
                            val sizeLabel = when (st) {
                                is ModelDownloadState.Ready -> "%.1f MB installed · %s".format(st.sizeBytes / 1_048_576f, spec.licence)
                                is ModelDownloadState.Downloading -> "Downloading ${(st.progress * 100).toInt()}%…"
                                is ModelDownloadState.Error -> st.message
                                ModelDownloadState.NotDownloaded -> "%.1f MB · %s · %s".format(spec.approxSizeBytes / 1_048_576f, spec.inputResolution, spec.licence)
                            }
                            Text(sizeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when (st) {
                            is ModelDownloadState.Ready -> GlassChip("删除", false, { vm.deleteModel(spec) }, overGpuGlass = false)
                            is ModelDownloadState.Downloading -> GlassChip("${(st.progress * 100).toInt()}%", true, {}, overGpuGlass = false)
                            else -> GlassChip("Download", true, { vm.downloadModel(spec) }, overGpuGlass = false)
                        }
                    }
                    if (st is ModelDownloadState.Downloading) {
                        LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        Section("视频") {
            Text("分辨率", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoResolution.entries.forEach { r ->
                    GlassChip(r.label, s.videoResolution == r, { vm.update { it.copy(videoResolution = r) } }, overGpuGlass = false)
                }
            }
            Text("帧率", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60).forEach { f ->
                    GlassChip("$f fps", s.videoFps == f, { vm.update { it.copy(videoFps = f) } }, overGpuGlass = false)
                }
            }
            Text("防抖", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StabilizationMode.entries.forEach { m ->
                    val label = when (m) { StabilizationMode.OFF -> "Off"; StabilizationMode.STANDARD -> "设备电子 / 光学防抖"; StabilizationMode.GYRO_EIS -> "液态陀螺仪电子防抖" }
                    GlassChip(label, s.stabilization == m, { vm.update { it.copy(stabilization = m) } }, overGpuGlass = false)
                }
            }
            Text(
                "Video is recorded from the GPU pipeline, so filters, curves and gyro EIS are baked in. 4K automatically uses the native Camera2 stream when supported by your device.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section("实况转视频") {
            Text("默认时长", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5f, 10f, 15f, 20f, 30f, 60f).forEach { sec ->
                    GlassChip("${sec.toInt()} s", kotlin.math.abs(s.ltvDefaultDurationSec - sec) < 0.1f, {
                        vm.update { it.copy(ltvDefaultDurationSec = sec) }
                    }, overGpuGlass = false)
                }
            }
            Text("默认时序策略", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SMART" to "Smart", "EQUAL" to "Equal", "NATURAL" to "Natural", "KEY_FRAME_FOCUS" to "Key-frame", "MANUAL" to "Manual").forEach { (key, label) ->
                    GlassChip(label, s.ltvDefaultStrategy == key, { vm.update { it.copy(ltvDefaultStrategy = key) } }, overGpuGlass = false)
                }
            }
            Text("默认画质、编码与帧率", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW" to "Low", "MEDIUM" to "Medium", "HIGH" to "High", "MAXIMUM" to "Maximum").forEach { (key, label) ->
                    GlassChip(label, s.ltvDefaultQuality == key, { vm.update { it.copy(ltvDefaultQuality = key) } }, overGpuGlass = false)
                }
                listOf("H264" to "H.264", "HEVC" to "HEVC").forEach { (key, label) ->
                    GlassChip(label, s.ltvDefaultCodec == key, { vm.update { it.copy(ltvDefaultCodec = key) } }, overGpuGlass = false)
                }
                listOf(0 to "Match", 24 to "24 fps", 30 to "30 fps", 60 to "60 fps").forEach { (fps, label) ->
                    GlassChip(label, s.ltvDefaultFps == fps, { vm.update { it.copy(ltvDefaultFps = fps) } }, overGpuGlass = false)
                }
            }
            Text("默认画幅比例", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("原图" to "Original", "RATIO_9_16" to "9:16", "RATIO_16_9" to "16:9", "RATIO_1_1" to "1:1", "RATIO_4_5" to "4:5").forEach { (key, label) ->
                    GlassChip(label, s.ltvDefaultAspect == key, { vm.update { it.copy(ltvDefaultAspect = key) } }, overGpuGlass = false)
                }
            }
            Text("素材不足时的补帧方式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip("慢动作", s.ltvAllowSlowMotion, { vm.update { it.copy(ltvAllowSlowMotion = !it.ltvAllowSlowMotion) } }, overGpuGlass = false)
                GlassChip("关键帧停留", s.ltvAllowStillHold, { vm.update { it.copy(ltvAllowStillHold = !it.ltvAllowStillHold) } }, overGpuGlass = false)
                GlassChip("Bounce", s.ltvAllowBounce, { vm.update { it.copy(ltvAllowBounce = !it.ltvAllowBounce) } }, overGpuGlass = false)
                GlassChip("Loop", s.ltvAllowLoop, { vm.update { it.copy(ltvAllowLoop = !it.ltvAllowLoop) } }, overGpuGlass = false)
            }
            Text("帧插值", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "Auto", "OPTICAL_FLOW" to "光流", "ML_RIFE" to "ML (RIFE)", "FRAME_BLEND" to "Blend", "OFF" to "Off").forEach { (key, label) ->
                    GlassChip(label, s.ltvInterpolation == key, { vm.update { it.copy(ltvInterpolation = key) } }, overGpuGlass = false)
                }
            }
            ToggleRow("Background export (WorkManager)", s.ltvBackgroundExport) { v -> vm.update { it.copy(ltvBackgroundExport = v) } }
            ToggleRow("导出时保持屏幕常亮", s.ltvKeepScreenOn) { v -> vm.update { it.copy(ltvKeepScreenOn = v) } }
            ToggleRow("每次导出时保存项目", s.ltvSaveProject) { v -> vm.update { it.copy(ltvSaveProject = v) } }
            if (ltvPresets.isNotEmpty()) {
                Text("Saved presets (${ltvPresets.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ltvPresets.forEach { preset ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(preset.name, style = MaterialTheme.typography.bodySmall, color = onSurface, modifier = Modifier.weight(1f))
                        GlassChip("删除", false, { vm.deleteLtvPreset(preset.id) }, overGpuGlass = false)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val kb = ltvCacheBytes / 1024L
                Text("Clip analysis cache ($kb KB)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GlassChip("清除缓存", false, vm::clearLtvAnalysisCache, overGpuGlass = false)
            }
        }

        Section("取景与控件") {
            ToggleRow("Grid", s.showGrid) { v -> vm.update { it.copy(showGrid = v) } }
            ToggleRow("Level", s.showLevel) { v -> vm.update { it.copy(showLevel = v) } }
            ToggleRow("快门声", s.shutterSound) { v -> vm.update { it.copy(shutterSound = v) } }
            if (s.shutterSound) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShutterSoundStyle.entries.forEach { style ->
                        GlassChip(
                            text = style.label,
                            selected = s.shutterSoundStyle == style,
                            onClick = {
                                vm.update { it.copy(shutterSoundStyle = style) }
                                previewSound.playShutter(style, s.shutterVolume)
                            },
                            overGpuGlass = false,
                        )
                    }
                }
                if (s.shutterSoundStyle != ShutterSoundStyle.SYSTEM) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            LabeledSlider(
                                label = "快门音量",
                                value = s.shutterVolume,
                                onValueChange = { v -> vm.update { it.copy(shutterVolume = v) } },
                                valueText = "${(s.shutterVolume * 100).roundToInt()}%",
                                range = 0.10f..1.0f,
                                onReset = {
                                    vm.update { it.copy(shutterVolume = 0.55f) }
                                    previewSound.playShutter(s.shutterSoundStyle, 0.55f)
                                },
                            )
                        }
                        GlassChip(
                            text = "测试",
                            selected = false,
                            onClick = { previewSound.playShutter(s.shutterSoundStyle, s.shutterVolume) },
                            overGpuGlass = false,
                        )
                    }
                }
                Text(
                    when (s.shutterSoundStyle) {
                        ShutterSoundStyle.CLASSIC -> "Balanced mirrorless mechanical click — clear without being harsh."
                        ShutterSoundStyle.SOFT -> "Quiet rangefinder leaf click for discrete indoor or street shooting."
                        ShutterSoundStyle.CRISP -> "清脆的单反机械快门声。"
                        ShutterSoundStyle.SYSTEM -> "Uses Android's built-in system camera sound (fixed device volume)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ToggleRow("Haptics", s.haptics) { v -> vm.update { it.copy(haptics = v) } }
            ToggleRow("音量键拍照", s.volumeKeyShutter) { v -> vm.update { it.copy(volumeKeyShutter = v) } }
        }

        Section("LUT 创意工房") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Custom 3D LUTs, Look Builder & GitHub Packs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                GlassChip("打开工坊", true, onOpenLutStudio, overGpuGlass = false)
            }
            LabeledSlider(
                label = "默认 LUT 强度",
                value = s.lutDefaultIntensity,
                onValueChange = { v -> vm.update { it.copy(lutDefaultIntensity = v) } },
                valueText = "${(s.lutDefaultIntensity * 100).roundToInt()}%",
                range = 0f..1f,
                onReset = { vm.update { it.copy(lutDefaultIntensity = 1f) } },
            )
            Text("3D LUT interpolation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "Auto", "TETRAHEDRAL" to "Tetrahedral", "TRILINEAR" to "Trilinear").forEach { (tok, label) ->
                    GlassChip(label, s.lutInterpolationMode == tok, { vm.update { it.copy(lutInterpolationMode = tok) } }, overGpuGlass = false)
                }
            }
            Text("3D LUT precision", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "Auto", "FLOAT16" to "16-bit float", "UINT8_DITHER" to "8-bit + dither").forEach { (tok, label) ->
                    GlassChip(label, s.lutPrecisionMode == tok, { vm.update { it.copy(lutPrecisionMode = tok) } }, overGpuGlass = false)
                }
            }
            Text("HDR LUT 处理", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "SDR_THEN_EXPAND" to "SDR then expand",
                    "HLG_WORKING_SPACE" to "HLG space",
                    "OFF_IN_HDR" to "HDR 时关闭",
                ).forEach { (tok, label) ->
                    GlassChip(label, s.lutHdrMode == tok, { vm.update { it.copy(lutHdrMode = tok) } }, overGpuGlass = false)
                }
            }
            ToggleRow("Auto-import watch folder (Pictures/LumenCam/LUTs)", s.lutWatchFolderEnabled) { v ->
                vm.update { it.copy(lutWatchFolderEnabled = v) }
            }
            ToggleRow("将 LUT 名称写入照片 EXIF", s.lutWriteExifTag) { v ->
                vm.update { it.copy(lutWriteExifTag = v) }
            }
            ToggleRow("在本地记录常用模板", s.lutMostUsedEnabled) { v ->
                vm.update { it.copy(lutMostUsedEnabled = v) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Most Used shelf size: ${s.lutMostUsedShelfSize}", style = MaterialTheme.typography.bodySmall, color = onSurface, modifier = Modifier.weight(1f))
                listOf(4, 6, 8).forEach { n ->
                    GlassChip("$n", s.lutMostUsedShelfSize == n, { vm.update { it.copy(lutMostUsedShelfSize = n) } }, overGpuGlass = false)
                }
            }
            ToggleRow("智能场景模板推荐", s.lutSmartSuggestions) { v ->
                vm.update { it.copy(lutSmartSuggestions = v) }
            }
            ToggleRow("Community LUTs (GitHub browser)", s.lutCommunityEnabled) { v ->
                vm.update { it.copy(lutCommunityEnabled = v) }
            }
            ToggleRow("社区下载仅限 Wi-Fi", s.lutCommunityWifiOnly) { v ->
                vm.update { it.copy(lutCommunityWifiOnly = v) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("CUBE" to ".cube", "LUSTRE_3DL" to ".3dl", "HALD_PNG" to "HALD .png", "LUMEN_PACKAGE" to ".lmlut").forEach { (tok, lbl) ->
                    GlassChip("Export $lbl", s.lutDefaultExportFormat == tok, { vm.update { it.copy(lutDefaultExportFormat = tok) } }, overGpuGlass = false)
                }
                listOf(17, 33, 65).forEach { sz ->
                    GlassChip("${sz}³", s.lutDefaultExportCubeSize == sz, { vm.update { it.copy(lutDefaultExportCubeSize = sz) } }, overGpuGlass = false)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip(
                    text = if (hasGitHubToken) "GitHub Token: Set" else "添加 GitHub 令牌",
                    selected = hasGitHubToken,
                    onClick = { showGitHubTokenDialog = true },
                    overGpuGlass = false,
                )
                GlassChip(
                    text = "重置常用",
                    selected = false,
                    onClick = vm::resetLutMostUsedStats,
                    overGpuGlass = false,
                )
                GlassChip(
                    text = "Clear LUT Cache (${"%.1f".format(lutCacheBytes / (1024f * 1024f))} MB)",
                    selected = false,
                    onClick = vm::clearLutStudioCache,
                    overGpuGlass = false,
                )
            }
        }

        Section("外观") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { m ->
                    GlassChip(m.name.lowercase().replaceFirstChar { it.uppercase() }, s.themeMode == m, { vm.update { it.copy(themeMode = m) } }, overGpuGlass = false)
                }
            }
            LabeledSlider(
                label = "液态玻璃反射率",
                value = s.glassReflectivity,
                onValueChange = { v -> vm.update { it.copy(glassReflectivity = v) } },
                valueText = "${(s.glassReflectivity * 100).toInt()}%",
                range = 0.15f..0.85f,
                onReset = { vm.update { it.copy(glassReflectivity = 0.45f) } },
            )
            Text(
                "Controls Liquid Glass optical refraction, rim shine, and lens depth (powered by bilalgursen/liquid-glass v3.2 optics).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section("设备能力") {
            val p = profile
            if (p == null) {
                Text("Detecting…", color = onSurface)
            } else {
                Text(
                    "镜头：" + p.lenses.joinToString { "${it.label}${if (it.label.first().isDigit()) "×" else ""} (${it.kind.name.lowercase().replace('_', '-')})" },
                    style = MaterialTheme.typography.bodySmall, color = onSurface,
                )
                p.capabilities.values.forEach { c -> CapabilityCard(c) }
                Text(
                    "Renderer: OpenGL ES 3.0 · Vulkan hardware ${if (VulkanPreviewRenderer.isSupported(context)) "present (renderer stub, not active)" else "not available"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Section("应用更新") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Lumen Cam v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge, color = onSurface)
                    Text("自动检查 GitHub 发布版本", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassChip(
                    text = if (checkingUpdate) "Checking…" else "检查更新",
                    selected = false,
                    onClick = { if (!checkingUpdate) onCheckUpdate() },
                    overGpuGlass = false,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Lumen Cam v${BuildConfig.VERSION_NAME} · GPL-free, MIT licensed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (showCloudConsent) {
        AlertDialog(
            onDismissRequest = { showCloudConsent = false },
            title = { Text("启用可选的云端增强？") },
            text = {
                Text(
                    "When enabled and configured, only the photo you explicitly tap 'Erase' on is sent over HTTPS to your chosen endpoint for high-resolution inpainting, then deleted immediately after processing. On-device processing stays the default when offline.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCloudConsent = false
                        vm.update { it.copy(cloudEnhancementEnabled = true, cloudConsentAccepted = true) }
                    },
                ) { Text("同意并启用") }
            },
            dismissButton = {
                TextButton(onClick = { showCloudConsent = false }) { Text("仅保留在设备上") }
            },
        )
    }

    if (showGitHubTokenDialog) {
        var tokenDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGitHubTokenDialog = false },
            title = { Text("个人 GitHub 令牌") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optional: raises GitHub Community LUT rate limit from 60 to 5,000 requests/hour. Stored locally using Android EncryptedSharedPreferences (AES-256-GCM) and only sent to api.github.com.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it },
                        singleLine = true,
                        label = { Text("ghp_… (leave blank to clear)") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveGitHubToken(tokenDraft)
                    showGitHubTokenDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showGitHubTokenDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = ChengyingUi.Accent)
        content()
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { contentDescription = label }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        GlassSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CapabilityCard(c: CameraCapabilities) {
    fun yn(b: Boolean) = if (b) "✓" else "–"
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("Camera ${c.cameraId} · ${c.facing.name.lowercase()} · ${c.hardwareLevel}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        val lines = listOf(
            "RAW/DNG ${yn(c.supportsRaw)}   Manual sensor ${yn(c.supportsManualSensor)}   Manual focus ${yn(c.supportsManualFocus)}",
            "OIS ${yn(c.supportsOis)}   Video EIS ${yn(c.supportsVideoStabilization)}   60 fps ${yn(c.supports60Fps)}   High-speed ${if (c.supportsHighSpeed) "${c.maxHighSpeedFps} fps" else "–"}",
            "Depth ${yn(c.supportsDepth)}   Flash ${yn(c.hasFlash)}   Multi-camera ${yn(c.supportsLogicalMultiCamera)}",
            "Extensions: HDR ${yn(c.supportsHdrExtension)}  Night ${yn(c.supportsNightExtension)}  Bokeh ${yn(c.supportsBokehExtension)}",
            "Zoom ${"%.1f".format(c.zoomRange.lower)}–${"%.1f".format(c.zoomRange.upper)}×" +
                (c.isoRange?.let { "   ISO ${it.lower}–${it.upper}" } ?: "") +
                "   max AE ${c.maxAeFps} fps",
        )
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
