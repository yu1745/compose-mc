package com.menumod;

import com.menumod.api.ComposePanels;
import com.menumod.api.PanelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class GlDemoScreen extends PanelScreen {
    public GlDemoScreen(Screen parent) {
        super(parent, Component.literal("menumod"),
                () -> ComposePanels.createComposableView(GlDemoScreen.class, "com.menumod.menu.DemoContent"));
    }
}
