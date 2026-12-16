package com.littlekenzy.lumencam.ui.camera

import android.content.Context
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Timer10
import androidx.compose.material.icons.rounded.Timer3
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.littlekenzy.lumencam.designsystem.components.Badge
import com.littlekenzy.lumencam.designsystem.components.GlassChip
import com.littlekenzy.lumencam.designsystem.components.GlassIconButton
import com.littlekenzy.lumencam.designsystem.components.GlassPanel
import com.littlekenzy.lumencam.designsystem.components.ShutterButton
import com.littlekenzy.lumencam.designsystem.components.ShutterVisual
import com.littlekenzy.lumencam.designsystem.glass.GlassRegistry
import com.littlekenzy.lumencam.designsystem.glass.GlassSlider
import com.littlekenzy.lumencam.designsystem.glass.LocalGlassRegistry
import com.littlekenzy.lumencam.designsystem.glass.glassRegion
import com.littlekenzy.lumencam.designsystem.glass.liquidGlass
import com.littlekenzy.lumencam.designsystem.glass.liquidJellySpring
import com.littlekenzy.lumencam.designsystem.glass.liquidTouchStretch
import com.littlekenzy.lumencam.designsystem.glass.rememberReduceMotion
import com.littlekenzy.lumencam.ui.camera.SpecPill
import com.littlekenzy.lumencam.ui.camera.RoundGlassButton
import com.littlekenzy.lumencam.ui.camera.ZoomTicksBar
import com.littlekenzy.lumencam.ui.camera.QuickPanel
import com.littlekenzy.lumencam.ui.camera.ModeHint
import com.littlekenzy.lumencam.ui.camera.TopBar
import com.littlekenzy.lumencam.ui.camera.BottomControls
import com.littlekenzy.lumencam.ui.camera.FatalState
import com.littlekenzy.lumencam.designsystem.glass.LiquidPicker
import com.littlekenzy.lumencam.designsystem.theme.CameraGlassTheme
import com.littlekenzy.lumencam.designsystem.theme.LumenColors
import com.littlekenzy.lumencam.domain.camera.CameraSessionState
import com.littlekenzy.lumencam.domain.camera.RecordingState
import com.littlekenzy.lumencam.domain.model.AspectRatioMode
import com.littlekenzy.lumencam.domain.model.CameraBackend
import com.littlekenzy.lumencam.domain.model.CaptureMode
import com.littlekenzy.lumencam.domain.model.FlashMode
import com.littlekenzy.lumencam.domain.model.SuperResZoomMode
import com.littlekenzy.lumencam.domain.model.TimerMode
import com.littlekenzy.lumencam.domain.model.ZoomMath
import com.littlekenzy.lumencam.feature.cleanshot.ui.CleanShotCaptureOverlay
import com.littlekenzy.lumencam.rendering.GlassRegion
import com.littlekenzy.lumencam.rendering.GlassTint
import com.littlekenzy.lumencam.rendering.PreviewRect
import com.littlekenzy.lumencam.ui.permissions.CameraPermissionGate
import com.littlekenzy.lumencam.ui.permissions.Permissions
import com.littlekenzy.lumencam.util.ShutterSoundEngine
import com.littlekenzy.lumencam.ui.permissions.findActivity
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp

/**
 * 3.11.1：取景页弹出卡片（调色盘 / 滤镜 / 曲线 / 专业 / 功能面板）的统一容器。
 * - 卡片从屏幕底部向上滑出，收回时沿同一条非线性曲线向下滑回（同一运动方案）。
 * - 点击卡片外的任意处收回卡片。
 * - 卡片内部版式（按草图）：顶部功能键行；中间左侧为面板内容、右侧为重置/翻转/快门；底部为模式选择。
 *   变焦滑条与变焦刻度条已隐藏，原「变焦滑条上方的功能键」整体移入卡片顶部。
 */
// 先快后慢的非线性曲线：弹出和收回共用，保证「向下做与出现时相同的运动」
private val CardMotion = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private const val CARD_IN_MS = 520
private const val CARD_OUT_MS = 520

