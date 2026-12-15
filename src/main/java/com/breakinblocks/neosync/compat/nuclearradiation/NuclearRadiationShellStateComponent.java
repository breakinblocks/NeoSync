package com.breakinblocks.neosync.compat.nuclearradiation;

import com.breakinblocks.neosync.api.shell.ShellStateComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

public abstract class NuclearRadiationShellStateComponent extends ShellStateComponent {
    private static final String ID = "neosync:nuclear_radiation";
    private static final String KEY = "exposure";

    @Override
    public String getId() {
        return ID;
    }

    @Nullable
    protected abstract CompoundTag getExposure();

    protected abstract void setExposure(@Nullable CompoundTag exposure);

    @Override
    public void clone(ShellStateComponent component) {
        NuclearRadiationShellStateComponent other = component.as(NuclearRadiationShellStateComponent.class);
        if (other != null) {
            CompoundTag exposure = other.getExposure();
            this.setExposure(exposure == null ? null : exposure.copy());
        }
    }

    @Override
    protected void readComponentNbt(CompoundTag nbt) {
        this.setExposure(
                nbt.contains(KEY, Tag.TAG_COMPOUND) ? nbt.getCompound(KEY).copy() : null);
    }

    @Override
    protected CompoundTag writeComponentNbt(CompoundTag nbt) {
        CompoundTag exposure = this.getExposure();
        if (exposure != null) {
            nbt.put(KEY, exposure.copy());
        }
        return nbt;
    }
}
