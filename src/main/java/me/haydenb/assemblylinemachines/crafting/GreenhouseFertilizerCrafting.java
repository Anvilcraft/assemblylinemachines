package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;

import me.haydenb.assemblylinemachines.block.machines.BlockGreenhouse.TEGreenhouse;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.Lazy;

public class GreenhouseFertilizerCrafting implements Recipe<TEGreenhouse>, IRecipeCategoryBuilder{

	public static final RecipeType<GreenhouseFertilizerCrafting> FERTILIZER_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:greenhouse_fertilizer";
		}
	};

	public static final GreenhouseFertilizerSerializer SERIALIZER = new GreenhouseFertilizerSerializer();

	private final ResourceLocation recipeId;
	private final Lazy<Ingredient> fertilizer;
	public final int multiplication;
	public final int usesPerItem;

	public GreenhouseFertilizerCrafting(ResourceLocation recipeId, Lazy<Ingredient> fertilizer, int multiplication, int usesPerItem) {
		this.recipeId = recipeId;
		this.fertilizer = fertilizer;
		this.multiplication = multiplication;
		this.usesPerItem = usesPerItem;
	}


	@Override
	public boolean matches(TEGreenhouse pContainer, Level pLevel) {
		return fertilizer.get().test(pContainer.getItem(2));
	}

	@Override
	public ItemStack assemble(TEGreenhouse pContainer, HolderLookup.Provider access) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(int pWidth, int pHeight) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return ItemStack.EMPTY;
	}
	public ResourceLocation getId() {
		return recipeId;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return FERTILIZER_RECIPE;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<Ingredient> getJEIComponents() {
		return List.of(fertilizer.get());
	}

	public static class GreenhouseFertilizerSerializer implements RecipeSerializer<GreenhouseFertilizerCrafting>{

		private static final MapCodec<GreenhouseFertilizerCrafting> CODEC = new MapCodec<>() {
			@Override
			public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return Stream.of("fertilizer", "outputMultiplication", "usesPerItem").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<GreenhouseFertilizerCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					com.google.gson.JsonObject json = new com.google.gson.JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					Lazy<Ingredient> ing = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "fertilizer")).getOrThrow());
					int multiplication = GsonHelper.isValidNode(json, "outputMultiplication") ? GsonHelper.getAsInt(json, "outputMultiplication") : 1;
					int usesPerItem = GsonHelper.isValidNode(json, "usesPerItem") ? GsonHelper.getAsInt(json, "usesPerItem") : 1;
					return com.mojang.serialization.DataResult.success(new GreenhouseFertilizerCrafting(null, ing, multiplication, usesPerItem));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(GreenhouseFertilizerCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("outputMultiplication", ops.createInt(recipe.multiplication));
				prefix.add("usesPerItem", ops.createInt(recipe.usesPerItem));
				return prefix;
			}
		};

		private static final StreamCodec<RegistryFriendlyByteBuf, GreenhouseFertilizerCrafting> STREAM_CODEC = new StreamCodec<>() {
			@Override
			public GreenhouseFertilizerCrafting decode(RegistryFriendlyByteBuf buf) {
				Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
				int multiplication = buf.readInt();
				int usesPerItem = buf.readInt();
				return new GreenhouseFertilizerCrafting(null, Lazy.of(() -> input), multiplication, usesPerItem);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, GreenhouseFertilizerCrafting recipe) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.fertilizer.get());
				buf.writeInt(recipe.multiplication);
				buf.writeInt(recipe.usesPerItem);
			}
		};

		@Override
		public MapCodec<GreenhouseFertilizerCrafting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GreenhouseFertilizerCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}
}