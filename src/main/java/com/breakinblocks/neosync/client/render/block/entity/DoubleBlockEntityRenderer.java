package com.breakinblocks.neosync.client.render.block.entity;

import com.breakinblocks.neosync.common.block.entity.DoubleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;

public abstract class DoubleBlockEntityRenderer<
                T extends BlockEntity & DoubleBlockEntity, S extends BlockEntityRenderState>
        implements BlockEntityRenderer<T, S> {
    protected final BlockEntityRendererProvider.Context context;

    public DoubleBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    protected static <S extends BlockEntityRenderState> void submitMachineModel(
            SubmitNodeCollector collector, Model<? super S> model, S state, PoseStack poseStack, Identifier texture) {
        collector.submitModel(model, state, poseStack, texture, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        if (state.breakProgress != null) {
            collector
                    .order(1)
                    .submitCrumblingOverlay(
                            model,
                            state,
                            poseStack,
                            model.renderType(texture),
                            state.lightCoords,
                            OverlayTexture.NO_OVERLAY,
                            -1,
                            state.breakProgress);
        }
    }
}
