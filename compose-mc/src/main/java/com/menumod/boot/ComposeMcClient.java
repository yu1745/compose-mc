package com.menumod.boot;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

@Mod(value = "composemc", dist = Dist.CLIENT)
public final class ComposeMcClient {
    public ComposeMcClient() {
        Bootstrap.validatePlatform();
        NeoForge.EVENT_BUS.addListener(this::onShutdown);
    }

    private void onShutdown(GameShuttingDownEvent event) {
        Bootstrap.close();
    }
}
