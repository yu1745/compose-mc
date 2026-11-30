package com.menumod.gl

import com.mojang.blaze3d.pipeline.RenderTarget
import org.jetbrains.skia.BackendRenderTarget
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import org.jetbrains.skia.SurfaceColorFormat
import org.jetbrains.skia.SurfaceOrigin
import org.lwjgl.opengl.GL33C.GL_RGBA8
import org.lwjgl.opengl.GL33C.GL_VERSION
import org.lwjgl.opengl.GL33C.glGetString

/** 在 Minecraft 渲染线程直接包装主 framebuffer。 */
internal object SkiaGl {
    private data class TargetKey(val fbo: Int, val colorTexture: Int, val width: Int, val height: Int)

    private var context: DirectContext? = null
    private var target: BackendRenderTarget? = null
    private var surface: Surface? = null
    private var key: TargetKey? = null

    private fun surfaceFor(gl: DirectContext, framebuffer: RenderTarget): Surface {
        val next = TargetKey(framebuffer.frameBufferId, framebuffer.colorTextureId, framebuffer.width, framebuffer.height)
        surface?.let { if (next == key) return it }
        closeSurface()

        val backend = BackendRenderTarget.makeGL(next.width, next.height, 0, 0, next.fbo, GL_RGBA8)
        val wrapped = try {
            checkNotNull(Surface.makeFromBackendRenderTarget(
                gl, backend, SurfaceOrigin.BOTTOM_LEFT, SurfaceColorFormat.RGBA_8888, null,
            )) { "Cannot wrap Minecraft framebuffer $next" }
        } catch (error: Throwable) {
            backend.close()
            throw error
        }
        target = backend
        surface = wrapped
        key = next
        println("[composemc-gl] Skia surface bound to MC framebuffer fbo=${next.fbo} ${next.width}x${next.height}")
        return wrapped
    }

    /** 矩形使用左上角为原点的物理像素。 */
    fun draw(framebuffer: RenderTarget, x: Float, y: Float, width: Float, height: Float, block: (Canvas) -> Unit) {
        GlStateGuard.guarded {
            val gl = context ?: DirectContext.makeGL().also {
                context = it
                println("[composemc-gl] Skia DirectContext created on GL ${glGetString(GL_VERSION)}")
            }
            gl.resetGLAll()
            val surface = surfaceFor(gl, framebuffer)
            val canvas = surface.canvas
            val saved = canvas.save()
            try {
                canvas.clipRect(Rect.makeXYWH(x, y, width, height))
                canvas.translate(x, y)
                block(canvas)
            } finally {
                canvas.restoreToCount(saved)
                gl.flushAndSubmit(surface, false)
            }
        }
    }

    private fun closeSurface() {
        surface?.close()
        surface = null
        target?.close()
        target = null
        key = null
    }

    fun close() {
        closeSurface()
        context?.close()
        context = null
    }
}
