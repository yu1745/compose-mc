package com.menumod.api;

/** 可更新数据快照的 Compose 面板。 */
public interface PanelView extends ComposeView {
    void setModel(PanelModel model);
}
