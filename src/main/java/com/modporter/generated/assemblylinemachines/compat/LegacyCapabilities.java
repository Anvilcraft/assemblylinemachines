package com.modporter.generated.assemblylinemachines.compat;

/** The capability keys the mod's legacy getCapability(Capability, Direction) methods compare against. */
public final class LegacyCapabilities {
    public static final Capability<net.neoforged.neoforge.items.IItemHandler> ITEM_HANDLER = new Capability<>();
    public static final Capability<net.neoforged.neoforge.fluids.capability.IFluidHandler> FLUID_HANDLER = new Capability<>();
    public static final Capability<net.neoforged.neoforge.energy.IEnergyStorage> ENERGY = new Capability<>();

    private LegacyCapabilities() {
    }
}
