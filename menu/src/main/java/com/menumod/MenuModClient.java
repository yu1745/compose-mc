package com.menumod;

import com.menumod.api.ComposePanels;
import com.mojang.brigadier.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "menumod", dist = Dist.CLIENT)
public final class MenuModClient {
    public MenuModClient() {
        ComposePanels.registerComposablePackage(MenuModClient.class, "com.menumod.menu");
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("menu4").executes(context -> {
            var minecraft = Minecraft.getInstance();
            minecraft.tell(() -> minecraft.setScreen(demoScreen()));
            return Command.SINGLE_SUCCESS;
        }));
    }

    public static Screen demoScreen() {
        return new GlDemoScreen(Minecraft.getInstance().screen);
    }
}
