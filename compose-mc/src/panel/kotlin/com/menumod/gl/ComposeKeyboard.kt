@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.menumod.gl

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.asAwtTransferable
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW.*
import java.awt.Component
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyEvent as AwtKeyEvent

internal class ComposeKeyboard {
    private val eventSource = object : Component() {}
    private var highSurrogate: Char? = null

    fun key(key: Int, modifiers: Int, pressed: Boolean) = KeyEvent(
        key = mapKey(key),
        type = if (pressed) KeyEventType.KeyDown else KeyEventType.KeyUp,
        isShiftPressed = modifiers and GLFW_MOD_SHIFT != 0,
        isCtrlPressed = modifiers and GLFW_MOD_CONTROL != 0,
        isAltPressed = modifiers and GLFW_MOD_ALT != 0,
        isMetaPressed = modifiers and GLFW_MOD_SUPER != 0,
    )

    fun character(character: Char, modifiers: Int): KeyEvent? {
        val leading = highSurrogate
        highSurrogate = character.takeIf { it.isHighSurrogate() }
        if (highSurrogate != null || character.isISOControl()) return null
        val codePoint = if (character.isLowSurrogate()) {
            if (leading == null) return null
            Character.toCodePoint(leading, character)
        } else {
            character.code
        }

        // Compose Desktop 以 AWT KEY_TYPED 区分文本与物理按键。
        val typed = AwtKeyEvent(
            eventSource, AwtKeyEvent.KEY_TYPED, System.currentTimeMillis(), 0,
            AwtKeyEvent.VK_UNDEFINED, leading?.takeIf { character.isLowSurrogate() } ?: character,
        )
        return KeyEvent(
            key = Key.Unknown, type = KeyEventType.Unknown, codePoint = codePoint,
            isShiftPressed = modifiers and GLFW_MOD_SHIFT != 0,
            isCtrlPressed = modifiers and GLFW_MOD_CONTROL != 0,
            isAltPressed = modifiers and GLFW_MOD_ALT != 0,
            isMetaPressed = modifiers and GLFW_MOD_SUPER != 0,
            nativeEvent = typed,
        )
    }

    private fun mapKey(key: Int): Key = when (key) {
        // GLFW 和 AWT 的字母、数字键码相同。
        in GLFW_KEY_A..GLFW_KEY_Z, in GLFW_KEY_0..GLFW_KEY_9 -> Key(key)
        in GLFW_KEY_F1..GLFW_KEY_F12 -> Key(AwtKeyEvent.VK_F1 + key - GLFW_KEY_F1)
        in GLFW_KEY_KP_0..GLFW_KEY_KP_9 -> Key(
            AwtKeyEvent.VK_NUMPAD0 + key - GLFW_KEY_KP_0, AwtKeyEvent.KEY_LOCATION_NUMPAD,
        )
        GLFW_KEY_SPACE -> Key.Spacebar
        GLFW_KEY_APOSTROPHE -> Key.Apostrophe
        GLFW_KEY_COMMA -> Key.Comma
        GLFW_KEY_MINUS -> Key.Minus
        GLFW_KEY_PERIOD -> Key.Period
        GLFW_KEY_SLASH -> Key.Slash
        GLFW_KEY_SEMICOLON -> Key.Semicolon
        GLFW_KEY_EQUAL -> Key.Equals
        GLFW_KEY_LEFT_BRACKET -> Key.LeftBracket
        GLFW_KEY_BACKSLASH -> Key.Backslash
        GLFW_KEY_RIGHT_BRACKET -> Key.RightBracket
        GLFW_KEY_GRAVE_ACCENT -> Key.Grave
        GLFW_KEY_ESCAPE -> Key.Escape
        GLFW_KEY_ENTER -> Key.Enter
        GLFW_KEY_TAB -> Key.Tab
        GLFW_KEY_BACKSPACE -> Key.Backspace
        GLFW_KEY_INSERT -> Key.Insert
        GLFW_KEY_DELETE -> Key.Delete
        GLFW_KEY_LEFT -> Key.DirectionLeft
        GLFW_KEY_RIGHT -> Key.DirectionRight
        GLFW_KEY_UP -> Key.DirectionUp
        GLFW_KEY_DOWN -> Key.DirectionDown
        GLFW_KEY_PAGE_UP -> Key.PageUp
        GLFW_KEY_PAGE_DOWN -> Key.PageDown
        GLFW_KEY_HOME -> Key.MoveHome
        GLFW_KEY_END -> Key.MoveEnd
        GLFW_KEY_CAPS_LOCK -> Key.CapsLock
        GLFW_KEY_SCROLL_LOCK -> Key.ScrollLock
        GLFW_KEY_NUM_LOCK -> Key.NumLock
        GLFW_KEY_PRINT_SCREEN -> Key.PrintScreen
        GLFW_KEY_PAUSE -> Key.Break
        GLFW_KEY_KP_DECIMAL -> Key.NumPadDot
        GLFW_KEY_KP_DIVIDE -> Key.NumPadDivide
        GLFW_KEY_KP_MULTIPLY -> Key.NumPadMultiply
        GLFW_KEY_KP_SUBTRACT -> Key.NumPadSubtract
        GLFW_KEY_KP_ADD -> Key.NumPadAdd
        GLFW_KEY_KP_ENTER -> Key.NumPadEnter
        GLFW_KEY_KP_EQUAL -> Key.NumPadEquals
        GLFW_KEY_LEFT_SHIFT -> Key.ShiftLeft
        GLFW_KEY_RIGHT_SHIFT -> Key.ShiftRight
        GLFW_KEY_LEFT_CONTROL -> Key.CtrlLeft
        GLFW_KEY_RIGHT_CONTROL -> Key.CtrlRight
        GLFW_KEY_LEFT_ALT -> Key.AltLeft
        GLFW_KEY_RIGHT_ALT -> Key.AltRight
        GLFW_KEY_LEFT_SUPER -> Key.MetaLeft
        GLFW_KEY_RIGHT_SUPER -> Key.MetaRight
        GLFW_KEY_MENU -> Key.Menu
        else -> Key.Unknown
    }
}

internal object MinecraftClipboard : Clipboard {
    override val nativeClipboard get() = Minecraft.getInstance().keyboardHandler

    override suspend fun getClipEntry(): ClipEntry? =
        nativeClipboard.clipboard.takeIf(String::isNotEmpty)?.let { ClipEntry(StringSelection(it)) }

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val text = clipEntry?.asAwtTransferable?.let {
            if (it.isDataFlavorSupported(DataFlavor.stringFlavor)) it.getTransferData(DataFlavor.stringFlavor) as? String else null
        }
        nativeClipboard.clipboard = text.orEmpty()
    }
}
