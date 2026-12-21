package com.breakinblocks.neosync.client.gui.hud;

import com.breakinblocks.neosync.NeoSync;
import net.minecraft.client.Minecraft;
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
        if (wasHudHidden == null) {
            return;
        }
        setHudHidden(wasHudHidden);
        wasHudHidden = null;
    }

    private static void setHudHidden(boolean value) {
        Boolean current = isHudHidden();
        if (current == null) {
            return;
        }
        if (wasHudHidden == null) {
            wasHudHidden = current;
        }
        applyHudHidden(value);
    }

    /**
     * 26.3: {@code Options.hideGui} was removed; the HUD is toggled through
     * {@code GuiRenderState.isHudHidden}, which Minecraft keeps private.
     */
    private static Boolean isHudHidden() {
        try {
            var state = guiRenderState();
            if (state == null) {
                return null;
            }
            var field = state.getClass().getField("isHudHidden");
            return (Boolean) field.get(state);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static void applyHudHidden(boolean value) {
        try {
            var state = guiRenderState();
            if (state == null) {
                return;
            }
            var field = state.getClass().getField("isHudHidden");
            field.setBoolean(state, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // HUD stays visible if the internal field is unavailable.
        }
    }

    private static Object guiRenderState() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return null;
        }
        try {
            var field = Minecraft.class.getDeclaredField("guiRenderState");
            field.setAccessible(true);
            return field.get(mc);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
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
