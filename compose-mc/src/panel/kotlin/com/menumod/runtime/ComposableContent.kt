package com.menumod.runtime

import androidx.compose.runtime.Composable

/** 下游入口实现此接口，并提供公开的无参构造函数。 */
interface ComposableContent {
    @Composable
    fun Content()
}
