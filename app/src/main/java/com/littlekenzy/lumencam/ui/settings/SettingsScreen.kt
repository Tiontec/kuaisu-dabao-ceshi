package com.littlekenzy.lumencam.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ChevronRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.littlekenzy.lumencam.designsystem.components.GlassChip
import com.littlekenzy.lumencam.designsystem.components.GlassIconButton
import com.littlekenzy.lumencam.designsystem.glass.liquidGlass
import com.littlekenzy.lumencam.designsystem.theme.ChengyingUi
import com.littlekenzy.lumencam.domain.model.AspectRatioMode
import com.littlekenzy.lumencam.domain.model.CleanShotDuration
import com.littlekenzy.lumencam.domain.model.DeviceTier
import com.littlekenzy.lumencam.domain.model.FlashMode
import com.littlekenzy.lumencam.domain.model.ProcessingQuality
import com.littlekenzy.lumencam.domain.model.StabilizationMode
import com.littlekenzy.lumencam.domain.model.SuperResZoomMode
import com.littlekenzy.lumencam.domain.model.ThemeMode
import com.littlekenzy.lumencam.domain.model.TimerMode
import com.littlekenzy.lumencam.domain.model.VideoResolution
import com.littlekenzy.lumencam.feature.eraser.data.ModelDownloadState
import com.littlekenzy.lumencam.util.ShutterSoundEngine
import kotlin.math.roundToInt

