package me.haydenb.assemblylinemachines.item;

import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeType;

public class ItemCorruptedShard extends Item implements IGearboxFuel{

	public ItemCorruptedShard() {
		super(new Item.Properties());
	}


	@Override
	public Component getName(ItemStack stack) {
		if(stack.has(DataComponents.CUSTOM_DATA) && stack.get(DataComponents.CUSTOM_DATA).copyTag().contains("assemblylinemachines:internalitem")) {
			ItemStack intStack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("assemblylinemachines:internalitem"));
			return intStack.getDisplayName().copy().withStyle(ChatFormatting.OBFUSCATED);
		}else {
			return super.getName(stack);
		}
	}

	@Override
	public int getBurnTime(ItemStack itemStack, RecipeType<?> type) {
		return 9600;
	}


	@Override
	public int getGearboxBurnTime(ItemStack stack) {
		return this.getBurnTime(stack, null);
	}

	public static ItemStack corruptItem(ItemStack orig) {
		if(orig.getItem() != Registry.getItem("corrupted_shard")) {
			CompoundTag main = new CompoundTag();
			CompoundTag sub = new CompoundTag();

			sub.putString("id", BuiltInRegistries.ITEM.getKey(orig.getItem()).toString());
			sub.putInt("count", 1);
			main.put("assemblylinemachines:internalitem", sub);

			orig = new ItemStack(Registry.getItem("corrupted_shard"), orig.getCount());

			orig.set(DataComponents.CUSTOM_DATA, CustomData.of(main));
		}

		return orig;

	}
}
