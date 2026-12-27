package me.haydenb.assemblylinemachines.item;

import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;

import me.haydenb.assemblylinemachines.registry.utils.Utils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class ItemGalacticFlesh extends Item{

	public ItemGalacticFlesh() {
		super(new Item.Properties().food(new FoodProperties.Builder().effect(() -> getRandomMobEffect(), 1f).nutrition(6).fast().saturationModifier(0.5f).meat().alwaysEdible().build()));
	}

	private static MobEffectInstance getRandomMobEffect() {
		Set<Entry<ResourceKey<MobEffect>, MobEffect>> set = BuiltInRegistries.MOB_EFFECT.getEntries();
		Optional<Entry<ResourceKey<MobEffect>, MobEffect>> meO = BuiltInRegistries.MOB_EFFECT.getEntries().stream().skip((int) (set.size() * Utils.RAND.nextDouble())).findFirst();
		MobEffect me = meO.isPresent() && !meO.get().getValue().isInstantenous() ? meO.get().getValue() : MobEffects.HUNGER;
		return new MobEffectInstance(me, (Utils.RAND.nextInt(116) + 5) * 20, Utils.RAND.nextInt(5));
	}

}
