@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package com.menumod.gl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.NodeCoordinator
import androidx.compose.ui.unit.dp
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.world.item.ItemStack
import org.lwjgl.opengl.GL33C.GL_SCISSOR_BOX
import org.lwjgl.opengl.GL33C.glGetIntegerv
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal val LocalItemSlots = staticCompositionLocalOf<ItemSlots> { error("MinecraftItemSlot requires a ComposeGlView") }

/** 在 Compose 中预留物品位置，实际绘制由 Minecraft 完成。 */
@Composable
fun MinecraftItemSlot(
    item: ItemStack,
    modifier: Modifier = Modifier,
    count: Int = item.count,
    onHover: (Boolean) -> Unit = {},
    onClick: () -> Unit = {},
) {
    val slots = LocalItemSlots.current
    val stack = rememberUpdatedState(item)
    val quantity = rememberUpdatedState(count)
    val hover = rememberUpdatedState(onHover)
    val click = rememberUpdatedState(onClick)
    val slot = remember(slots) {
        ItemSlots.Slot({ stack.value }, { quantity.value }, { hover.value(it) }, { click.value() })
    }
    DisposableEffect(slots, slot) {
        slots.add(slot)
        onDispose { slots.remove(slot) }
    }
    Box(modifier.size(24.dp).onGloballyPositioned { slot.coordinates = it })
}

// LazyColumn 缓存的节点可能仍在布局树中，但未参与当前帧的放置。
private fun LayoutCoordinates.isPlacedInScene(): Boolean {
    if (!isAttached) return false
    var node = (this as? NodeCoordinator)?.layoutNode
    while (node != null) {
        if (!node.isPlaced || node.isDeactivated) return false
        node = node.parent
    }
    return true
}

internal class ItemSlots {
    class Slot(
        val item: () -> ItemStack,
        val count: () -> Int,
        val onHover: (Boolean) -> Unit,
        val onClick: () -> Unit,
    ) {
        var coordinates: LayoutCoordinates? = null
    }

    private data class Placed(val slot: Slot, val bounds: Rect, val clip: Rect)
    private val slots = LinkedHashSet<Slot>()
    private var visible = emptyList<Placed>()
    private var pointer: Offset? = null
    private var hovered: Slot? = null
    private var pressed: Slot? = null
    private var pressPosition = Offset.Zero

    fun add(slot: Slot) { slots.add(slot) }
    fun remove(slot: Slot) { slots.remove(slot) }

    fun render(graphics: GuiGraphics, x: Int, y: Int, scale: Float, viewport: Rect) {
        visible = slots.mapNotNull { slot ->
            val coordinates = slot.coordinates?.takeIf { it.isPlacedInScene() } ?: return@mapNotNull null
            val bounds = coordinates.boundsInWindow(clipBounds = false)
            val clip = coordinates.boundsInWindow(clipBounds = true).intersect(viewport)
            if (clip.isEmpty) null else Placed(slot, bounds, clip)
        }
        val mc = Minecraft.getInstance()
        val scissor = IntArray(4)
        for ((slot, bounds, clip) in visible) {
            val item = slot.item()
            if (item.isEmpty) continue
            val left = x + clip.left / scale
            val top = y + clip.top / scale
            val right = x + clip.right / scale
            val bottom = y + clip.bottom / scale
            val framebufferHeight = mc.window.height
            graphics.enableScissor(floor(left).toInt(), floor(top).toInt(), ceil(right).toInt(), ceil(bottom).toInt())
            try {
                // 与 GuiGraphics 已有的裁剪栈相交，同时保留 Compose 的物理像素边界。
                glGetIntegerv(GL_SCISSOR_BOX, scissor)
                val pixelLeft = maxOf(scissor[0], (x * scale + clip.left).roundToInt())
                val pixelRight = minOf(scissor[0] + scissor[2], (x * scale + clip.right).roundToInt())
                val pixelBottom = maxOf(scissor[1], framebufferHeight - (y * scale + clip.bottom).roundToInt())
                val pixelTop = minOf(scissor[1] + scissor[3], framebufferHeight - (y * scale + clip.top).roundToInt())
                if (pixelRight <= pixelLeft || pixelTop <= pixelBottom) continue
                RenderSystem.enableScissor(pixelLeft, pixelBottom, pixelRight - pixelLeft, pixelTop - pixelBottom)
                val pose = graphics.pose()
                pose.pushPose()
                try {
                    pose.translate(x + bounds.center.x / scale - 8f, y + bounds.center.y / scale - 8f, 0f)
                    graphics.renderItem(item, 0, 0)
                    val count = slot.count()
                    graphics.renderItemDecorations(mc.font, item, 0, 0, if (count == 1) "" else count.toString())
                    graphics.flush()
                } finally {
                    pose.popPose()
                }
            } finally {
                graphics.disableScissor()
            }
        }
        updateHover()
    }

    private fun hit(position: Offset): Slot? =
        visible.lastOrNull { it.slot in slots && it.clip.contains(position) }?.slot

    private fun updateHover() {
        val next = pointer?.let(::hit)
        if (next === hovered) return
        val previous = hovered
        hovered = next
        previous?.onHover?.invoke(false)
        next?.onHover?.invoke(true)
    }

    fun move(position: Offset, dragLimitPx: Float) {
        pointer = position
        if (pressed != null && (position - pressPosition).getDistance() > dragLimitPx) pressed = null
        updateHover()
    }

    fun press(position: Offset) {
        pressed = hit(position)
        pressPosition = position
    }

    fun release(position: Offset) {
        val target = pressed
        pressed = null
        if (target != null && hit(position) === target) target.onClick()
    }

    fun cancelPress() { pressed = null }

    fun close() {
        pointer = null
        pressed = null
        visible = emptyList()
        updateHover()
    }
}
