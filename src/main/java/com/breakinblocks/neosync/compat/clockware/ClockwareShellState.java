package com.breakinblocks.neosync.compat.clockware;

import com.breakinblocks.neosync.api.shell.ShellStateComponent;
import com.breakinblocks.neosync.api.shell.ShellStateComponentFactoryRegistry;
import com.breakinblocks.neosync.common.utils.nbt.SyncRegistries;
import java.util.Collection;
import mors.clockware.injection.ClockwareInject;
import mors.clockware.item.ClockwareSlotType;
import mors.clockware.utils.Clockware_Util;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ClockwareShellState extends ShellStateComponent {
    private final NonNullList<ItemStack> slots;

    @Nullable
    private final ServerPlayer player;

    private ClockwareShellState(@Nullable ServerPlayer player) {
        this.player = player;
        this.slots = player == null
                ? NonNullList.withSize(ClockwareSlotType.values().length, ItemStack.EMPTY)
                : ((ClockwareInject) player).clockware$getClockwareInventory();
    }

    public static void register() {
        ShellStateComponentFactoryRegistry.getInstance().register(ClockwareShellState::new);
    }

    @Override
    public String getId() {
        return "neosync:clockware";
    }

    @Override
    public Collection<ItemStack> getItems() {
        return this.slots;
    }

    @Override
    public void clone(ShellStateComponent component) {
        ClockwareShellState source = component.as(ClockwareShellState.class);
        if (source == null) {
            return;
        }
        if (this.player != null) {
            source.equip(this.player);
            Clockware_Util.syncClockware(this.player);
        } else {
            for (int i = 0; i < this.slots.size(); i++) {
                this.slots.set(i, source.slots.get(i).copy());
            }
        }
    }

    public void equip(LivingEntity body) {
        ClockwareInject wearer = (ClockwareInject) body;
        for (ClockwareSlotType slot : ClockwareSlotType.values()) {
            wearer.clockware$setClockwareBySlot(
                    slot, this.slots.get(slot.getIndex()).copy());
        }
    }

    @Override
    protected void readComponentNbt(CompoundTag nbt) {
        this.slots.clear();
        ContainerHelper.loadAllItems(nbt, this.slots, SyncRegistries.provider());
    }

    @Override
    protected CompoundTag writeComponentNbt(CompoundTag nbt) {
        return ContainerHelper.saveAllItems(nbt, this.slots, SyncRegistries.provider());
    }
}
