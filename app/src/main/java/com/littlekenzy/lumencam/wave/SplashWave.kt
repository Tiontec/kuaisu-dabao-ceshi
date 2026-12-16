package com.littlekenzy.lumencam.wave

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.littlekenzy.lumencam.R

/**
 * 开屏波浪（需求4）：图标 + 「澄影相机」启动画面停 ~0.9s，
 * 然后用「快速冷启动」波浪（实时版）过渡到真实拍摄界面：
 *  - 只截启动画面这一侧（View.draw，静态内容）；
 *  - 拍摄界面侧不截图——波浪 GL 层是透明 surface，扫过的区域直接露出
 *    下面**活的**拍摄界面（预览还在跑），动画没结束就能交互；
 *  - GL 第一帧上屏后再撤掉真正的启动视图。
 * 「截图折射」模式（PixelCopy 抓预览帧）需要 Activity/SurfaceView 句柄，
 * 在 Compose 架构下由 [SplashWaveHost.refractCapture] 可选接入；为空时自动回落实时版。
 */
@Composable
fun SplashWaveOverlay(
    onFinish: () -> Unit,
    enabled: Boolean = true,
    waveMode: String = "live",
    refractCapture: (() -> Bitmap?)? = null,
) {
    val context = LocalContext.current
    // 设置里的波浪模式："live"（快速冷启动，默认）/ "refract"（截图折射）/ "none"（无波浪直接进）
    val mode = waveMode.ifBlank { "live" }
    if (!enabled || mode == "none") {
        LaunchedEffect(Unit) { onFinish() }
        return
    }
    if (!WaveTransitionView.supported(context)) {
        LaunchedEffect(Unit) { onFinish() }
        return
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val root = FrameLayout(ctx)
            val splash = FrameLayout(ctx).apply { setBackgroundColor(0xFF0B0E1C.toInt()) }
            val logo = ImageView(ctx).apply {
                setImageResource(R.drawable.launch_brand)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            splash.addView(
                logo,
                FrameLayout.LayoutParams((300 * ctx.resources.displayMetrics.density).toInt(), (360 * ctx.resources.displayMetrics.density).toInt(), Gravity.CENTER),
            )
            root.addView(splash, FrameLayout.LayoutParams(-1, -1))

            root.post {
                val w = root.width.coerceAtLeast(1)
                val h = root.height.coerceAtLeast(1)
                val dens = ctx.resources.displayMetrics.density
                // 截图折射：先抓拍摄界面一帧（调用方提供 PixelCopy），抓不到回落实时版
                val camBm: Bitmap? = if (mode == "refract") refractCapture?.invoke() else null
                if (camBm != null) {
                    val splashBm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    splash.draw(Canvas(splashBm))
                    splash.visibility = View.GONE
                    root.postDelayed({
                        if (root.parent != null) {
                            onFinish()
                            (root.parent as? ViewGroup)?.removeView(root)
                        }
                    }, 2600)
                    val onDone = Runnable {
                        onFinish()
                        (root.parent as? ViewGroup)?.removeView(root)
                    }
                    val wave = WaveTransitionView(
                        ctx, splashBm, camBm, w / dens, true, onDone, null,
                    )
                    wave.setZOrderMediaOverlay(true)
                    root.addView(wave, FrameLayout.LayoutParams(-1, -1))
                } else {
                    // 快速冷启动（实时版）
                    val launchBm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    splash.draw(Canvas(launchBm))
                    // 安全兜底：无论 GL 回调是否触发，最多 4.5s 后强制收尾，
                    // 防止 GLSurfaceView 因设备不支持/初始化失败而永久挡住主界面
                    root.postDelayed({
                        if (root.parent != null) {
                            onFinish()
                            (root.parent as? ViewGroup)?.removeView(root)
                        }
                    }, 2600)
                    val onDone = Runnable {
                        onFinish()
                        (root.parent as? ViewGroup)?.removeView(root)
                    }
                    val onFirstFrame = Runnable { splash.visibility = View.GONE }
                    val wave = WaveTransitionView(
                        ctx, launchBm, null, w / dens, true, onDone, onFirstFrame,
                    )
                    // 关键：GL 层不能盖在 UI 之上——用 media overlay 层级，
                    // 波浪扫过的区域露出下面真实界面，UI 仍然可点
                    wave.setZOrderMediaOverlay(true)
                    root.addView(wave, FrameLayout.LayoutParams(-1, -1))
                }
            }
            root
        },
    )
}
