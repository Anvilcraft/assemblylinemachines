package me.haydenb.assemblylinemachines.item;

import me.haydenb.assemblylinemachines.registry.utils.Utils;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;

public class ItemGalacticFlesh extends Item{

	public ItemGalacticFlesh() {
		super(new Item.Properties().food(new FoodProperties.Builder().effect(() -> getRandomMobEffect(), 1f).nutrition(6).fast().saturationModifier(0.5f).alwaysEdible().build()));
	}

	private static MobEffectInstance getRandomMobEffect() {
		int size = BuiltInRegistries.MOB_EFFECT.size();
		int idx = (int) (size * Utils.RAND.nextDouble());
		java.util.Optional<? extends Holder<MobEffect>> opt = BuiltInRegistries.MOB_EFFECT.holders()
			.skip(idx)
			.filter(h -> !h.value().isInstantenous())
			.findFirst();
		Holder<MobEffect> me = opt.isPresent() ? opt.get() : MobEffects.HUNGER;
		return new MobEffectInstance(me, (Utils.RAND.nextInt(116) + 5) * 20, Utils.RAND.nextInt(5));
	}

}
