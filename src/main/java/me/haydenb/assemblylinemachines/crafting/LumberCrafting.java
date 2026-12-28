package me.haydenb.assemblylinemachines.crafting;

import java.util.List;

import com.google.gson.JsonObject;

import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.item.ItemUpgrade.Upgrades;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.Registry;
import me.haydenb.assemblylinemachines.registry.utils.Utils;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.common.util.Lazy;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.Lazy;
import net.minecraft.core.RegistryAccess;

public class LumberCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder{


	public static final RecipeType<LumberCrafting> LUMBER_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:lumber";
		}
	};

	public static final LumberSerializer SERIALIZER = new LumberSerializer();

	private final Lazy<Ingredient> input;
	private final ItemStack outputa;
	public final ItemStack outputb;
	public final float opbchance;
	public final int time;
	private final ResourceLocation id;

	public LumberCrafting(ResourceLocation id, Lazy<Ingredient> input, ItemStack outputa, ItemStack outputb, float opbchance, int time) {
		this.id = id;
		this.input = input;
		this.outputa = outputa;
		this.outputb = outputb;
		this.opbchance = opbchance;
		this.time = time;
	}

	@Override
	public boolean matches(ContainerRecipeInput inv, Level worldIn) {
		return input.get().test(inv.getItem(2));
	}

	@Override
	public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
		if(inv instanceof IMachineDataBridge data) {
			inv.getItem(2).shrink(1);
			if(!this.outputb.isEmpty()) {
				float chance = data.blockState().is(Registry.getBlock("mkii_lumber_mill")) ? Utils.RAND.nextFloat(0.5f) : Utils.RAND.nextFloat();
				if(chance <= (opbchance * (1f + (0.5f * ((IMachineDataBridge) inv).getUpgradeAmount(Upgrades.MACHINE_EXTRA)))))
					((IMachineDataBridge) inv).setSecondaryOutput(this.outputb.copy());
			}
			((IMachineDataBridge) inv).setCycles(time);
		}
		return this.outputa.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return outputa;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<?> getJEIComponents() {
		return List.of(input.get(), outputa, outputb);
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
		return LUMBER_RECIPE;
	}

	public static class LumberSerializer implements RecipeSerializer<LumberCrafting>{

		private static final com.mojang.serialization.MapCodec<LumberCrafting> CODEC = new com.mojang.serialization.MapCodec<>() {
			@Override
			public <T> java.util.stream.Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return java.util.stream.Stream.of("input", "output", "secondaryoutput", "opbchance", "time").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<LumberCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					JsonObject json = new JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					Lazy<Ingredient> ing = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "input")).getOrThrow());
					ItemStack output = ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "output")).getOrThrow();
					ItemStack outputb = ItemStack.EMPTY;
					float opbchance = 0f;
					if (GsonHelper.isValidNode(json, "secondaryoutput")) {
						outputb = ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "secondaryoutput")).getOrThrow();
						opbchance = GsonHelper.getAsFloat(json, "opbchance");
					}
					int time = GsonHelper.getAsInt(json, "time");
					return com.mojang.serialization.DataResult.success(new LumberCrafting(null, ing, output, outputb, opbchance, time));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(LumberCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("time", ops.createInt(recipe.time));
				return prefix;
			}
		};

		private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, LumberCrafting> STREAM_CODEC = new net.minecraft.network.codec.StreamCodec<>() {
			@Override
			public LumberCrafting decode(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
				Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
				ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
				ItemStack opb = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
				float opbc = buffer.readFloat();
				int time = buffer.readInt();
				return new LumberCrafting(null, Lazy.of(() -> input), output, opb, opbc, time);
			}

			@Override
			public void encode(net.minecraft.network.RegistryFriendlyByteBuf buffer, LumberCrafting recipe) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input.get());
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.outputa);
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.outputb);
				buffer.writeFloat(recipe.opbchance);
				buffer.writeInt(recipe.time);
			}
		};

		@Override
		public com.mojang.serialization.MapCodec<LumberCrafting> codec() {
			return CODEC;
		}

		@Override
		public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, LumberCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}
}
