package com.menumod.api;

import com.menumod.boot.Bootstrap;
import com.menumod.boot.ComposableLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 客户端桥接入口，签名只使用 Java 和 Minecraft 类型。 */
public final class ComposePanels {
    private ComposePanels() {}

    public static PanelView createView(PanelModel model, PanelCallbacks callbacks) {
        return Bootstrap.runtime().createView(model, callbacks);
    }

    public static Screen createScreen(Screen parent, Component title, PanelModel model, PanelCallbacks callbacks) {
        return new PanelScreen(parent, title, () -> createView(model, callbacks));
    }

    /** 注册可由其他模组在隔离场景内引用的布局包，由组件库在客户端初始化时调用。 */
    public static void registerComposablePackage(Class<?> modAnchor, String packageName) {
        ComposableLoader.registerPackage(modAnchor, packageName);
    }

    /** 入口实现 ComposableContent，并与当前模组的 Java 入口分包。 */
    public static ComposeView createComposableView(Class<?> modAnchor, String implementation) {
        return Bootstrap.runtime().createComposableView(modAnchor, implementation);
    }

    public static Screen createComposableScreen(Screen parent, Component title, Class<?> modAnchor, String implementation) {
        return new PanelScreen(parent, title, () -> createComposableView(modAnchor, implementation));
    }
}
