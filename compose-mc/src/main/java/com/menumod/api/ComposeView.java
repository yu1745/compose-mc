package com.menumod.api;

import net.minecraft.client.gui.GuiGraphics;

/** 在客户端线程内使用。鼠标事件使用相对于面板左上角的 GUI 坐标。 */
public interface ComposeView extends AutoCloseable {
    void render(GuiGraphics graphics, int x, int y, int width, int height);

    void mouseMoved(double x, double y);
    boolean mouseClicked(double x, double y, int button);
    boolean mouseReleased(double x, double y, int button);
    boolean mouseDragged(double x, double y, int button);
    boolean mouseScrolled(double x, double y, double scrollX, double scrollY);
    boolean keyPressed(int key, int scanCode, int modifiers);
    boolean keyReleased(int key, int scanCode, int modifiers);
    boolean charTyped(char character, int modifiers);

    @Override
    void close();
}
