package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;

import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.config.ConfigCondition;
import me.haydenb.assemblylinemachines.registry.utils.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;

public class AlloyingCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder{


	public static final RecipeType<AlloyingCrafting> ALLOYING_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:alloying";
		}
	};

	public static final AlloyingSerializer SERIALIZER = new AlloyingSerializer();


	private final CountIngredient parta;
	private final CountIngredient partb;
	private final PredicateLazy<ItemStack> output;
	private final int time;
	private final ResourceLocation id;

	public AlloyingCrafting(ResourceLocation id, CountIngredient parta, CountIngredient partb, PredicateLazy<ItemStack> output, int time) {
		this.parta = parta;
		this.partb = partb;
		this.output = output;
		this.time = time;

		this.id = id;
	}
	@Override
	public boolean matches(ContainerRecipeInput inv, Level worldIn) {
		return ((parta.test(inv.getItem(1)) && partb.test(inv.getItem(2))) || (partb.test(inv.getItem(1)) && parta.test(inv.getItem(2))));
	}

	@Override
	public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {

		if(inv instanceof IMachineDataBridge) {
			int shra = 0;
			int shrb = 0;
			if(parta.test(inv.getItem(1)) && partb.test(inv.getItem(2))) {
				shra = parta.getCount();
				shrb = partb.getCount();
			}else if(partb.test(inv.getItem(1)) && parta.test(inv.getItem(2))) {
				shrb = parta.getCount();
				shra = partb.getCount();
			}else {
				return ItemStack.EMPTY;
			}

			inv.getItem(1).shrink(shra);
			inv.getItem(2).shrink(shrb);
			((IMachineDataBridge) inv).setCycles(time / 10f);
		}
		return this.output.get().copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return output.get();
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
		return ALLOYING_RECIPE;
	}

	public int getTime() {
		return time;
	}

	@Override
	public List<?> getJEIComponents() {
		return List.of(parta, partb, output.get());
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	public static class AlloyingSerializer implements RecipeSerializer<AlloyingCrafting>{

		private static final MapCodec<AlloyingCrafting> CODEC = new MapCodec<>() {
			@Override
			public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return Stream.of("part_a", "part_b", "output", "time").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<AlloyingCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					JsonObject json = new JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					CountIngredient ingredienta = CountIngredient.fromJson(GsonHelper.getAsJsonObject(json, "part_a"));
					CountIngredient ingredientb = CountIngredient.fromJson(GsonHelper.getAsJsonObject(json, "part_b"));
					PredicateLazy<ItemStack> output = Utils.getItemStackWithTag(GsonHelper.getAsJsonObject(json, "output"));
					int time = GsonHelper.getAsInt(json, "time");
					return com.mojang.serialization.DataResult.success(new AlloyingCrafting(null, ingredienta, ingredientb, output, time));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(AlloyingCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("time", ops.createInt(recipe.time));
				return prefix;
			}
		};

		private static final StreamCodec<RegistryFriendlyByteBuf, AlloyingCrafting> STREAM_CODEC = new StreamCodec<>() {
			@Override
			public AlloyingCrafting decode(RegistryFriendlyByteBuf buffer) {
				CountIngredient inputa = CountIngredient.fromNetwork(buffer);
				CountIngredient inputb = CountIngredient.fromNetwork(buffer);
				ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
				int time = buffer.readInt();
				return new AlloyingCrafting(null, inputa, inputb, PredicateLazy.of(() -> output), time);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buffer, AlloyingCrafting recipe) {
				recipe.parta.toNetwork(buffer);
				recipe.partb.toNetwork(buffer);
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output.get());
				buffer.writeInt(recipe.time);
			}
		};

		@Override
		public MapCodec<AlloyingCrafting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, AlloyingCrafting> streamCodec() {
			return STREAM_CODEC;
		}
	}

	public static class AlloyResult implements ILegacyResult {
		private final ResourceLocation rl;
		private final CountIngredient inputa;
		private final CountIngredient inputb;
		private final Pair<TagKey<Item>, Integer> output;
		private ConfigCondition condition = null;

		public AlloyResult(ResourceLocation rl, CountIngredient inputa, CountIngredient inputb, TagKey<Item> output, int outputcount) {
			this.rl = rl;
			this.inputa = inputa;
			this.inputb = inputb;
			this.output = Pair.of(output, outputcount);
		}

		@Override
		public void serializeRecipeData(JsonObject json) {
			json.add("part_a", inputa.toJson());
			json.add("part_b", inputb.toJson());
			json.addProperty("time", 100);

			JsonObject outputJson = new JsonObject();
			outputJson.addProperty("tag", output.getFirst().location().toString());
			if(output.getSecond() > 1) outputJson.addProperty("count", output.getSecond());
			json.add("output", outputJson);

			JsonArray conditions = new JsonArray();
			if(condition != null) conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, condition).getOrThrow());
			if(json.getAsJsonObject("part_a").has("tag")) conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(json.getAsJsonObject("part_a").get("tag").getAsString()))).getOrThrow());
			if(json.getAsJsonObject("part_b").has("tag")) conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(json.getAsJsonObject("part_b").get("tag").getAsString()))).getOrThrow());
			conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(output.getFirst().location()))).getOrThrow());
			json.add("conditions", conditions);
		}

		public AlloyResult addIMCIfTrue(boolean check) {
			if(check) {
				this.condition = new ConfigCondition("alloyIMC", true);
			}
			return this;
		}
		@Override
		public ResourceLocation getId() {
			return rl;
		}

		@Override
		public RecipeSerializer<?> getType() {
			return SERIALIZER;
		}
	}
}
