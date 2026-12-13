package com.breakinblocks.neosync.data;

import com.breakinblocks.neosync.NeoSync;
import com.breakinblocks.neosync.common.item.SyncItems;
import com.breakinblocks.neosync.compat.guideme.GuideMeCompat;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

public final class SyncRecipeProvider extends RecipeProvider {
    protected SyncRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements, NeoSync.MOD_ID);
    }

    @Override
    protected void buildRecipes() {
        ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, SyncItems.SYNC_CORE.get())
                .pattern("DOD")
                .pattern("Q#Q")
                .pattern("ERE")
                .define('D', Items.DAYLIGHT_DETECTOR)
                .define('O', Items.LAPIS_BLOCK)
                .define('Q', Items.QUARTZ)
                .define('#', Items.ENDER_PEARL)
                .define('E', Items.EMERALD)
                .define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_ender_pearl", has(Items.ENDER_PEARL))
                .save(this.output);

        ShapedRecipeBuilder.shaped(items, RecipeCategory.REDSTONE, SyncItems.SHELL_CONSTRUCTOR.get())
                .pattern("CSC")
                .pattern("GGG")
                .pattern("CRC")
                .define('C', Items.CONCRETE.gray())
                .define('S', SyncItems.SYNC_CORE.get())
                .define('G', Items.GLASS_PANE)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_sync_core", has(SyncItems.SYNC_CORE.get()))
                .save(this.output);

        ShapedRecipeBuilder.shaped(items, RecipeCategory.REDSTONE, SyncItems.SHELL_STORAGE.get())
                .pattern("CSC")
                .pattern("GIG")
                .pattern("CPC")
                .define('C', Items.CONCRETE.gray())
                .define('S', SyncItems.SYNC_CORE.get())
                .define('G', Items.GLASS_PANE)
                .define('I', Items.IRON_BLOCK)
                .define('P', Items.HEAVY_WEIGHTED_PRESSURE_PLATE)
                .unlockedBy("has_sync_core", has(SyncItems.SYNC_CORE.get()))
                .save(this.output);

        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.REDSTONE, SyncItems.ZERO_POINT_SHELL_CONSTRUCTOR.get())
                .requires(SyncItems.SHELL_CONSTRUCTOR.get())
                .requires(Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(this.output);

        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.REDSTONE, SyncItems.ZERO_POINT_SHELL_STORAGE.get())
                .requires(SyncItems.SHELL_STORAGE.get())
                .requires(Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(this.output);

        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.REDSTONE, SyncItems.MANUAL_SHELL_STORAGE.get())
                .requires(SyncItems.SHELL_STORAGE.get())
                .requires(Items.LEVER)
                .unlockedBy("has_shell_storage", has(SyncItems.SHELL_STORAGE.get()))
                .save(this.output);

        ShapedRecipeBuilder.shaped(items, RecipeCategory.REDSTONE, SyncItems.TREADMILL.get())
                .pattern("  D")
                .pattern("CCI")
                .pattern("GGR")
                .define('D', Items.DAYLIGHT_DETECTOR)
                .define('G', Items.CONCRETE.gray())
                .define('C', Items.CARPET.gray())
                .define('I', Items.IRON_BARS)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_daylight_detector", has(Items.DAYLIGHT_DETECTOR))
                .save(this.output);

        if (GuideMeCompat.isLoaded()) {
            ShapelessRecipeBuilder.shapeless(items, RecipeCategory.MISC, GuideMeCompat.createGuideTemplate())
                    .requires(Items.BOOK)
                    .requires(Items.REDSTONE, 3)
                    .unlockedBy("has_book", has(Items.BOOK))
                    .save(
                            this.output.withConditions(new ModLoadedCondition("guideme")),
                            ResourceKey.create(Registries.RECIPE, GuideMeCompat.GUIDE_ID));
        }
    }
}
