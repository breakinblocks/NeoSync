package com.breakinblocks.neosync.data;

import com.breakinblocks.neosync.NeoSync;
import com.breakinblocks.neosync.common.entity.damage.FingerstickDamageSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

@EventBusSubscriber(modid = NeoSync.MOD_ID)
public final class SyncDataGenerators {
    private SyncDataGenerators() {}

    @SubscribeEvent
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.add(
                        Registries.DAMAGE_TYPE,
                        ctx -> ctx.register(
                                FingerstickDamageSource.FINGERSTICK,
                                new DamageType("neosync.fingerstick", DamageScaling.NEVER, 0.1F)))
                .recipe(SyncRecipeProvider::new)
                .lootTable(new LootTableProvider.SubProviderEntry(
                        SyncBlockLootSubProvider::new, LootContextParamSets.BLOCK))
                .advancement(SyncAdvancementProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(SyncBlockTagsProvider::new);
        event.createProvider(SyncLanguageProvider::new);
    }
}
