package com.menumod.runtime

import com.menumod.api.ComposeView
import com.menumod.api.PanelCallbacks
import com.menumod.api.PanelModel
import com.menumod.api.PanelView
import com.menumod.boot.Bootstrap
import com.menumod.boot.ComposableLoader
import com.menumod.gl.ComposeGlView
import com.menumod.gl.SkiaGl
import org.jetbrains.skiko.Library
import java.nio.file.Path

class PanelRuntime(nativeDirectory: Path) : Bootstrap.Runtime {
    init {
        val property = "skiko.library.path"
        val original = System.setProperty(property, nativeDirectory.toString())
        try {
            Library.load()
        } finally {
            if (original == null) System.clearProperty(property) else System.setProperty(property, original)
        }
    }

    override fun createView(model: PanelModel, callbacks: PanelCallbacks): PanelView {
        val state = ModelPanelState(model, callbacks)
        return ModelView(state, ComposeGlView { state.Content() })
    }

    override fun createComposableView(anchor: Class<*>, implementation: String): ComposeView {
        val loader = ComposableLoader(javaClass.classLoader, anchor, implementation)
        val content = loader.loadClass(implementation).asSubclass(ComposableContent::class.java)
            .getConstructor().newInstance()
        return ComposeGlView { content.Content() }
    }

    override fun close() = SkiaGl.close()

    private class ModelView(
        private val state: ModelPanelState,
        delegate: ComposeView,
    ) : PanelView, ComposeView by delegate {
        override fun setModel(model: PanelModel) = state.setModel(model)
    }
}
