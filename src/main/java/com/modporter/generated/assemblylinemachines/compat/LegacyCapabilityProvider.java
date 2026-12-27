package com.modporter.generated.assemblylinemachines.compat;

import net.minecraft.core.Direction;

/** A block entity that still answers the legacy capability query; the generated providers forward into it. */
public interface LegacyCapabilityProvider {
    <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side);
}
