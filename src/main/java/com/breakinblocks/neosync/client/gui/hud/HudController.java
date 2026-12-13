package com.breakinblocks.neosync.client.gui.hud;

import com.breakinblocks.neosync.NeoSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = NeoSync.MOD_ID, value = Dist.CLIENT)
public final class HudController {
    private static Boolean wasHudHidden;

    private HudController() {}

    public static void show() {
        setHudHidden(false);
    }

    public static void hide() {
        setHudHidden(true);
    }

    public static void restore() {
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
