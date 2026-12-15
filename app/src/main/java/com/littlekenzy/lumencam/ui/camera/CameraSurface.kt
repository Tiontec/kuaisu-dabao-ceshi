package com.littlekenzy.lumencam.ui.camera

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.littlekenzy.lumencam.rendering.pipeline.CameraRenderer

/**
 * Compose-interop host for the GPU viewfinder. A SurfaceView (not TextureView) is used:
 * it composites in the hardware overlay path, so the GL output never goes through an
 * extra GPU copy inside the View hierarchy – important for 60 fps on mid-range devices.
 */
@Composable
fun CameraSurface(renderer: CameraRenderer, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceView(ctx).apply {
                // 需求2：取景框外的"黑边"要半透明 → Surface 用 translucent 格式让 GL alpha 与窗口合成
                setZOrderOnTop(true)
                holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) = Unit

                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                        renderer.attachWindow(holder.surface, width, height)
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        renderer.detachWindow()
                    }
                })
            }
        },
    )
}
