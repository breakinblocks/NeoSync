package com.breakinblocks.neosync.compat.curios;

import com.breakinblocks.neosync.api.shell.ShellStateComponent;
import com.breakinblocks.neosync.api.shell.ShellStateComponentFactoryRegistry;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public class CuriosShellStateComponentFactory implements ShellStateComponentFactoryRegistry.ShellStateComponentFactory {
    @Override
    public ShellStateComponent empty() {
        return new StoredCurios();
    }

    @Override
    public ShellStateComponent of(ServerPlayer player) {
        return new WornCurios(player);
    }

    private static final class StoredCurios extends CuriosShellStateComponent {
        private ListTag curios = new ListTag();

        @Nullable
        private List<Worn> worn;

        @Override
        protected ListTag getCurios() {
            return this.curios.copy();
        }

        @Override
        protected void setCurios(ListTag curios) {
            this.curios = curios == null ? new ListTag() : curios.copy();
            this.worn = null;
        }

        @Override
        public List<Worn> getWorn() {
            if (this.worn == null) {
                this.worn = readWorn(this.curios);
            }
            return this.worn;
        }
    }

    private static final class WornCurios extends CuriosShellStateComponent {
        private final ServerPlayer player;

        private WornCurios(ServerPlayer player) {
            this.player = player;
        }

        @Override
        protected ListTag getCurios() {
            return CuriosApi.getCuriosInventory(this.player)
                    .map(WornCurios::save)
                    .orElseGet(ListTag::new);
        }

        @Override
        protected void setCurios(ListTag curios) {
            CuriosApi.getCuriosInventory(this.player).ifPresent(handler -> {
                handler.saveInventory(true);
                handler.loadInventory(curios);
                this.recoverUnrestored(handler, curios);
            });
        }

        private static ListTag save(ICuriosItemHandler handler) {
            ListTag curios = handler.saveInventory(false);
            for (int i = 0; i < curios.size(); i++) {
                CompoundTag slotType = curios.getCompound(i);
                handler.getStacksHandler(slotType.getString(IDENTIFIER))
                        .ifPresent(
                                stacksHandler -> slotType.putByteArray(RENDERS, renders(stacksHandler.getRenders())));
            }
            return curios;
        }

        private static byte[] renders(NonNullList<Boolean> renderStates) {
            byte[] renders = new byte[renderStates.size()];
            for (int i = 0; i < renders.length; i++) {
                renders[i] = (byte) (renderStates.get(i) ? 1 : 0);
            }
            return renders;
        }

        private void recoverUnrestored(ICuriosItemHandler handler, ListTag curios) {
            for (int i = 0; i < curios.size(); i++) {
                CompoundTag slotType = curios.getCompound(i);
                String identifier = slotType.getString(IDENTIFIER);
                ICurioStacksHandler slots = handler.getStacksHandler(identifier).orElse(null);
                this.recoverStacks(readSlots(slotType.getCompound(STACKS)), slots == null ? null : slots.getStacks());
                this.recoverStacks(
                        readSlots(slotType.getCompound(COSMETICS)), slots == null ? null : slots.getCosmeticStacks());
            }
        }

        private void recoverStacks(List<ItemStack> saved, @Nullable IDynamicStackHandler slots) {
            for (int i = 0; i < saved.size(); i++) {
                ItemStack stack = saved.get(i);
                if (stack.isEmpty()) {
                    continue;
                }

                // Curios loads by index. Independently decoded components can compare unequal after a successful load.
                ItemStack restored = slots != null && i < slots.getSlots() ? slots.getStackInSlot(i) : ItemStack.EMPTY;
                if (!ItemStack.isSameItem(stack, restored) || stack.getCount() != restored.getCount()) {
                    this.player.getInventory().placeItemBackInInventory(stack);
                }
            }
        }
    }
}
