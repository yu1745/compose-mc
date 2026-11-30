package com.menumod.gl

import org.lwjgl.opengl.GL33C.*
import org.lwjgl.opengl.EXTBlendColor.GL_BLEND_COLOR_EXT
import org.lwjgl.system.MemoryStack

/**
 * Skia 绕过了 GlStateManager 的缓存。只用原生 GL 进入和退出 Skia，
 * 并恢复进入时的实际值，让 Minecraft 的缓存继续有效。
 */
internal object GlStateGuard {
    private val capabilities = intArrayOf(
        GL_SCISSOR_TEST, GL_BLEND, GL_DEPTH_TEST, GL_CULL_FACE, GL_STENCIL_TEST,
        GL_FRAMEBUFFER_SRGB, GL_COLOR_LOGIC_OP, GL_POLYGON_OFFSET_FILL,
    )

    private val pixelStore = intArrayOf(
        GL_UNPACK_ALIGNMENT, GL_UNPACK_ROW_LENGTH, GL_UNPACK_SKIP_PIXELS, GL_UNPACK_SKIP_ROWS,
        GL_UNPACK_IMAGE_HEIGHT, GL_UNPACK_SKIP_IMAGES, GL_UNPACK_SWAP_BYTES, GL_UNPACK_LSB_FIRST,
        GL_PACK_ALIGNMENT, GL_PACK_ROW_LENGTH, GL_PACK_SKIP_PIXELS, GL_PACK_SKIP_ROWS,
        GL_PACK_IMAGE_HEIGHT, GL_PACK_SKIP_IMAGES, GL_PACK_SWAP_BYTES, GL_PACK_LSB_FIRST,
    )

    private val stencilFront = intArrayOf(
        GL_STENCIL_FUNC, GL_STENCIL_REF, GL_STENCIL_VALUE_MASK, GL_STENCIL_WRITEMASK,
        GL_STENCIL_FAIL, GL_STENCIL_PASS_DEPTH_FAIL, GL_STENCIL_PASS_DEPTH_PASS,
    )
    private val stencilBack = intArrayOf(
        GL_STENCIL_BACK_FUNC, GL_STENCIL_BACK_REF, GL_STENCIL_BACK_VALUE_MASK, GL_STENCIL_BACK_WRITEMASK,
        GL_STENCIL_BACK_FAIL, GL_STENCIL_BACK_PASS_DEPTH_FAIL, GL_STENCIL_BACK_PASS_DEPTH_PASS,
    )

