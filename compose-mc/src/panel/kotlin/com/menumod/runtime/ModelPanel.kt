package com.menumod.runtime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.menumod.api.PanelCallbacks
import com.menumod.api.PanelModel
import com.menumod.gl.MinecraftItemSlot

private val bodyStyle = TextStyle(color = Color(0xFFF4F6FA), fontSize = 13.sp)
private val mutedStyle = TextStyle(color = Color(0xFFC3CDDA), fontSize = 10.sp)

/** 给模型驱动的布局保留输入状态，支持提交新的模型快照。 */
class ModelPanelState(initialModel: PanelModel, private val callbacks: PanelCallbacks) {
    private var snapshot by mutableStateOf(initialModel)
    private var input by mutableStateOf(TextFieldValue(initialModel.input()?.text().orEmpty()))

    fun setModel(model: PanelModel) {
        val next = model.input()?.text().orEmpty()
        if (next != input.text) input = TextFieldValue(next, TextRange(next.length))
        snapshot = model
    }

    @Composable
    fun Content(modifier: Modifier = Modifier) {
        PanelContent(snapshot, input, callbacks, modifier) { value ->
            val changed = value.text != input.text
            input = value
            if (changed) callbacks.onInputChanged(value.text)
        }
    }
}

@Composable
private fun PanelContent(
    model: PanelModel,
    input: TextFieldValue,
    callbacks: PanelCallbacks,
    modifier: Modifier,
    onEdit: (TextFieldValue) -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.fillMaxSize().clip(shape).background(Color(0xC5222B38)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BasicText(model.heading, style = bodyStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold))
        if (model.description.isNotEmpty()) BasicText(model.description, style = mutedStyle)
        model.input()?.let { field ->
            BasicTextField(
                value = input,
                onValueChange = onEdit,
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xD1151B23), RoundedCornerShape(5.dp))
                    .border(1.dp, Color(0xFF64778B), RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                singleLine = true,
                textStyle = bodyStyle,
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { callbacks.onInputSubmitted(input.text) }),
                decorationBox = { fieldContent ->
                    Box {
                        if (input.text.isEmpty()) BasicText(field.placeholder(), style = bodyStyle.copy(color = mutedStyle.color))
                        fieldContent()
                    }
                },
            )
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(model.rows(), key = { it.id() }) { row ->
                var hovered by remember { mutableStateOf(false) }
                val stack = remember(row) { row.stack() }
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (hovered) Color(0xFF4A6278) else Color(0xB8334050), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MinecraftItemSlot(
                        stack,
                        onHover = {
                            hovered = it
                            callbacks.onItemHovered(row.id(), it)
                        },
                        onClick = { callbacks.onItemClicked(row.id()) },
                    )
                    BasicText(row.label(), Modifier.weight(1f), style = bodyStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicText(row.detail(), style = mutedStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