@Composable
fun CameraCardLayer(
    vm: CameraViewModel,
    state: CameraUiState,
    iconRotation: Float,
    maxBodyHeight: Dp,
    bottomInset: Dp,
    onOpenLutStudio: () -> Unit,
    onOpenLiveToVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    // 收回动画期间 state.panel 已经变成 NONE，需要保留最后打开的面板，否则卡片内容会在收回时瞬间变空
    var lastPanel by remember { mutableStateOf(state.panel) }
    LaunchedEffect(state.panel) {
        if (state.panel != CameraPanel.NONE) lastPanel = state.panel
    }
    val open = state.panel != CameraPanel.NONE
    Box(modifier) {
        if (open) {
            // 卡片外的点击：收回卡片
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { vm.onTogglePanel(state.panel) },
            )
        }
        AnimatedVisibility(
            visible = open,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduceMotion) {
                fadeIn(tween(120))
            } else {
                slideInVertically(animationSpec = tween(CARD_IN_MS, easing = CardMotion)) { it } +
                    fadeIn(tween(CARD_IN_MS / 2))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(100))
            } else {
                slideOutVertically(animationSpec = tween(CARD_OUT_MS, easing = CardMotion)) { it } +
                    fadeOut(tween(CARD_OUT_MS / 2))
            },
        ) {
            CameraCardContent(
                vm = vm,
                state = state,
                panel = lastPanel,
                iconRotation = iconRotation,
                maxBodyHeight = maxBodyHeight,
                bottomInset = bottomInset,
                onOpenLutStudio = onOpenLutStudio,
                onOpenLiveToVideo = onOpenLiveToVideo,
            )
        }
    }
}

@Composable
private fun CameraCardContent(
    vm: CameraViewModel,
    state: CameraUiState,
    panel: CameraPanel,
    iconRotation: Float,
    maxBodyHeight: Dp,
    bottomInset: Dp,
    onOpenLutStudio: () -> Unit,
    onOpenLiveToVideo: () -> Unit,
) {
    GlassPanel(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = bottomInset + 8.dp)
            .fillMaxWidth(),
        glassKey = "camera-card",
        cornerRadius = 32.dp,
        overGpuGlass = true,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CardFunctionRow(vm = vm, state = state, iconRotation = iconRotation, onOpenLutStudio = onOpenLutStudio)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    CardPanelBody(
                        vm = vm,
                        state = state,
                        panel = panel,
                        maxBodyHeight = maxBodyHeight,
                        onOpenLutStudio = onOpenLutStudio,
                        onOpenLiveToVideo = onOpenLiveToVideo,
                    )
                }
                Spacer(Modifier.width(8.dp))
                CardControlColumn(vm = vm, state = state, iconRotation = iconRotation)
            }
            CardModeBar(vm = vm, state = state)
        }
    }
}

/** 卡片内面板主体：原来的面板分支（滤镜 / 调色 / 曲线 / 专业 / 功能面板），内容未改，只换了宿主 */
@Composable
private fun CardPanelBody(
    vm: CameraViewModel,
    state: CameraUiState,
    panel: CameraPanel,
    maxBodyHeight: Dp,
    onOpenLutStudio: () -> Unit,
    onOpenLiveToVideo: () -> Unit,
) {
    val panelModifier = Modifier
        .fillMaxWidth()
        .heightIn(max = maxBodyHeight)
                when (panel) {
                    CameraPanel.FILTERS -> FilterPanel(
                        look = state.look,
                        onFilter = vm::onFilterSelected,
                        onIntensity = vm::onFilterIntensity,
                        onStylePad = { tone, color ->
                            vm.onAdjustments(state.look.adjustments.copy(styleTone = tone, styleColor = color))
                        },
                        mostUsedTemplates = state.mostUsedTemplates,
                        studioTemplates = state.studioTemplates,
                        importedLuts = state.importedLuts,
                        smartSuggestions = state.smartSuggestions,
                        activeCustomLutName = state.activeCustomLutName,
                        onApplyTemplate = vm::onApplyStudioTemplate,
                        onApplyLut = vm::onApplyImportedLut,
                        onOpenLutStudio = onOpenLutStudio,
                        modifier = panelModifier,
                    )
                    CameraPanel.ADJUST -> AdjustPanel(
                        state.look, state.quality.heavyShaders, vm::onAdjustments, vm::onResetLook,
                        portraitStrength = if (state.effectiveLook().portrait.enabled) state.look.portrait.strength else null,
                        onPortraitStrength = vm::onPortraitStrength,
                        modifier = panelModifier,
                    )
                    CameraPanel.CURVES -> CurvesPanel(state.look.curve, vm::onCurve, panelModifier)
                    CameraPanel.PRO -> {
                        val histogram by vm.histogram.collectAsStateWithLifecycle()
                        val exposure by vm.exposure.collectAsStateWithLifecycle()
                        ProPanel(
                            caps = state.caps,
                            manual = state.manual,
                            exposure = exposure,
                            histogram = histogram,
                            peaking = state.peaking,
                            zebra = state.zebra,
                            histogramOn = state.histogram,
                            rawEnabled = state.settings.saveRawWithJpeg,
                            rawAvailable = state.caps?.supportsRaw == true,
                            backendLabel = if (state.backend == CameraBackend.CAMERA2) "Camera2 engine" else "CameraX engine",
                            onManual = vm::onManualSettings,
                            onAssist = { p, z, h -> vm.onToggleAssist(p, z, h) },
                            onToggleRaw = vm::onToggleRaw,
                            modifier = panelModifier,
                        )
                    }
                    CameraPanel.QUICK -> QuickPanel(
                        vm = vm,
                        state = state,
                        onOpenLutStudio = onOpenLutStudio,
                        onOpenCleanShot = { vm.onModeSelected(CaptureMode.CLEAN_SHOT) },
                        onOpenLiveToVideo = onOpenLiveToVideo,
                        modifier = panelModifier,
                    )
                    else -> Spacer(Modifier.height(1.dp))
                }
}