    fun <T> guarded(block: () -> T): T {
        val saved = Saved()
        try {
            capabilities.forEach(::glDisable)
            glColorMask(true, true, true, true)
            glDepthMask(true)
            pixelStore.forEach { name ->
                glPixelStorei(name, if (name == GL_PACK_ALIGNMENT || name == GL_UNPACK_ALIGNMENT) 4 else 0)
            }
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0)
            glBindBuffer(GL_PIXEL_PACK_BUFFER, 0)
            return block()
        } finally {
            saved.restore()
        }
    }

    private class Saved {
        private val drawFbo = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)
        private val readFbo = glGetInteger(GL_READ_FRAMEBUFFER_BINDING)
        private val program = glGetInteger(GL_CURRENT_PROGRAM)
        private val vao = glGetInteger(GL_VERTEX_ARRAY_BINDING)
        private val arrayBuffer = glGetInteger(GL_ARRAY_BUFFER_BINDING)
        private val elementBuffer = glGetInteger(GL_ELEMENT_ARRAY_BUFFER_BINDING)
        private val packBuffer = glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING)
        private val unpackBuffer = glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING)
        private val activeTexture = glGetInteger(GL_ACTIVE_TEXTURE)
        private val imageUnits = glGetInteger(GL_MAX_TEXTURE_IMAGE_UNITS)
        private val textures = Array(imageUnits) { unit -> readTexture(GL_TEXTURE0 + unit) }
        private val extraTexture = if (activeTexture >= GL_TEXTURE0 + imageUnits) readTexture(activeTexture) else null
        private val enabled = BooleanArray(capabilities.size) { glIsEnabled(capabilities[it]) }
        private val viewport = IntArray(4).also { glGetIntegerv(GL_VIEWPORT, it) }
        private val scissor = IntArray(4).also { glGetIntegerv(GL_SCISSOR_BOX, it) }
        private val blendColor = FloatArray(4).also { glGetFloatv(GL_BLEND_COLOR_EXT, it) }
        private val blendFunctions = values(GL_BLEND_SRC_RGB, GL_BLEND_DST_RGB, GL_BLEND_SRC_ALPHA, GL_BLEND_DST_ALPHA)
        private val blendEquations = values(GL_BLEND_EQUATION_RGB, GL_BLEND_EQUATION_ALPHA)
        private val depthMask = glGetBoolean(GL_DEPTH_WRITEMASK)
        private val depthFunc = glGetInteger(GL_DEPTH_FUNC)
        private val cullMode = glGetInteger(GL_CULL_FACE_MODE)
        private val frontFace = glGetInteger(GL_FRONT_FACE)
        private val front = values(*stencilFront)
        private val back = values(*stencilBack)
        private val pixels = values(*pixelStore)
        private val colorMask = MemoryStack.stackPush().use { stack ->
            val mask = stack.malloc(4)
            glGetBooleanv(GL_COLOR_WRITEMASK, mask)
            BooleanArray(4) { mask[it].toInt() != 0 }
        }

        init {
            glActiveTexture(activeTexture)
        }

        fun restore() {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, drawFbo)
            glBindFramebuffer(GL_READ_FRAMEBUFFER, readFbo)
            glUseProgram(program)
            glBindVertexArray(vao)
            if (vao != 0) glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, elementBuffer)
            glBindBuffer(GL_ARRAY_BUFFER, arrayBuffer)
            glBindBuffer(GL_PIXEL_PACK_BUFFER, packBuffer)
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER, unpackBuffer)
            textures.forEachIndexed { index, texture -> texture.restore(GL_TEXTURE0 + index) }
            extraTexture?.restore(activeTexture)
            glActiveTexture(activeTexture)
            glViewport(viewport[0], viewport[1], viewport[2], viewport[3])
            glScissor(scissor[0], scissor[1], scissor[2], scissor[3])
            glBlendColor(blendColor[0], blendColor[1], blendColor[2], blendColor[3])
            glBlendFuncSeparate(blendFunctions[0], blendFunctions[1], blendFunctions[2], blendFunctions[3])
            glBlendEquationSeparate(blendEquations[0], blendEquations[1])
            glDepthMask(depthMask)
            glDepthFunc(depthFunc)
            glCullFace(cullMode)
            glFrontFace(frontFace)
            restoreStencil(GL_FRONT, front)
            restoreStencil(GL_BACK, back)
            glColorMask(colorMask[0], colorMask[1], colorMask[2], colorMask[3])
            pixelStore.forEachIndexed { index, name -> glPixelStorei(name, pixels[index]) }
            capabilities.forEachIndexed { index, name ->
                if (enabled[index]) glEnable(name) else glDisable(name)
            }
        }

        private fun restoreStencil(face: Int, state: IntArray) {
            glStencilFuncSeparate(face, state[0], state[1], state[2])
            glStencilMaskSeparate(face, state[3])
            glStencilOpSeparate(face, state[4], state[5], state[6])
        }
    }

    private data class Texture(val texture: Int, val sampler: Int) {
        fun restore(unit: Int) {
            glActiveTexture(unit)
            glBindTexture(GL_TEXTURE_2D, texture)
            glBindSampler(unit - GL_TEXTURE0, sampler)
        }
    }

    private fun readTexture(unit: Int): Texture {
        glActiveTexture(unit)
        return Texture(glGetInteger(GL_TEXTURE_BINDING_2D), glGetInteger(GL_SAMPLER_BINDING))
    }

    private fun values(vararg names: Int) = IntArray(names.size) { glGetInteger(names[it]) }
}
