package me.haydenb.assemblylinemachines.crafting;

import java.util.List;

import com.google.gson.JsonObject;

import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.item.ItemUpgrade.Upgrades;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.utils.Utils;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.Lazy;
import net.minecraft.core.RegistryAccess;

public class PurifierCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder{


	public static final RecipeType<PurifierCrafting> PURIFIER_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:purifier";
		}
	};

	public static final PurifierSerializer SERIALIZER = new PurifierSerializer();

	private final Lazy<Ingredient> parta;
	private final Lazy<Ingredient> partb;
	public final Lazy<Ingredient> tobepurified;
	private final ItemStack output;
	private final int time;
	private final ResourceLocation id;

	public PurifierCrafting(ResourceLocation id, Lazy<Ingredient> parta, Lazy<Ingredient> partb, Lazy<Ingredient> tobepurified, ItemStack output, int time) {
		this.parta = parta;
		this.partb = partb;
		this.tobepurified = tobepurified;
		this.output = output;
		this.time = time;

		this.id = id;
	}
	@Override
	public boolean matches(ContainerRecipeInput inv, Level worldIn) {
		if((parta.get().test(inv.getItem(1)) && partb.get().test(inv.getItem(2))) || (partb.get().test(inv.getItem(1)) && parta.get().test(inv.getItem(2)))) {
			if(tobepurified.get().test(inv.getItem(3))) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
		if(inv instanceof IMachineDataBridge) {
			IMachineDataBridge data = (IMachineDataBridge) inv;
			boolean requiresUpgrade = this.requiresUpgrade();
			if(requiresUpgrade && data.getUpgradeAmount(Upgrades.PURIFIER_EXPANDED) == 0) return ItemStack.EMPTY;
			int conservationCount = requiresUpgrade ? 0 : data.getUpgradeAmount(Upgrades.MACHINE_CONSERVATION);
			if(Utils.RAND.nextInt(10) * conservationCount < 10) inv.getItem(1).shrink(1);
			if(Utils.RAND.nextInt(10) * conservationCount < 10) inv.getItem(2).shrink(1);
			data.setCycles(requiresUpgrade ? time / 8f : time / 10f);

			inv.getItem(3).shrink(1);
		}
		return this.output.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return output;
	}


	public boolean requiresUpgrade() {
		if((parta.get().test(new ItemStack(Items.SAND)) && partb.get().test(new ItemStack(Items.GRAVEL))) || (parta.get().test(new ItemStack(Items.GRAVEL)) && partb.get().test(new ItemStack(Items.SAND)))) {
			return false;
		}

		return true;
	}
	public ResourceLocation getId() {
		return id;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return PURIFIER_RECIPE;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<?> getJEIComponents() {
		return List.of(parta.get(), partb.get(), tobepurified.get(), output);
	}

	public static class PurifierSerializer implements RecipeSerializer<PurifierCrafting>{

		private static final com.mojang.serialization.MapCodec<PurifierCrafting> CODEC = new com.mojang.serialization.MapCodec<>() {
			@Override
			public <T> java.util.stream.Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return java.util.stream.Stream.of("part_a", "part_b", "tobepurified", "output", "time").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<PurifierCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					JsonObject json = new JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					Lazy<Ingredient> ia = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "part_a")).getOrThrow());
					Lazy<Ingredient> ib = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "part_b")).getOrThrow());
					Lazy<Ingredient> ic = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "tobepurified")).getOrThrow());
					ItemStack output = ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "output")).getOrThrow();
					int time = GsonHelper.getAsInt(json, "time");
					return com.mojang.serialization.DataResult.success(new PurifierCrafting(null, ia, ib, ic, output, time));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(PurifierCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("time", ops.createInt(recipe.time));
				return prefix;
			}
		};

		private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PurifierCrafting> STREAM_CODEC = new net.minecraft.network.codec.StreamCodec<>() {
			@Override
			public PurifierCrafting decode(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
				Ingredient ia = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
				Ingredient ib = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
				Ingredient ic = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
				ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
				int time = buffer.readInt();
				return new PurifierCrafting(null, Lazy.of(() -> ia), Lazy.of(() -> ib), Lazy.of(() -> ic), output, time);
			}

			@Override
			public void encode(net.minecraft.network.RegistryFriendlyByteBuf buffer, PurifierCrafting recipe) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.parta.get());
				Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.partb.get());
				Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.tobepurified.get());
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output);
				buffer.writeInt(recipe.time);
			}
		};

		@Override
		public com.mojang.serialization.MapCodec<PurifierCrafting> codec() {
			return CODEC;
		}

		@Override
		public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PurifierCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}
}
