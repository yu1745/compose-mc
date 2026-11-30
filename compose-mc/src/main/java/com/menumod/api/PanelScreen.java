package com.menumod.api;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** 管理视图的布局、输入转发与生命周期。 */
public class PanelScreen extends Screen {
    private final Screen parent;
    private final Supplier<? extends ComposeView> views;
    private ComposeView view;
    private int panelX, panelY, panelWidth, panelHeight;

    public PanelScreen(Screen parent, Component title, Supplier<? extends ComposeView> views) {
        super(title);
        this.parent = parent;
        this.views = views;
    }

    @Override
    protected void init() {
        panelWidth = Math.max(1, Math.min(320, width - 16));
        panelHeight = Math.max(1, Math.min(208, height - 16));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        if (view == null) view = views.get();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        view.render(graphics, panelX, panelY, panelWidth, panelHeight);
    }

    @Override
    public void mouseMoved(double x, double y) {
        view.mouseMoved(x - panelX, y - panelY);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return view.mouseClicked(x - panelX, y - panelY, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return view.mouseReleased(x - panelX, y - panelY, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return view.mouseDragged(x - panelX, y - panelY, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return view.mouseScrolled(x - panelX, y - panelY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return view.keyPressed(key, scanCode, modifiers) || super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        return view.keyReleased(key, scanCode, modifiers) || super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return view.charTyped(character, modifiers) || super.charTyped(character, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        if (view != null) {
            view.close();
            view = null;
        }
        super.removed();
    }
}
