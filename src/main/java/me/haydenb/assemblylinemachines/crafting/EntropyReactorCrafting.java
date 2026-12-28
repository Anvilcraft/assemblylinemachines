package me.haydenb.assemblylinemachines.crafting;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public class EntropyReactorCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder{


	public static final RecipeType<EntropyReactorCrafting> ERO_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:entropy_reactor";
		}
	};

	public static final EntropyReactorSerializer SERIALIZER = new EntropyReactorSerializer();

	private final ItemStack output;
	public final float odds;
	public final float varietyReqd;
	public final int max;
	private final ResourceLocation id;

	public EntropyReactorCrafting(ResourceLocation id, ItemStack output, float odds, int max, float varietyReqd) {
		this.id = id;
		this.output = output;
		this.odds = odds;
		this.max = max;
		this.varietyReqd = varietyReqd;
	}
	@Override
	public boolean matches(ContainerRecipeInput inv, Level worldIn) {
		return true;
	}

	@Override
	public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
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

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<?> getJEIComponents() {
		return List.of(Ingredient.of(Registry.getItem("corrupted_shard")), output);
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
		return ERO_RECIPE;
	}

	public static class EntropyReactorSerializer implements RecipeSerializer<EntropyReactorCrafting>{

		private static final MapCodec<EntropyReactorCrafting> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ItemStack.STRICT_CODEC.fieldOf("output").forGetter(r -> r.output),
			com.mojang.serialization.Codec.FLOAT.fieldOf("odds").forGetter(r -> r.odds),
			com.mojang.serialization.Codec.INT.fieldOf("max").forGetter(r -> r.max),
			com.mojang.serialization.Codec.FLOAT.fieldOf("varietyReqd").forGetter(r -> r.varietyReqd)
		).apply(instance, (output, odds, max, varietyReqd) -> new EntropyReactorCrafting(null, output, odds, max, varietyReqd)));

		private static final StreamCodec<RegistryFriendlyByteBuf, EntropyReactorCrafting> STREAM_CODEC = new StreamCodec<>() {
			@Override
			public EntropyReactorCrafting decode(RegistryFriendlyByteBuf buf) {
				ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
				float odds = buf.readFloat();
				float varietyReqd = buf.readFloat();
				int max = buf.readInt();
				return new EntropyReactorCrafting(null, output, odds, max, varietyReqd);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, EntropyReactorCrafting recipe) {
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe.output);
				buf.writeFloat(recipe.odds);
				buf.writeFloat(recipe.varietyReqd);
				buf.writeInt(recipe.max);
			}
		};

		@Override
		public MapCodec<EntropyReactorCrafting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, EntropyReactorCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}
}