/** 卡片顶部功能键行（原「变焦滑动条上方的功能按键」）：滤镜影调 / 调色 / 色调曲线 / LUT / PRO */
@Composable
private fun CardFunctionRow(vm: CameraViewModel, state: CameraUiState, iconRotation: Float, onOpenLutStudio: () -> Unit) {
            Row(
                Modifier
                    .glassRegion("toolbar", 24.dp, order = 4)
                    .liquidTouchStretch(maxTranslateDp = 4.dp, maxScaleDelta = 0.03f)
                    .liquidGlass(CircleShape, overGpuGlass = true, rimWidth = 1.2.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (state.panel == CameraPanel.FILTERS || state.showQuickSwitchWheel) LumenColors.Gold.copy(alpha = 0.28f) else Color.Transparent)
                        .combinedClickable(
                            onClick = {
                                if (state.showQuickSwitchWheel) vm.onShowQuickSwitchWheel(false)
                                else vm.onTogglePanel(CameraPanel.FILTERS)
                            },
                            onLongClick = { vm.onShowQuickSwitchWheel(!state.showQuickSwitchWheel) },
                        )
                        .semantics { contentDescription = "滤镜。长按可快速切换常用。" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.panel == CameraPanel.FILTERS || state.activeCustomLutName != null) LumenColors.Gold else Color.White,
                        modifier = Modifier.size(20.dp).rotate(iconRotation),
                    )
                }
                GlassIconButton(Icons.Rounded.Tune, "Adjustments", { vm.onTogglePanel(CameraPanel.ADJUST) }, size = 38.dp,
                    active = state.panel == CameraPanel.ADJUST, iconRotation = iconRotation)
                GlassIconButton(Icons.AutoMirrored.Rounded.ShowChart, "色调曲线", { vm.onTogglePanel(CameraPanel.CURVES) }, size = 38.dp,
                    active = state.panel == CameraPanel.CURVES, iconRotation = iconRotation)
                GlassChip("LUT", state.activeCustomLutName != null, onOpenLutStudio, contentDescription = "打开 LUT 创意工房")
                if (state.mode == CaptureMode.PRO) {
                    GlassChip("PRO", state.panel == CameraPanel.PRO, { vm.onTogglePanel(CameraPanel.PRO) }, contentDescription = "专业控件")
                }
            }
}

/** 卡片右列：重置全部 / 切换镜头 / 拍摄快门（草图右列三键） */
@Composable
private fun CardControlColumn(vm: CameraViewModel, state: CameraUiState, iconRotation: Float) {
    Column(
        Modifier.width(84.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlassIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = "重置全部调色",
            onClick = vm::onResetLook,
            size = 44.dp,
            iconRotation = iconRotation,
            glassKey = "card-reset",
        )
        GlassIconButton(
            icon = Icons.Rounded.Cameraswitch,
            contentDescription = "切换镜头",
            onClick = vm::onFlip,
            size = 46.dp,
            iconRotation = iconRotation,
            glassKey = "card-flip",
            enabled = state.canFlip && !state.isRecording,
        )
                    ShutterButton(
                        visual = when {
                            state.isRecording -> ShutterVisual.RECORDING
                            state.mode.isVideo -> ShutterVisual.VIDEO
                            state.capturing && state.burstCount == 0 -> ShutterVisual.BUSY
                            else -> ShutterVisual.PHOTO
                        },
                        onClick = vm::onShutter,
                        enabled = state.ready,
                        onLongPressStart = if (state.mode.isVideo) null else vm::onBurstStart,
                        onLongPressEnd = if (state.mode.isVideo) null else vm::onBurstEnd,
                        contentDescription = when {
                            state.isRecording -> "停止录制"
                            state.mode.isVideo -> "开始录制"
                            else -> "拍照，长按连拍。"
                        },
                    )
    }
}

/** 卡片底部模式选择（草图底行的五个按键；与主界面模式条使用同一套 LiquidPicker） */
@Composable
private fun CardModeBar(vm: CameraViewModel, state: CameraUiState) {
    if (state.isRecording) return
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .glassRegion("card-modes", 22.dp, order = 3)
                .liquidGlass(CircleShape, overGpuGlass = true, rimWidth = 1.25.dp),
        )
        LiquidPicker(
            items = state.modes.map { it.label },
            selectedIndex = state.modes.indexOf(state.mode).coerceAtLeast(0),
            onSelect = { index -> vm.onModeSelected(state.modes[index]) },
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
