package com.littlekenzy.lumencam.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.semantics
import com.littlekenzy.lumencam.domain.model.CaptureMode
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.Looks
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.littlekenzy.lumencam.designsystem.components.GlassChip
import com.littlekenzy.lumencam.designsystem.components.GlassPanel
import com.littlekenzy.lumencam.designsystem.glass.liquidGlass
import com.littlekenzy.lumencam.designsystem.theme.ChengyingUi
import com.littlekenzy.lumencam.domain.model.FlashMode
import com.littlekenzy.lumencam.domain.model.SuperResZoomMode
import com.littlekenzy.lumencam.domain.model.TimerMode

/**
 * 功能面板（图8）：底部弹出的玻璃面板，3 列网格圆钮 + 白标签。
 * 按钮顺序参照澄影 PanelRegistry，编辑模式可长按拖动排序（存 settings.panelOrder）。
 * 液态相机特有功能放在「更多功能」副区。
 */

enum class QuickAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
) {
    FILTERS("filters", "滤镜影调", Icons.Rounded.AutoAwesome),
    FLASH("flash", "闪光灯", Icons.Rounded.FlashOn),
    PALETTE("palette", "调色盘", Icons.Rounded.Palette),
    ASPECT("aspect", "比例", Icons.Rounded.Crop),
    TIMER("timer", "倒计时", Icons.Rounded.Timer),
    PANORAMA("panorama", "360° 全景", Icons.Rounded.Lens),
    DUAL_CAMERA("dual", "前后双摄", Icons.Rounded.Cameraswitch),
    SKIN("skin", "皮肤", Icons.Rounded.Looks),
    PRO("pro", "专业模式", Icons.Rounded.Tune),
    MOVIE("movie", "电影模式", Icons.Rounded.Movie),
    ;

    companion object {
        val DEFAULT_ORDER: List<QuickAction> = entries.toList()
        fun fromOrderString(s: String): List<QuickAction> {
            if (s.isBlank()) return DEFAULT_ORDER
            val map = entries.associateBy { it.id }
            val list = s.split(',').mapNotNull { map[it.trim()] }.distinct()
            // 追加新版本里新增的按钮，去重后仍按默认顺序补齐
            return list + DEFAULT_ORDER.filter { it !in list }
        }
    }
}

@Composable
fun QuickPanel(
    vm: CameraViewModel,
    state: CameraUiState,
    onOpenLutStudio: () -> Unit,
    onOpenCleanShot: () -> Unit,
    onOpenLiveToVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ordered = remember(state.settings.panelOrder) { QuickAction.fromOrderString(state.settings.panelOrder) }
    var editing by remember { mutableStateOf(false) }
    var dragFrom by remember { mutableStateOf(-1) }

    GlassPanel(
        modifier = modifier.padding(horizontal = 12.dp).fillMaxWidth(),
        glassKey = "quickpanel",
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 顶部：拖动条 + 标题 + 编辑按钮
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp)),
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (editing) "长按拖动排序" else "功能面板",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (editing) ChengyingUi.Accent else Color.White,
                )
                GlassChip(
                    text = if (editing) "完成" else "编辑",
                    selected = editing,
                    onClick = {
                        editing = !editing
                        if (!editing) dragFrom = -1
                    },
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
                modifier = Modifier.height(cellHeight(ordered.size)),
            ) {
                itemsIndexed(ordered, key = { _, it -> it.id }) { index, action ->
                    QuickCell(
                        action = action,
                        state = state,
                        editing = editing,
                        dragging = dragFrom == index,
                        onMove = { from -> dragFrom = from },
                        onDrop = { from ->
                            dragFrom = -1
                            if (from != index && from in ordered.indices) {
                                val newList = ordered.toMutableList()
                                val item = newList.removeAt(from)
                                newList.add(index, item)
                                vm.onUpdatePanelOrder(newList.joinToString(",") { it.id })
                            }
                        },
                        onClick = { handleAction(vm, action, onOpenLutStudio, onOpenCleanShot, onOpenLiveToVideo) },
                    )
                }
            }

            // 液态相机特有功能（图8 之外的现有功能全部收进面板）
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip("LUT 工坊", state.activeCustomLutName != null, onOpenLutStudio)
                GlassChip("干净拍摄", state.mode == CaptureMode.CLEAN_SHOT, onOpenCleanShot)
                GlassChip("实况转视频", false, onOpenLiveToVideo)
                GlassChip("HDR", state.hdr, vm::onToggleHdr)
                GlassChip("RAW", state.settings.saveRawWithJpeg, { vm.onUpdateSetting { it.copy(saveRawWithJpeg = !it.saveRawWithJpeg) } })
                GlassChip(
                    "超分变焦",
                    state.settings.superResZoomMode != SuperResZoomMode.OFF,
                    vm::onToggleSuperResZoom,
                )
            }
        }
    }
}

