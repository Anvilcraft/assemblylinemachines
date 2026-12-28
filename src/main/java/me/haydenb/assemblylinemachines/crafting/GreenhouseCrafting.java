package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;

import me.haydenb.assemblylinemachines.block.machines.BlockGreenhouse;
import me.haydenb.assemblylinemachines.block.machines.BlockGreenhouse.*;
import me.haydenb.assemblylinemachines.item.ItemUpgrade.Upgrades;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.utils.StateProperties;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.Lazy;

public class GreenhouseCrafting implements Recipe<TEGreenhouse>, IRecipeCategoryBuilder {

	public static final RecipeType<GreenhouseCrafting> GREENHOUSE_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:greenhouse";
		}
	};

	public static final GreenhouseSerializer SERIALIZER = new GreenhouseSerializer();

	private final ResourceLocation id;
	private final Lazy<Ingredient> input;
	private final ItemStack baseOutput;
	private final int waterPerUnit;
	private final float base;
	private final float additional;
	private final int max;
	private final OutputScaling scaling;
	private final int processingPerUnit;
	public final Sprout sprout;
	public final Soil soil;

	public GreenhouseCrafting(ResourceLocation id, Lazy<Ingredient> input, ItemStack baseOutput, int waterPerUnit, float base, float additional, int max, OutputScaling scaling, int processingPerUnit, Sprout sprout, Soil soil) {
		this.id = id;
		this.input = input;
		this.baseOutput = baseOutput;
		this.waterPerUnit = waterPerUnit;
		this.base = base;
		this.additional = additional;
		this.max = max;
		this.scaling = scaling;
		this.processingPerUnit = processingPerUnit;
		this.sprout = sprout;
		this.soil = soil;
	}

	@Override
	public boolean matches(TEGreenhouse container, Level level) {
		if(input.get().test(container.getItem(1)) && soil.soil.get().test(container.getItem(3))) {
			if((soil.requiredSpecialization != null && container.getUpgradeAmount(soil.requiredSpecialization) == 0) || (sprout.requiredSpecialization != null && container.getUpgradeAmount(sprout.requiredSpecialization) == 0)) return false;
			if(sprout.sunlightReq != null) {
				if(sprout.sunlightReq.test(soil)) {
					if(container.getEffectiveLight() < 13) return false;
				}else {
					if(container.getEffectiveDarkness() > 6) return false;
				}
			}
			return true;
		}
		return false;
	}

	@Override
	public ItemStack assemble(TEGreenhouse container, HolderLookup.Provider access) {
		if(container.currentFertilizerRemaining <= 0) return ItemStack.EMPTY;
		int stackAmount = (baseOutput.getCount() + getAdditionalChance(container.getUpgradeAmount(Upgrades.MACHINE_EXTRA), container.getLevel().getRandom())) * container.currentFertilizerMultiplier;
		int actualWater = Math.min(4000, stackAmount * waterPerUnit);

		if(container.tank.getAmount() < actualWater) return ItemStack.EMPTY;

		int lightPenalty = 1;
		if(sprout.sunlightReq != null) {
			if(sprout.sunlightReq.test(soil)) {
				lightPenalty = 16 - container.getEffectiveLight();
			}else {
				lightPenalty = Math.max(1, container.getEffectiveDarkness() - 3);
			}
		}

		container.tank.shrink(actualWater);
		container.cycles = stackAmount * processingPerUnit * lightPenalty;
		container.currentFertilizerRemaining--;
		if(container.currentFertilizerRemaining <= 0) {
			container.currentFertilizerMax = 0;
			container.currentFertilizerMultiplier = 0;
		}

		ItemStack output = baseOutput.copy();
		container.getLevel().setBlockAndUpdate(container.getBlockPos(), container.getBlockState().setValue(BlockGreenhouse.SOIL, soil).setValue(BlockGreenhouse.SPROUT, sprout).setValue(StateProperties.MACHINE_ACTIVE, true));
		output.setCount(stackAmount);
		return output;
	}

	@Override
	public boolean canCraftInDimensions(int pWidth, int pHeight) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return baseOutput;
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
		return GREENHOUSE_RECIPE;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<?> getJEIComponents() {
		Ingredient upgradeSoil = soil.requiredSpecialization != null ? Ingredient.of(soil.requiredSpecialization.getItem()) : Ingredient.EMPTY;
		Ingredient upgradeSprout = sprout.requiredSpecialization != null ? Ingredient.of(sprout.requiredSpecialization.getItem()) : Ingredient.EMPTY;
		if(!upgradeSprout.isEmpty() && upgradeSoil.isEmpty()) {
			upgradeSoil = upgradeSprout;
			upgradeSprout = Ingredient.EMPTY;
		}

		return List.of(input.get(), soil.soil.get(), upgradeSoil, upgradeSprout, baseOutput);
	}

	private int getAdditionalChance(int upgrades, RandomSource rand) {
		if(max == 0) return 0;
		if(scaling == OutputScaling.PURE_RANDOM) {
			float actual = base + (additional * upgrades);
			return rand.nextFloat() < actual ? Math.round(max * rand.nextFloat()) : 0;
		}else {
			int output = rand.nextFloat() < base ? 1 : 0;
			if(output != 0 && rand.nextFloat() < (additional * upgrades)) {
				output += Math.round((max - 1) * (upgrades / 3));
			}
			return output;
		}
	}

	public static class GreenhouseSerializer implements RecipeSerializer<GreenhouseCrafting>{

		private static final MapCodec<GreenhouseCrafting> CODEC = new MapCodec<>() {
			@Override
			public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return Stream.of("input", "output", "waterPerUnit", "baseAdditionalChance", "upgradeAdditionalChance",
						"maxAdditional", "additionalScaling", "time", "sprout", "soil").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<GreenhouseCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					JsonObject json = new JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					Lazy<Ingredient> ing = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "input")).getOrThrow());
					ItemStack output = ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "output")).getOrThrow();
					int baseWater = GsonHelper.isValidNode(json, "waterPerUnit") ? GsonHelper.getAsInt(json, "waterPerUnit") : 250;
					float base = GsonHelper.isValidNode(json, "baseAdditionalChance") ? GsonHelper.getAsFloat(json, "baseAdditionalChance") : 0f;
					float additional = GsonHelper.isValidNode(json, "upgradeAdditionalChance") ? GsonHelper.getAsFloat(json, "upgradeAdditionalChance") : 0f;
					int max = GsonHelper.isValidNode(json, "maxAdditional") ? GsonHelper.getAsInt(json, "maxAdditional") : 1;
					OutputScaling scaling = GsonHelper.isValidNode(json, "additionalScaling") ? OutputScaling.valueOf(GsonHelper.getAsString(json, "additionalScaling").toUpperCase()) : OutputScaling.UPGRADE;
					int time = GsonHelper.getAsInt(json, "time");
					Soil soil = GsonHelper.isValidNode(json, "soil") ? Soil.valueOf(GsonHelper.getAsString(json, "soil").toUpperCase()) : Soil.DIRT;
					Sprout sprout = GsonHelper.isValidNode(json, "sprout") ? Sprout.valueOf(GsonHelper.getAsString(json, "sprout").toUpperCase()) : Sprout.SPROUT;
					return com.mojang.serialization.DataResult.success(new GreenhouseCrafting(null, ing, output, baseWater, base, additional, max, scaling, time, sprout, soil));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(GreenhouseCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("time", ops.createInt(recipe.processingPerUnit));
				return prefix;
			}
		};

		private static final StreamCodec<RegistryFriendlyByteBuf, GreenhouseCrafting> STREAM_CODEC = new StreamCodec<>() {
			@Override
			public GreenhouseCrafting decode(RegistryFriendlyByteBuf buf) {
				Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
				ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
				int baseWater = buf.readInt();
				float base = buf.readFloat();
				float additional = buf.readFloat();
				int max = buf.readInt();
				OutputScaling scaling = buf.readEnum(OutputScaling.class);
				int time = buf.readInt();
				Sprout sprout = buf.readEnum(Sprout.class);
				Soil soil = buf.readEnum(Soil.class);
				return new GreenhouseCrafting(null, Lazy.of(() -> input), output, baseWater, base, additional, max, scaling, time, sprout, soil);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, GreenhouseCrafting recipe) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.input.get());
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe.baseOutput);
				buf.writeInt(recipe.waterPerUnit);
				buf.writeFloat(recipe.base);
				buf.writeFloat(recipe.additional);
				buf.writeInt(recipe.max);
				buf.writeEnum(recipe.scaling);
				buf.writeInt(recipe.processingPerUnit);
				buf.writeEnum(recipe.sprout);
				buf.writeEnum(recipe.soil);
			}
		};

		@Override
		public MapCodec<GreenhouseCrafting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GreenhouseCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}

	public static enum OutputScaling{
		UPGRADE, PURE_RANDOM;
	}
}
