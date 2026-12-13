package com.breakinblocks.neosync.data;

import com.breakinblocks.neosync.NeoSync;
import com.breakinblocks.neosync.common.block.SyncBlocks;
import com.breakinblocks.neosync.common.item.SyncItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public final class SyncAdvancementProvider extends AdvancementSubProvider {
    public SyncAdvancementProvider(BootstrapContext<Advancement> output) {
        super(output);
    }

    @Override
    public void generate() {
        HolderGetter<Block> blocks = this.output.lookup(Registries.BLOCK);
        AdvancementHolder root = Advancement.Builder.advancement()
                .rootDisplay(
                        SyncItems.SYNC_CORE.get(),
                        Component.translatable("advancements.neosync.root.title"),
                        Component.translatable("advancements.neosync.root.description"),
                        Identifier.withDefaultNamespace("block/gray_concrete"),
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        "has_sync_core", InventoryChangeTrigger.TriggerInstance.hasItems(SyncItems.SYNC_CORE.get()))
                .save(this.output, NeoSync.locate("main/root").toString());

        Advancement.Builder.advancement()
                .parent(root)
                .display(
                        SyncBlocks.SHELL_CONSTRUCTOR.get().asItem(),
                        Component.translatable("advancements.neosync.place_constructor.title"),
                        Component.translatable("advancements.neosync.place_constructor.description"),
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        "placed_constructor",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(
                                blocks, SyncBlocks.SHELL_CONSTRUCTOR.get()))
                .addCriterion(
                        "placed_zero_point_constructor",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(
                                blocks, SyncBlocks.ZERO_POINT_SHELL_CONSTRUCTOR.get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(this.output, NeoSync.locate("main/place_constructor").toString());

        Advancement.Builder.advancement()
                .parent(root)
                .display(
                        SyncBlocks.SHELL_STORAGE.get().asItem(),
                        Component.translatable("advancements.neosync.place_storage.title"),
                        Component.translatable("advancements.neosync.place_storage.description"),
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        "placed_storage",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(blocks, SyncBlocks.SHELL_STORAGE.get()))
                .addCriterion(
                        "placed_zero_point_storage",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(
                                blocks, SyncBlocks.ZERO_POINT_SHELL_STORAGE.get()))
                .addCriterion(
                        "placed_manual_storage",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(
                                blocks, SyncBlocks.MANUAL_SHELL_STORAGE.get()))
                .requirements(AdvancementRequirements.Strategy.OR)
                .save(this.output, NeoSync.locate("main/place_storage").toString());

        Advancement.Builder.advancement()
                .parent(root)
                .display(
                        SyncBlocks.TREADMILL.get().asItem(),
                        Component.translatable("advancements.neosync.place_treadmill.title"),
                        Component.translatable("advancements.neosync.place_treadmill.description"),
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion(
                        "placed_treadmill",
                        ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(blocks, SyncBlocks.TREADMILL.get()))
                .save(this.output, NeoSync.locate("main/place_treadmill").toString());

        AdvancementHolder firstSync = Advancement.Builder.advancement()
                .parent(root)
                .display(
                        SyncBlocks.SHELL_STORAGE.get().asItem(),
                        Component.translatable("advancements.neosync.first_sync.title"),
                        Component.translatable("advancements.neosync.first_sync.description"),
                        AdvancementType.TASK,
                        true,
                        true,
                        false)
                .addCriterion("synced", impossible())
                .save(this.output, NeoSync.locate("main/first_sync").toString());

        Advancement.Builder.advancement()
                .parent(firstSync)
                .display(
                        SyncItems.SYNC_CORE.get(),
                        Component.translatable("advancements.neosync.cross_dim_sync.title"),
                        Component.translatable("advancements.neosync.cross_dim_sync.description"),
                        AdvancementType.GOAL,
                        true,
                        true,
                        false)
                .addCriterion("synced_cross_dim", impossible())
                .save(this.output, NeoSync.locate("main/cross_dim_sync").toString());
    }

    private static Criterion<ImpossibleTrigger.TriggerInstance> impossible() {
        return CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance());
    }
}
