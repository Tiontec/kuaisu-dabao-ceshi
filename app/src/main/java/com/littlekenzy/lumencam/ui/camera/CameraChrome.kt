package com.littlekenzy.lumencam.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.littlekenzy.lumencam.designsystem.components.GlassIconButton
import com.littlekenzy.lumencam.designsystem.glass.glassRegion
import com.littlekenzy.lumencam.designsystem.glass.liquidGlass
import com.littlekenzy.lumencam.designsystem.theme.ChengyingUi
import com.littlekenzy.lumencam.domain.model.FlashMode

/**
 * 澄影风格主界面控件（图1）。
 *  - 参数胶囊：左上，玻璃底白色半粗字
 *  - 圆形玻璃按钮：右上三颗（实况 / 网格 / 设置）
 */

/** 左上参数胶囊（如 "4K · 60 · JPEG · 照片"）。 */
@Composable
fun SpecPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .glassRegion("tb-spec", 18.dp, order = 6)
            .liquidGlass(RoundedCornerShape(18.dp), overGpuGlass = true, rimWidth = 1.1.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "拍摄参数摘要，点按展开" },
    ) {
        androidx.compose.material3.Text(
            text,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 0.4.sp,
        )
    }
}

/** 右上圆形玻璃按钮（直径 40dp），active 时黄色图标。
 *  需求3：与快门/模式条等原有按钮完全同一绘制路径（GlassIconButton → liquidGlass + glassRegion），
 *  并注册 GPU 玻璃区域（glassKey）让折射管线把它当真玻璃渲染，而非全透明平面。 */
@Composable
fun RoundGlassButton(
    icon: ImageVector,
    description: String,
    active: Boolean = false,
    size: Dp = 40.dp,
    glassKey: Any? = null,
    onClick: () -> Unit,
) {
    GlassIconButton(
        icon = icon,
        contentDescription = description,
        onClick = onClick,
        size = size,
        active = active,
        glassKey = glassKey ?: "topbtn_$description",
        overGpuGlass = true,
    )
}

/**
 * 变焦刻度条（图1）：取景区底部的玻璃长条，横向排布刻度
 * .5 1 2 3 5 10 15 20 25 30 50 80 100（超出变焦上限的隐藏），
 * 当前档位黄字 + 深色圆底，点按跳档。
 */
@Composable
fun ZoomTicksBar(
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    formatZoom: (Float) -> String,
    onZoomTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stops = remember(minZoom, maxZoom) {
        buildList {
            if (minZoom < 0.9f) add(minZoom)
            listOf(1f, 2f, 3f, 5f, 10f, 15f, 20f, 25f, 30f, 50f, 80f, 100f).forEach { s ->
                if (s in minZoom * 0.95f..maxZoom) add(s)
            }
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(52.dp)
            .liquidGlass(RoundedCornerShape(26.dp), rimWidth = 1.2.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stops.forEach { stop ->
            val near = kotlin.math.abs(zoom - stop) / stop.coerceAtLeast(1f) < 0.06f
            val label = if (near && kotlin.math.abs(zoom - stop) > 0.01f) formatZoom(zoom) else formatZoom(stop)
            Box(
                Modifier
                    .size(34.dp)
                    .background(
                        if (near) Color(0xE6222224) else Color.Transparent,
                        CircleShape,
                    )
                    .clickable { onZoomTo(stop) }
                    .semantics { contentDescription = "变焦到 $label" },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Text(
                    label,
                    color = if (near) ChengyingUi.Accent else Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = if (near) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}