/**
 * 澄影风格设置主页（对照 iOS 3.10.0 截图 图2–图7）：
 * 黑底滚动列表、圆形玻璃返回键、居中白色标题、黄色分组标题 + 细金线、
 * 深色玻璃卡片（24pt 圆角）、白主标题/灰副标题、黄色开关。
 * 液态相机的全部原有设置项按截图分组归位，功能不缺失。
 */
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
    var showLogPage by remember { mutableStateOf(false) }
    var showUpdatePage by remember { mutableStateOf(false) }
    var showAboutPage by remember { mutableStateOf(false) }
    var showDevicePage by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val previewSound = remember { ShutterSoundEngine(context) }
    DisposableEffect(Unit) { onDispose { previewSound.release() } }
    LaunchedEffect(Unit) { vm.loadProfile() }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        vm.update { it.copy(geotag = r.values.any { granted -> granted }) }
    }
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val onSurface = MaterialTheme.colorScheme.onSurface

    // —— 子页面（图5 故障日志 / 图6 版本更新 / 图7 关于 / 设备与检测）——
    if (showLogPage) {
        FaultLogPage(onBack = { showLogPage = false })
        return
    }
    if (showUpdatePage) {
        val updateVm: com.littlekenzy.lumencam.update.UpdateViewModel = hiltViewModel()
        val manualStatus by updateVm.manualStatus.collectAsStateWithLifecycle()
        val checkingUpdate = manualStatus is com.littlekenzy.lumencam.update.ManualCheckResult.Checking
        UpdatePage(
            checkingUpdate = checkingUpdate,
            onCheckUpdate = { updateVm.checkManually() },
            hasGitHubToken = hasGitHubToken,
            onManageToken = { showGitHubTokenDialog = true },
            onBack = { showUpdatePage = false },
        )
        return
    }
    if (showAboutPage) {
        AboutPage(onBack = { showAboutPage = false })
        return
    }
    if (showDevicePage) {
        DeviceCheckPage(profile = profile, tierScore = vm.tierScore, onBack = { showDevicePage = false })
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(top = insets.calculateTopPadding() + 4.dp, bottom = insets.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        // 顶部：圆形玻璃返回键 + 居中白色标题
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack, overGpuGlass = false, tint = onSurface)
                Spacer(Modifier.weight(1f))
                Text("设置", style = MaterialTheme.typography.titleMedium, color = onSurface)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(40.dp))
            }
        }

        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // ============ 界面与外观 ============
            SettingsGroupHeader("界面与外观")
            SettingsGroupCard {
                SettingsRow(
                    title = "界面风格",
                    subtitle = "主题：跟随系统 / 浅色 / 深色",
                    leading = Icons.Rounded.Contrast,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("跟随系统", s.themeMode == ThemeMode.SYSTEM) { vm.update { it.copy(themeMode = ThemeMode.SYSTEM) } }
                    SegChip("浅色", s.themeMode == ThemeMode.LIGHT) { vm.update { it.copy(themeMode = ThemeMode.LIGHT) } }
                    SegChip("深色", s.themeMode == ThemeMode.DARK) { vm.update { it.copy(themeMode = ThemeMode.DARK) } }
                }
                SettingsRow(
                    title = "玻璃质感",
                    subtitle = "液态玻璃的折射强度",
                    leading = Icons.Rounded.Extension,
                )
                androidx.compose.material3.Slider(
                    value = s.glassReflectivity,
                    onValueChange = { vm.update { it.copy(glassReflectivity = it.coerceIn(0.15f, 0.85f)) } },
                    valueRange = 0.15f..0.85f,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            SettingsGroupCard {
                SettingsToggleRow(
                    title = "按键拍照",
                    subtitle = "用音量键代替快门拍照",
                    checked = s.volumeKeyShutter,
                    onChange = { v -> vm.update { it.copy(volumeKeyShutter = v) } },
                )
                SettingsToggleRow(
                    title = "提示音与震动",
                    subtitle = "快门声、倒计时与操作反馈",
                    checked = s.haptics,
                    onChange = { v -> vm.update { it.copy(haptics = v) } },
                )
            }
            SettingsGroupCard {
                SettingsRow(
                    title = "快门声音样式",
                    subtitle = when (s.shutterSoundStyle) {
                        com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.CLASSIC -> "经典"
                        com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.SOFT -> "柔和"
                        com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.CRISP -> "清脆"
                        com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.SYSTEM -> "系统"
                    },
                    leading = Icons.Rounded.PhotoCamera,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.entries.forEach { st ->
                        SegChip(
                            when (st) {
                                com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.CLASSIC -> "经典"
                                com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.SOFT -> "柔和"
                                com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.CRISP -> "清脆"
                                com.littlekenzy.lumencam.domain.model.ShutterSoundStyle.SYSTEM -> "系统"
                            },
                            s.shutterSoundStyle == st,
                        ) { vm.update { it.copy(shutterSound = true, shutterSoundStyle = st) } }
                    }
                }
                SettingsToggleRow(
                    title = "快门声",
                    subtitle = "拍照时播放快门音（音量 ${"%.0f".format(s.shutterVolume * 100)}%）",
                    checked = s.shutterSound,
                    onChange = { v ->
                        if (v) previewSound.playShutter(s.shutterSoundStyle, s.shutterVolume)
                        vm.update { it.copy(shutterSound = v) }
                    },
                )
            }

            // ============ 取景与拍摄 ============
            SettingsGroupHeader("取景与拍摄")
            SettingsGroupCard {
                SettingsRow(
                    title = "画幅比例",
                    subtitle = "取景、拍照、录像、实况的成品都按这个比例。全屏时用整块传感器",
                    leading = Icons.Rounded.Crop,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatioMode.entries.forEach { r ->
                        SegChip(r.label, s.aspectRatio == r) { vm.update { it.copy(aspectRatio = r) } }
                    }
                }
                SettingsToggleRow(
                    title = "取景网格线",
                    subtitle = "在取景框里画三分线，方便构图",
                    checked = s.showGrid,
                    onChange = { v -> vm.update { it.copy(showGrid = v) } },
                )
                SettingsToggleRow(
                    title = "性能面板",
                    subtitle = "在取景框显示实测帧率等信息",
                    checked = s.showPerformanceHud,
                    onChange = { v -> vm.update { it.copy(showPerformanceHud = v) } },
                )
                SettingsToggleRow(
                    title = "水平仪",
                    subtitle = "取景框中间显示水平线，歪在 0.8° 内变黄",
                    checked = s.showLevel,
                    onChange = { v -> vm.update { it.copy(showLevel = v) } },
                )
            }
            SettingsGroupCard {
                SettingsRow(
                    title = "闪光灯",
                    subtitle = "拍照补光；自动 = 暗处才闪；拍实况时不起作用",
                    leading = Icons.Rounded.PhotoCamera,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("关", s.flashMode == FlashMode.OFF) { vm.update { it.copy(flashMode = FlashMode.OFF) } }
                    SegChip("自动", s.flashMode == FlashMode.AUTO) { vm.update { it.copy(flashMode = FlashMode.AUTO) } }
                    SegChip("开", s.flashMode == FlashMode.ON || s.flashMode == FlashMode.TORCH) { vm.update { it.copy(flashMode = FlashMode.ON) } }
                }
                SettingsRow(
                    title = "倒计时拍摄",
                    subtitle = "点快门后倒数，数到 0 自动拍；倒数中再点一下快门取消",
                    leading = Icons.Rounded.Timer,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("关", s.timerMode == TimerMode.OFF) { vm.update { it.copy(timerMode = TimerMode.OFF) } }
                    SegChip("3 秒", s.timerMode == TimerMode.THREE) { vm.update { it.copy(timerMode = TimerMode.THREE) } }
                    SegChip("10 秒", s.timerMode == TimerMode.TEN) { vm.update { it.copy(timerMode = TimerMode.TEN) } }
                }
                SettingsToggleRow(
                    title = "倒计时震动",
                    subtitle = "倒计时每数一秒轻震一下；关掉就只有数字",
                    checked = s.haptics,
                    onChange = { v -> vm.update { it.copy(haptics = v) } },
                )
            }

            // ============ 拍照与实况 ============
            SettingsGroupHeader("拍照与实况")
            SettingsGroupCard {
                SettingsToggleRow(
                    title = "实况照片",
                    subtitle = "拍照时前后多录 1.5 秒，做成会动的实况",
                    checked = s.livePhoto,
                    onChange = { v -> vm.update { it.copy(livePhoto = v) } },
                )
                SettingsRow(
                    title = "照片质量",
                    subtitle = "JPEG 压缩质量：${s.jpegQuality}%${if (s.saveRawWithJpeg) " · 同时保存 RAW" else ""}",
                    leading = Icons.Rounded.PhotoCamera,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 97, 95, 90).forEach { q ->
                        SegChip("$q", s.jpegQuality == q) { vm.update { it.copy(jpegQuality = q) } }
                    }
                }
                SettingsToggleRow(
                    title = "同时保存 RAW（DNG）",
                    subtitle = "拍照时额外存一份未压缩的 RAW 底片",
                    checked = s.saveRawWithJpeg,
                    onChange = { v -> vm.update { it.copy(saveRawWithJpeg = v) } },
                )
                SettingsToggleRow(
                    title = "镜像前置照片",
                    subtitle = "前置自拍按取景里的方向保存",
                    checked = s.mirrorFrontPhotos,
                    onChange = { v -> vm.update { it.copy(mirrorFrontPhotos = v) } },
                )
                SettingsToggleRow(
                    title = "位置信息",
                    subtitle = "拍照时把 GPS 写进照片（需要位置权限）",
                    checked = s.geotag,
                    onChange = { v ->
                        if (v) {
                            locationLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                                )
                            )
                        } else {
                            vm.update { it.copy(geotag = false) }
                        }
                    },
                )
            }

            // ============ 视频 ============
            SettingsGroupHeader("视频")
            SettingsGroupCard {
                SettingsRow(
                    title = "分辨率",
                    subtitle = "录像的输出分辨率",
                    leading = Icons.Rounded.Videocam,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResolution.entries.forEach { r ->
                        SegChip(r.label, s.videoResolution == r) { vm.update { it.copy(videoResolution = r) } }
                    }
                }
                SettingsRow(
                    title = "帧率",
                    subtitle = "录像帧率：${s.videoFps} fps",
                    leading = Icons.Rounded.Speed,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60).forEach { f ->
                        SegChip("$f fps", s.videoFps == f) { vm.update { it.copy(videoFps = f) } }
                    }
                }
                SettingsRow(
                    title = "防抖",
                    subtitle = when (s.stabilization) {
                        StabilizationMode.OFF -> "关闭"
                        StabilizationMode.STANDARD -> "标准（电子防抖）"
                        StabilizationMode.GYRO_EIS -> "陀螺仪增强"
                    },
                    leading = Icons.Rounded.Videocam,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StabilizationMode.entries.forEach { m ->
                        SegChip(
                            when (m) {
                                StabilizationMode.OFF -> "关"
                                StabilizationMode.STANDARD -> "标准"
                                StabilizationMode.GYRO_EIS -> "增强"
                            },
                            s.stabilization == m,
                        ) { vm.update { it.copy(stabilization = m) } }
                    }
                }
            }

            // ============ 调色盘与滤镜 ============
            SettingsGroupHeader("调色盘")
            SettingsGroupCard {
                SettingsRow(
                    title = "LUT 创意工坊",
                    subtitle = "导入 .cube 调色文件、管理预设与导出",
                    leading = Icons.Rounded.Palette,
                    trailing = Icon(Icons.AutoMirrored.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant),
                    onClick = onOpenLutStudio,
                )
                SettingsRow(
                    title = "默认滤镜强度",
                    subtitle = "新照片套用滤镜时的初始强度：${"%.0f".format(s.filterIntensity * 100)}%",
                    leading = Icons.Rounded.Tune,
                )
                androidx.compose.material3.Slider(
                    value = s.filterIntensity,
                    onValueChange = { vm.update { it.copy(filterIntensity = it.coerceIn(0f, 1f)) } },
                    valueRange = 0f..1f,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                SettingsToggleRow(
                    title = "录像时烘焙 LUT",
                    subtitle = "开 = 录像直接带上滤镜色彩；关 = 保存平直画面，后期再调",
                    checked = s.lutBakeIntoVideo,
                    onChange = { v -> vm.update { it.copy(lutBakeIntoVideo = v) } },
                )
                SettingsToggleRow(
                    title = "常用预设架",
                    subtitle = "在滤镜面板顶部显示最常用的预设",
                    checked = s.lutMostUsedEnabled,
                    onChange = { v -> vm.update { it.copy(lutMostUsedEnabled = v) } },
                )
                SettingsToggleRow(
                    title = "智能推荐",
                    subtitle = "按场景推荐合适的滤镜预设",
                    checked = s.lutSmartSuggestions,
                    onChange = { v -> vm.update { it.copy(lutSmartSuggestions = v) } },
                )
            }

            // ============ 变焦与镜头 ============
            SettingsGroupHeader("变焦与镜头")
            SettingsGroupCard {
                SettingsRow(
                    title = "变焦倍率扩充",
                    subtitle = "转盘与双指变焦的最高倍数。超过镜头本身的部分是数码放大",
                    leading = Icons.Rounded.Straighten,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SuperResZoomMode.entries.forEach { m ->
                        SegChip(
                            when (m) {
                                SuperResZoomMode.AUTO -> "自动"
                                SuperResZoomMode.ALWAYS -> "开"
                                SuperResZoomMode.OFF -> "关"
                            },
                            s.superResZoomMode == m,
                        ) { vm.update { it.copy(superResZoomMode = m) } }
                    }
                }
                SettingsToggleRow(
                    title = "解锁 100× 混合变焦",
                    subtitle = "任何镜头都开放到 100×（硬件变焦 + 超分裁切）",
                    checked = s.force100xZoom,
                    onChange = { v -> vm.update { it.copy(force100xZoom = v) } },
                )
                SettingsToggleRow(
                    title = "优先 Camera2 接口",
                    subtitle = "兼容模式下用旧相机接口，可能更稳但功能少",
                    checked = s.preferCamera2,
                    onChange = { v -> vm.update { it.copy(preferCamera2 = v) } },
                )
            }

            // ============ 拍摄处理（魔法橡皮擦 / 干净拍摄）============
            SettingsGroupHeader("拍摄处理")
            SettingsGroupCard {
                SettingsRow(
                    title = "魔法橡皮擦",
                    subtitle = "AI 去除照片里的路人杂物",
                    leading = Icons.Rounded.CleaningServices,
                )
                EraserModelRows(vm, modelStates)
                SettingsToggleRow(
                    title = "自动检测遮挡物",
                    subtitle = "打开照片时自动标出建议擦除的目标",
                    checked = s.eraserAutoDetect,
                    onChange = { v -> vm.update { it.copy(eraserAutoDetect = v) } },
                )
                SettingsToggleRow(
                    title = "保留原图",
                    subtitle = "擦除后同时保留擦除前的原照片",
                    checked = s.eraserSaveOriginal,
                    onChange = { v -> vm.update { it.copy(eraserSaveOriginal = v) } },
                )
                SettingsToggleRow(
                    title = "AI 生成区域提示",
                    subtitle = "标记照片里被 AI 补全过的区域",
                    checked = s.showAiFilledOverlay,
                    onChange = { v -> vm.update { it.copy(showAiFilledOverlay = v) } },
                )
                SettingsToggleRow(
                    title = "镜头脏污提醒",
                    subtitle = "检测到镜头有遮挡时提醒擦镜头",
                    checked = s.lensDirtWarning,
                    onChange = { v -> vm.update { it.copy(lensDirtWarning = v) } },
                )
            }
            SettingsGroupCard {
                SettingsRow(
                    title = "干净拍摄",
                    subtitle = "隔着人群/玻璃拍摄时，先拍一组再合成最干净的一张",
                    leading = Icons.Rounded.AutoFixHigh,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CleanShotDuration.entries.forEach { d ->
                        SegChip(d.label, s.cleanShotDuration == d) { vm.update { it.copy(cleanShotDuration = d) } }
                    }
                }
                SettingsRow(
                    title = "处理质量",
                    subtitle = when (s.processingQuality) {
                        ProcessingQuality.AUTO -> "自动（按设备性能）"
                        ProcessingQuality.FAST -> "快速优先"
                        ProcessingQuality.BALANCED -> "均衡"
                        ProcessingQuality.BEST -> "质量优先"
                    },
                    leading = Icons.Rounded.AutoFixHigh,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProcessingQuality.entries.forEach { q ->
                        SegChip(
                            when (q) {
                                ProcessingQuality.AUTO -> "自动"
                                ProcessingQuality.FAST -> "快速"
                                ProcessingQuality.BALANCED -> "均衡"
                                ProcessingQuality.BEST -> "质量"
                            },
                            s.processingQuality == q,
                        ) { vm.update { it.copy(processingQuality = q) } }
                    }
                }
            }

            // ============ 实况转视频 ============
            SettingsGroupHeader("实况转视频")
            SettingsGroupCard {
                SettingsRow(
                    title = "默认时长",
                    subtitle = "新项目默认把 %.0f 秒素材转成视频".format(s.ltvDefaultDurationSec),
                    leading = Icons.Rounded.Videocam,
                )
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10f, 15f, 30f, 60f).forEach { d ->
                        SegChip("%.0f 秒".format(d), s.ltvDefaultDurationSec == d) { vm.update { it.copy(ltvDefaultDurationSec = d) } }
                    }
                }
                SettingsToggleRow(
                    title = "允许慢动作",
                    subtitle = "转换时可以放慢素材",
                    checked = s.ltvAllowSlowMotion,
                    onChange = { v -> vm.update { it.copy(ltvAllowSlowMotion = v) } },
                )
                SettingsToggleRow(
                    title = "允许定格",
                    subtitle = "转换时可以停在某一帧",
                    checked = s.ltvAllowStillHold,
                    onChange = { v -> vm.update { it.copy(ltvAllowStillHold = v) } },
                )
                SettingsToggleRow(
                    title = "允许循环",
                    subtitle = "转换时可以来回播放",
                    checked = s.ltvAllowLoop,
                    onChange = { v -> vm.update { it.copy(ltvAllowLoop = v) } },
                )
                SettingsToggleRow(
                    title = "后台导出",
                    subtitle = "退出页面也继续导出",
                    checked = s.ltvBackgroundExport,
                    onChange = { v -> vm.update { it.copy(ltvBackgroundExport = v) } },
                )
                SettingsRow(
                    title = "已存预设",
                    subtitle = "${ltvPresets.size} 个 · 清理分析缓存可释放 ${"%.1f".format(ltvCacheBytes / 1_048_576f)} MB",
                    trailing = GlassChip("清缓存", false, { vm.clearLtvAnalysisCache() }, overGpuGlass = false),
                    onClick = { vm.clearLtvAnalysisCache() },
                )
            }

            // ============ 设备与检测 ============
            SettingsGroupHeader("设备与检测")
            SettingsGroupCard {
                val detected = profile?.detectedTier
                SettingsRow(
                    title = "设备与检测",
                    subtitle = "画质档位：${tierLabel(detected)}（评分 ${vm.tierScore}/100）" + profile?.specs?.let { sp ->
                        " · ${"%.1f".format(sp.totalRamMb / 1024f)} GB 内存 · ${sp.cpuCores} 核"
                    }.orEmpty(),
                    leading = Icons.Rounded.Memory,
                    trailing = Icon(Icons.AutoMirrored.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant),
                    onClick = { showDevicePage = true },
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("自动", s.tierOverride == null) { vm.update { it.copy(tierOverride = null) } }
                    DeviceTier.entries.forEach { t ->
                        SegChip(tierLabel(t), s.tierOverride == t) { vm.update { it.copy(tierOverride = t) } }
                    }
                }
            }

            // ============ 故障报错日志 / 版本更新 / 关于 ============
            SettingsGroupHeader("通用")
            SettingsGroupCard {
                SettingsRow(
                    title = "故障报错日志",
                    subtitle = "查看与清空应用内记录的错误信息",
                    leading = Icons.Rounded.Info,
                    trailing = Icon(Icons.AutoMirrored.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant),
                    onClick = { showLogPage = true },
                )
                SettingsRow(
                    title = "版本更新",
                    subtitle = "当前版本 v1.7.2",
                    leading = Icons.Rounded.Download,
                    trailing = Icon(Icons.AutoMirrored.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant),
                    onClick = { showUpdatePage = true },
                )
                SettingsRow(
                    title = "关于澄影",
                    subtitle = "液态相机 · 基于 AOSP 相机理念改造",
                    leading = Icons.Rounded.Info,
                    trailing = Icon(Icons.AutoMirrored.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant),
                    onClick = { showAboutPage = true },
                )
            }
        }
    }

    if (showCloudConsent) {
        CloudConsentDialog(
            onAccept = {
                vm.update { it.copy(cloudEnhancementEnabled = true, cloudConsentAccepted = true) }
                showCloudConsent = false
            },
            onDecline = { showCloudConsent = false },
        )
    }
    if (showGitHubTokenDialog) {
        GitHubTokenDialog(vm, onDismiss = { showGitHubTokenDialog = false })
    }
}

@Composable
private fun SegChip(text: String, selected: Boolean, onClick: () -> Unit) {
    GlassChip(text = text, selected = selected, onClick = onClick, overGpuGlass = false)
}

internal fun tierLabel(t: DeviceTier?): String = when (t) {
    DeviceTier.LOW -> "低"
    DeviceTier.MID -> "中"
    DeviceTier.HIGH -> "高"
    null -> "检测中"
    else -> t.name
}
