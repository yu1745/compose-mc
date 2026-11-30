package com.menumod.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.menumod.api.PanelCallbacks
import com.menumod.api.PanelModel
import com.menumod.runtime.ModelPanelState

/** 可嵌入其他 Compose 布局的菜单页，局部编辑状态随组件保留。 */
@Composable
fun MenuPanel(model: PanelModel, callbacks: PanelCallbacks, modifier: Modifier = Modifier) {
    val state = remember(callbacks) { ModelPanelState(model, callbacks) }
    LaunchedEffect(model) { state.setModel(model) }
    state.Content(modifier)
}
