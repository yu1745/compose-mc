@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.menumod.gl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.PlatformContext
import androidx.compose.ui.scene.CanvasLayersComposeScene
import androidx.compose.ui.scene.ComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.menumod.api.ComposeView
import kotlinx.coroutines.Dispatchers
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import kotlin.math.roundToInt

internal class ComposeGlView(content: @Composable () -> Unit) : ComposeView {
    private val slots = ItemSlots()
    private var guiScale = 1f
    private var size = IntSize.Zero
    private val pressedButtons = mutableSetOf<Int>()
    private val keyboard = ComposeKeyboard()
    private var closed = false

    private val scene: ComposeScene = CanvasLayersComposeScene(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        size = IntSize(1, 1),
        coroutineContext = Dispatchers.Unconfined,
        platformContext = PlatformContext.Empty(),
        invalidate = {},
    ).also { scene ->
        scene.setContent {
            CompositionLocalProvider(LocalItemSlots provides slots, LocalClipboard provides MinecraftClipboard) {
                content()
            }
        }
    }

    override fun render(graphics: GuiGraphics, x: Int, y: Int, width: Int, height: Int) {
        if (closed || width <= 0 || height <= 0) return
        val mc = Minecraft.getInstance()
        val scale = mc.window.guiScale.toFloat()
        val pixels = IntSize((width * scale).roundToInt(), (height * scale).roundToInt())
        if (scale != guiScale) {
            guiScale = scale
            scene.density = Density(scale)
        }
        if (size != pixels) {
            size = pixels
            scene.size = pixels
        }
        graphics.flush()
        val viewport = Rect(0f, 0f, pixels.width.toFloat(), pixels.height.toFloat())
        SkiaGl.draw(mc.mainRenderTarget, x * scale, y * scale, viewport.width, viewport.height) { canvas ->
            scene.render(canvas.asComposeCanvas(), System.nanoTime())
        }
        slots.render(graphics, x, y, scale, viewport)
    }

    private fun position(x: Double, y: Double) = Offset((x * guiScale).toFloat(), (y * guiScale).toFloat())

    private fun contains(position: Offset) =
        position.x >= 0 && position.y >= 0 && position.x < size.width && position.y < size.height

    override fun mouseMoved(x: Double, y: Double) {
        val position = position(x, y)
        scene.sendPointerEvent(PointerEventType.Move, position)
        slots.move(position, guiScale * 5)
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        val position = position(x, y)
        if (button !in 0..2 || !contains(position)) return false
        pressedButtons.add(button)
        scene.sendPointerEvent(PointerEventType.Press, position, button = pointerButton(button))
        slots.move(position, guiScale * 5)
        if (button == 0) slots.press(position)
        return true
    }

    override fun mouseReleased(x: Double, y: Double, button: Int): Boolean {
        if (!pressedButtons.remove(button)) return false
        val position = position(x, y)
        scene.sendPointerEvent(PointerEventType.Release, position, button = pointerButton(button))
        slots.move(position, guiScale * 5)
        if (button == 0) slots.release(position)
        return true
    }

    override fun mouseDragged(x: Double, y: Double, button: Int): Boolean {
        // MouseHandler 同时发送 mouseMoved，所以这里仅维持捕获标记。
        return button in pressedButtons
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        val position = position(x, y)
        if (!contains(position)) return false
        slots.cancelPress()
        scene.sendPointerEvent(
            PointerEventType.Scroll, position,
            scrollDelta = Offset(-scrollX.toFloat(), -scrollY.toFloat()),
        )
        return true
    }

    override fun keyPressed(key: Int, scanCode: Int, modifiers: Int): Boolean =
        scene.sendKeyEvent(keyboard.key(key, modifiers, pressed = true))

    override fun keyReleased(key: Int, scanCode: Int, modifiers: Int): Boolean =
        scene.sendKeyEvent(keyboard.key(key, modifiers, pressed = false))

    override fun charTyped(character: Char, modifiers: Int): Boolean {
        val typed = keyboard.character(character, modifiers)
        return typed?.let(scene::sendKeyEvent) ?: character.isHighSurrogate()
    }

    private fun pointerButton(button: Int) = when (button) {
        1 -> PointerButton.Secondary
        2 -> PointerButton.Tertiary
        else -> PointerButton.Primary
    }

    override fun close() {
        if (closed) return
        closed = true
        slots.close()
        scene.close()
    }
}
