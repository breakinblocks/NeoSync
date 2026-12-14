package com.breakinblocks.neosync;

import com.breakinblocks.neosync.client.render.SyncRenderers;
import com.breakinblocks.neosync.common.block.SyncBlocks;
import com.breakinblocks.neosync.common.block.entity.SyncBlockEntities;
import com.breakinblocks.neosync.common.command.SyncCommands;
import com.breakinblocks.neosync.common.config.SyncClientConfig;
import com.breakinblocks.neosync.common.config.SyncConfig;
import com.breakinblocks.neosync.common.entity.ShellDestinationPreparation;
import com.breakinblocks.neosync.common.item.SyncCreativeTabs;
import com.breakinblocks.neosync.common.item.SyncItems;
import com.breakinblocks.neosync.compat.curios.CuriosCompat;
import com.breakinblocks.neosync.compat.mekanism.MekanismCompat;
import com.breakinblocks.neosync.compat.thirst.ThirstCompat;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(NeoSync.MOD_ID)
public class NeoSync {
    public static final String MOD_ID = "neosync";
    public static final String NAME = "NeoSync";

    public NeoSync(IEventBus modEventBus, ModContainer container, Dist dist) {
        container.registerConfig(ModConfig.Type.COMMON, SyncConfig.SPEC, MOD_ID + "-common.toml");
        container.registerConfig(ModConfig.Type.CLIENT, SyncClientConfig.SPEC, MOD_ID + "-client.toml");

        SyncBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        SyncCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        SyncBlocks.BLOCKS.register(modEventBus);
        ShellDestinationPreparation.TICKET_TYPES.register(modEventBus);
        SyncItems.ITEMS.register(modEventBus);

        SyncCommands.init();
        CuriosCompat.init();
        MekanismCompat.init();
        ThirstCompat.init();

        if (dist.isClient()) {
            modEventBus.addListener(this::onClientSetup);
        }
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        SyncRenderers.initClient();
    }

    public static Identifier locate(String location) {
        return Identifier.fromNamespaceAndPath(MOD_ID, location);
    }
}
