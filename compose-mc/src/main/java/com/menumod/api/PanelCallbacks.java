package com.menumod.api;

/** 事件在客户端线程执行。用行 id 查询下游自己的业务数据。 */
public interface PanelCallbacks {
    default void onInputChanged(String text) {}
    default void onInputSubmitted(String text) {}
    default void onItemHovered(String rowId, boolean hovered) {}
    default void onItemClicked(String rowId) {}
}
