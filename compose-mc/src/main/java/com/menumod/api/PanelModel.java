package com.menumod.api;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

/** 一次完整的面板快照。行的 id 必须唯一，更新和重排时应保持稳定。 */
public record PanelModel(String heading, String description, Input input, List<ItemRow> rows) {
    public PanelModel {
        Objects.requireNonNull(heading);
        Objects.requireNonNull(description);
        rows = List.copyOf(rows);
    }

    /** input 为 null 时隐藏输入框。 */
    public record Input(String placeholder, String text) {
        public Input {
            Objects.requireNonNull(placeholder);
            Objects.requireNonNull(text);
        }
    }

    public record ItemRow(String id, String label, ItemStack stack, String detail) {
        public ItemRow {
            Objects.requireNonNull(id);
            Objects.requireNonNull(label);
            Objects.requireNonNull(detail);
            stack = stack.copy();
        }

        @Override
        public ItemStack stack() {
            return stack.copy();
        }
    }
}
