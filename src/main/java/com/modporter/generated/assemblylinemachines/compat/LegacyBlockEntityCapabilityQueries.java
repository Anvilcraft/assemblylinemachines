package com.modporter.generated.assemblylinemachines.compat;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Preserves source-owned legacy capability queries while adapting ordinary block entities
 * to NeoForge's level lookup.
 */
public final class LegacyBlockEntityCapabilityQueries {
    private LegacyBlockEntityCapabilityQueries() {
    }

    public static <T> LazyOptional<T> get(
        BlockEntity blockEntity, Capability<T> capability, Direction side
    ) {
        if (blockEntity instanceof LegacyCapabilityProvider provider) {
            return provider.getCapability(capability, side);
        }
        // Forge's contract: a present LazyOptional never resolves to null, and an
        // absent capability is LazyOptional.empty().
        T nativeValue = nativeCapability(blockEntity, capability, side);
        return nativeValue == null ? LazyOptional.empty() : LazyOptional.of(() -> nativeValue);
    }

    public static <T> void invalidate(
        BlockEntity blockEntity, Capability<T> capability, Direction side
    ) {
        if (blockEntity instanceof LegacyCapabilityProvider provider) {
            provider.getCapability(capability, side).invalidate();
            return;
        }
        if (isNativeKey(capability)) {
            blockEntity.invalidateCapabilities();
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T nativeCapability(
        BlockEntity blockEntity, Capability<T> capability, Direction side
    ) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return null;
        }
        if (same(capability, LegacyCapabilities.ITEM_HANDLER)) {
            return (T) level.getCapability(
                Capabilities.ItemHandler.BLOCK,
                blockEntity.getBlockPos(),
                blockEntity.getBlockState(),
                blockEntity,
                side
            );
        }
        if (same(capability, LegacyCapabilities.FLUID_HANDLER)) {
            return (T) level.getCapability(
                Capabilities.FluidHandler.BLOCK,
                blockEntity.getBlockPos(),
                blockEntity.getBlockState(),
                blockEntity,
                side
            );
        }
        if (same(capability, LegacyCapabilities.ENERGY)) {
            return (T) level.getCapability(
                Capabilities.EnergyStorage.BLOCK,
                blockEntity.getBlockPos(),
                blockEntity.getBlockState(),
                blockEntity,
                side
            );
        }
        return null;
    }

    private static boolean isNativeKey(Capability<?> capability) {
        return same(capability, LegacyCapabilities.ITEM_HANDLER)
            || same(capability, LegacyCapabilities.FLUID_HANDLER)
            || same(capability, LegacyCapabilities.ENERGY);
    }

    private static boolean same(Capability<?> left, Capability<?> right) {
        return left == right;
    }
}