private fun cellHeight(count: Int) = when {
    count <= 6 -> 168.dp
    count <= 9 -> 268.dp
    else -> 380.dp
}

@Composable
private fun QuickCell(
    action: QuickAction,
    state: CameraUiState,
    editing: Boolean,
    dragging: Boolean,
    onMove: (Int) -> Unit,
    onDrop: (Int) -> Unit,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val active = actionActive(action, state)
        Box(
            Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (dragging) 0.16f else 0.07f))
                .then(
                    if (editing) {
                        Modifier
                            .border(1.dp, ChengyingUi.Accent.copy(alpha = 0.6f), CircleShape)
                            .clickable(enabled = false) {}
                    } else {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    }
                )
                .semantics { contentDescription = action.label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                action.icon,
                contentDescription = null,
                tint = when {
                    active -> ChengyingUi.Accent
                    editing -> Color.White.copy(alpha = 0.75f)
                    else -> Color.White
                },
                modifier = Modifier.size(28.dp),
            )
        }
        Text(action.label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.92f), maxLines = 1)
    }
}

private fun actionActive(action: QuickAction, state: CameraUiState): Boolean = when (action) {
    QuickAction.FILTERS -> state.panel == CameraPanel.FILTERS
    QuickAction.FLASH -> state.flash != FlashMode.OFF
    QuickAction.PALETTE -> state.panel == CameraPanel.ADJUST || state.panel == CameraPanel.CURVES
    QuickAction.ASPECT -> false
    QuickAction.TIMER -> state.timer != TimerMode.OFF
    QuickAction.PANORAMA -> false
    QuickAction.DUAL_CAMERA -> false
    QuickAction.SKIN -> false
    QuickAction.PRO -> state.mode == CaptureMode.PRO
    QuickAction.MOVIE -> false
}

private fun handleAction(
    vm: CameraViewModel,
    action: QuickAction,
    onOpenLutStudio: () -> Unit,
    onOpenCleanShot: () -> Unit,
    onOpenLiveToVideo: () -> Unit,
) {
    when (action) {
        QuickAction.FILTERS -> vm.onTogglePanel(CameraPanel.FILTERS)
        QuickAction.FLASH -> vm.onCycleFlash()
        QuickAction.PALETTE -> vm.onTogglePanel(if (vm.state.value.panel == CameraPanel.ADJUST) CameraPanel.CURVES else CameraPanel.ADJUST)
        QuickAction.ASPECT -> vm.onCycleAspect()
        QuickAction.TIMER -> vm.onCycleTimer()
        QuickAction.PANORAMA -> vm.onUnavailableFeature("360° 全景")
        QuickAction.DUAL_CAMERA -> vm.onFlip()
        QuickAction.SKIN -> vm.onUnavailableFeature("皮肤")
        QuickAction.PRO -> vm.onModeSelected(CaptureMode.PRO)
        QuickAction.MOVIE -> vm.onUnavailableFeature("电影模式")
    }
}
