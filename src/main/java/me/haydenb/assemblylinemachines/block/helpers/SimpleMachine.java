package me.haydenb.assemblylinemachines.block.helpers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.modporter.generated.assemblylinemachines.compat.Capability;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.modporter.generated.assemblylinemachines.compat.LazyOptional;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import com.modporter.generated.assemblylinemachines.compat.LegacyCapabilityProvider;
import com.modporter.generated.assemblylinemachines.compat.LegacyCapabilities;

public abstract class SimpleMachine<A extends AbstractContainerMenu> extends AbstractMachine<A> implements LegacyCapabilityProvider {

    protected final SimpleInventoryHandlerWrapper items;

    protected final LazyOptional<SimpleInventoryHandlerWrapper> itemHandler;

    public SimpleMachine(BlockEntityType<?> tileEntityTypeIn, int slotCount, MutableComponent name, int containerId, Class<A> clazz, boolean supp, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, slotCount, name, containerId, clazz, pos, state);
        items = new SimpleInventoryHandlerWrapper(this, supp);
        itemHandler = LazyOptional.of(() -> items);
    }

    public SimpleMachine(BlockEntityType<?> tileEntityTypeIn, int slotCount, MutableComponent name, int containerId, Class<A> clazz, BlockPos pos, BlockState state) {
        this(tileEntityTypeIn, slotCount, name, containerId, clazz, false, pos, state);
    }

    public <T> LazyOptional<T> getCapability(Capability<T> cap) {
        if (cap == LegacyCapabilities.ITEM_HANDLER) {
            return itemHandler.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (itemHandler != null) {
            itemHandler.invalidate();
            invalidateCapabilities();
        }
    }

    public boolean canBeExtracted(ItemStack stack, int slot) {
        return true;
    }

    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == LegacyCapabilities.ITEM_HANDLER) {
            return itemHandler.cast();
        }
        return LazyOptional.empty();
    }

    private class SimpleInventoryHandlerWrapper extends InvWrapper {

        private final boolean supp;

        SimpleInventoryHandlerWrapper(Container inv, boolean supportsExtract) {
            super(inv);
            this.supp = supportsExtract;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!supp || slot != 0 || !canBeExtracted(getItem(slot), slot)) {
                return ItemStack.EMPTY;
            } else {
                return super.extractItem(slot, amount, simulate);
            }
        }
    }
}
