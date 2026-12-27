package com.modporter.generated.assemblylinemachines.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Registers item, fluid and energy providers for every block entity type of the mod that forward into the legacy query. */
@EventBusSubscriber(modid = "assemblylinemachines")
public final class LegacyBlockEntityCapabilities {
    private LegacyBlockEntityCapabilities() {
    }

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (key != null && key.getNamespace().equals("assemblylinemachines")) {
                register(event, type);
            }
        }
    }

    private static <BE extends BlockEntity> void register(RegisterCapabilitiesEvent event, BlockEntityType<BE> type) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be instanceof LegacyCapabilityProvider provider ? provider.getCapability(LegacyCapabilities.ITEM_HANDLER, side).orElse(null) : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be instanceof LegacyCapabilityProvider provider ? provider.getCapability(LegacyCapabilities.FLUID_HANDLER, side).orElse(null) : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (be, side) -> be instanceof LegacyCapabilityProvider provider ? provider.getCapability(LegacyCapabilities.ENERGY, side).orElse(null) : null);
    }
}
