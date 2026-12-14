package com.breakinblocks.neosync.client.gui.hud;

import com.breakinblocks.neosync.NeoSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = NeoSync.MOD_ID, value = Dist.CLIENT)
public final class HudController {
    private static Boolean wasHudHidden;
    private static long showPreparationAt;

    private HudController() {}

    public static void show() {
        setHudHidden(false);
    }

    public static void hide() {
        setHudHidden(true);
    }

    public static void waitForDestination() {
        showPreparationAt = Util.getMillis() + 500;
    }

    public static void destinationReady() {
        showPreparationAt = 0;
    }

    @SubscribeEvent
    public static void renderPreparation(RenderGuiEvent.Post event) {
        if (showPreparationAt != 0 && Util.getMillis() >= showPreparationAt) {
            var graphics = event.getGuiGraphics();
            graphics.centeredText(
                    Minecraft.getInstance().font,
                    Component.translatable("event.neosync.request.preparing"),
                    graphics.guiWidth() / 2,
                    graphics.guiHeight() - 45,
                    0xFFFFFFFF);
        }
    }

    public static void restore() {
        destinationReady();
        Hud hud = hud();
        if (hud == null) {
            wasHudHidden = null;
            return;
        }
        if (wasHudHidden != null) {
            if (hud.isHidden() != wasHudHidden) {
                hud.toggle();
            }
            wasHudHidden = null;
        }
    }

    private static void setHudHidden(boolean value) {
        Hud hud = hud();
        if (hud == null) {
            return;
        }
        if (wasHudHidden == null) {
            wasHudHidden = hud.isHidden();
        }
        if (hud.isHidden() != value) {
            hud.toggle();
        }
    }

    private static Hud hud() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.gui.hud;
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        restore();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        restore();
    }

    @SubscribeEvent
    public static void onClone(ClientPlayerNetworkEvent.Clone event) {
        restore();
    }
}
