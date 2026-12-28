package me.haydenb.assemblylinemachines.block.misc;

import java.util.Optional;

import me.haydenb.assemblylinemachines.block.helpers.Material;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public class BlockModdedSapling extends SaplingBlock {

	public BlockModdedSapling(ResourceLocation featureLocation) {
		super(new TreeGrower(
			featureLocation.toString(),
			Optional.<ResourceKey<ConfiguredFeature<?,?>>>empty(),
			Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, featureLocation)),
			Optional.<ResourceKey<ConfiguredFeature<?,?>>>empty()
		), Material.PLANT.createBlockProperties().noCollission().randomTicks().instabreak().sound(SoundType.GRASS));
	}
}
