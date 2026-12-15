package com.breakinblocks.neosync.compat.nuclearradiation;

import com.breakinblocks.neosync.api.shell.ShellStateComponent;
import com.breakinblocks.neosync.api.shell.ShellStateComponentFactoryRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public class NuclearRadiationShellStateComponentFactory
        implements ShellStateComponentFactoryRegistry.ShellStateComponentFactory {
    @Override
    public ShellStateComponent empty() {
        return new StoredExposure();
    }

    @Override
    public ShellStateComponent of(ServerPlayer player) {
        return new AbsorbedExposure(player);
    }

    private static final class StoredExposure extends NuclearRadiationShellStateComponent {
        private CompoundTag exposure;

        @Override
        @Nullable
        protected CompoundTag getExposure() {
            return this.exposure;
        }

        @Override
        protected void setExposure(@Nullable CompoundTag exposure) {
            this.exposure = exposure;
        }
    }

    private static final class AbsorbedExposure extends NuclearRadiationShellStateComponent {
        private final ServerPlayer player;

        private AbsorbedExposure(ServerPlayer player) {
            this.player = player;
        }

        @Override
        @Nullable
        protected CompoundTag getExposure() {
            return NuclearRadiationExposure.get(this.player);
        }

        @Override
        protected void setExposure(@Nullable CompoundTag exposure) {
            NuclearRadiationExposure.set(this.player, exposure);
        }
    }
}
