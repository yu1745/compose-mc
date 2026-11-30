package com.menumod.menu

import androidx.compose.runtime.Composable
import com.menumod.api.PanelCallbacks
import com.menumod.api.PanelModel
import com.menumod.runtime.ComposableContent
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class DemoContent : ComposableContent {
    private val model = PanelModel(
        "工厂物料",
        "原生物品与 Compose 文本 · 滚动查看库存",
        PanelModel.Input("输入文字，按回车确认", ""),
        List(60) { index ->
            val (item, name) = when (index % 5) {
                0 -> Items.IRON_INGOT to "铁锭"
                1 -> Items.FURNACE to "熔炉"
                2 -> Items.REDSTONE to "红石"
                3 -> Items.COPPER_INGOT to "铜锭"
                else -> Items.HOPPER to "漏斗"
            }
            PanelModel.ItemRow(index.toString(), name, ItemStack(item, index % 32 + 2), "库存 #${index + 1}")
        },
    )
    private val callbacks = object : PanelCallbacks {
        override fun onItemClicked(rowId: String) {
            println("[menumod-demo] clicked row $rowId")
        }

        override fun onInputSubmitted(text: String) {
            println("[menumod-demo] input submitted: $text")
        }
    }

    @Composable
    override fun Content() {
        MenuPanel(model, callbacks)
    }
}
