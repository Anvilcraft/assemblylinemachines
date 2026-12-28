package me.haydenb.assemblylinemachines.world;

import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.crafting.FluidInGroundRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import com.modporter.generated.assemblylinemachines.compat.LazyOptional;
import org.jetbrains.annotations.Nullable;

public class CapabilityChunkFluids {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AssemblyLineMachines.MODID);

    public static final net.neoforged.neoforge.registries.DeferredHolder<AttachmentType<?>, AttachmentType<ChunkFluidCapability>> CHUNK_FLUID =
            ATTACHMENT_TYPES.register("chunk_fluid", () ->
                    AttachmentType.builder((holder) -> new ChunkFluidCapability((LevelChunk) holder))
                            .serialize(new IAttachmentSerializer<CompoundTag, ChunkFluidCapability>() {
                                @Override
                                public ChunkFluidCapability read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                                    ChunkFluidCapability cap = new ChunkFluidCapability((LevelChunk) holder);
                                    cap.load(tag, provider);
                                    return cap;
                                }

                                @Override
                                public @Nullable CompoundTag write(ChunkFluidCapability attachment, HolderLookup.Provider provider) {
                                    return attachment.save(provider);
                                }
                            })
                            .build());

    public static LazyOptional<IChunkFluidCapability> getChunkFluidCapability(LevelChunk chunk) {
        return LazyOptional.of(() -> chunk.getData(CHUNK_FLUID.get()));
    }

    public static interface IChunkFluidCapability {

        public Fluid getChunkFluid();

        public FluidStack drain(int maxDrainAmount, boolean simulate);

        public int getFluidAmount();

        public Component getDisplayName();

        public void setFluid(FluidStack stack);
    }

    public static class ChunkFluidCapability implements IChunkFluidCapability {

        private boolean initialized = false;

        private FluidStack storedFluid = FluidStack.EMPTY;

        private final LevelChunk chunk;

        public ChunkFluidCapability(LevelChunk chunk) {
            this.chunk = chunk;
        }

        public CompoundTag save(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            tag.put("assemblylinemachines:storedfluid", storedFluid.saveOptional(provider));
            tag.putBoolean("assemblylinemachines:initialized", initialized);
            return tag;
        }

        public void load(CompoundTag tag, HolderLookup.Provider provider) {
            storedFluid = FluidStack.parseOptional(provider, tag.getCompound("assemblylinemachines:storedfluid"));
            initialized = tag.getBoolean("assemblylinemachines:initialized");
        }

        @Override
        public Fluid getChunkFluid() {
            if (!initialized)
                setFluid(FluidInGroundRecipe.assemble(chunk.getPos(), chunk.getLevel()));
            return storedFluid.getFluid();
        }

        @Override
        public void setFluid(FluidStack stack) {
            if (!initialized)
                initialized = true;
            storedFluid = stack;
            chunk.setUnsaved(true);
        }

        @Override
        public FluidStack drain(int maxDrainAmount, boolean simulate) {
            if (getChunkFluid().equals(Fluids.EMPTY))
                return FluidStack.EMPTY;
            if (maxDrainAmount > storedFluid.getAmount()) {
                maxDrainAmount = storedFluid.getAmount();
            }
            FluidStack fs = new FluidStack(storedFluid.getFluid(), maxDrainAmount);
            if (!simulate) {
                storedFluid.shrink(maxDrainAmount);
                if (storedFluid.isEmpty() || storedFluid.getAmount() == 0)
                    storedFluid = FluidStack.EMPTY;
                chunk.setUnsaved(true);
            }
            return fs;
        }

        @Override
        public int getFluidAmount() {
            if (this.getChunkFluid().equals(Fluids.EMPTY))
                return 0;
            return storedFluid.getAmount();
        }

        @Override
        public Component getDisplayName() {
            if (this.getChunkFluid().equals(Fluids.EMPTY))
                return FluidStack.EMPTY.getDisplayName();
            return storedFluid.getDisplayName();
        }
    }
}
