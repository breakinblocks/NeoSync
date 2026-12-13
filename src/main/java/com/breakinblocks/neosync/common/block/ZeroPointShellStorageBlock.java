package com.breakinblocks.neosync.common.block;

import com.breakinblocks.neosync.common.block.entity.ZeroPointShellStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ZeroPointShellStorageBlock extends ShellStorageBlock {
    public ZeroPointShellStorageBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ZeroPointShellStorageBlockEntity(pos, state);
    }
}
