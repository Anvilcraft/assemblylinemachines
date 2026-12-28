package me.haydenb.assemblylinemachines.crafting;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;

import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.block.machines.BlockHandGrinder.Blade;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.Registry;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig;
import me.haydenb.assemblylinemachines.registry.config.ConfigCondition;
import me.haydenb.assemblylinemachines.registry.utils.PredicateLazy;
import me.haydenb.assemblylinemachines.registry.utils.Utils;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.common.util.Lazy;
import net.minecraft.core.RegistryAccess;

public class GrinderCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder{


	public static final RecipeType<GrinderCrafting> GRINDER_RECIPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "assemblylinemachines:grinder";
		}
	};

	public static final GrinderSerializer SERIALIZER = new GrinderSerializer();

	private final Lazy<Ingredient> input;
	private final PredicateLazy<ItemStack> output;

	public final int grinds;
	public final Blade tier;
	private final ResourceLocation id;
	private final boolean machineReqd;
	public final float chanceToDouble;

	public GrinderCrafting(ResourceLocation id, Lazy<Ingredient> input, PredicateLazy<ItemStack> output, int grinds, Blade tier, boolean machineReqd, float chanceToDouble) {
		this.input = input;
		this.output = output;
		this.grinds = grinds;
		this.tier = tier;
		this.id = id;
		this.machineReqd = machineReqd;
		this.chanceToDouble = chanceToDouble;
	}

	@Override
	public boolean matches(ContainerRecipeInput inv, Level worldIn) {

		if(inv instanceof Inventory) {
			if(machineReqd) {
				return false;
			}
			Inventory pinv = (Inventory) inv;
			if(input.get().test(pinv.getItem(pinv.selected))) {
				return true;
			}
		}else if(inv instanceof IMachineDataBridge data){
			if(data.blockState().is(Registry.getBlock("kinetic_grinder"))) {
				Blade blade = Blade.getBladeFromItem(inv.getItem(0).getItem());
				if(blade == null || blade.tier < tier.tier) return false;
			}
			if(input.get().test(inv.getItem(1))) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {

		ItemStack stack = output.get().copy();

		if(inv instanceof IMachineDataBridge data) {
			inv.getItem(1).shrink(1);
			if(data.blockState().is(Registry.getBlock("kinetic_grinder"))){
				int i = Utils.RAND.nextInt(0, grinds + 1);
				Blade b = Blade.getBladeFromItem(inv.getItem(0).getItem());
				if(b == null || b.tier < this.tier.tier) return ItemStack.EMPTY;
				inv.getItem(0).setDamageValue(inv.getItem(0).getDamageValue() + i);
				if(inv.getItem(0).getDamageValue() >= inv.getItem(0).getMaxDamage()) inv.getItem(0).shrink(1);
				data.setCycles(grinds * ALMConfig.getServerConfig().kineticMachineCycleModifier().get().floatValue());
			}else {
				data.setCycles(grinds * 2.3f);
			}
			float chance = data.blockState().is(Registry.getBlock("mkii_grinder")) ? Utils.RAND.nextFloat(0.5f) : Utils.RAND.nextFloat();
			if(chanceToDouble != 0f && chance <= chanceToDouble) stack.setCount(stack.getCount() * 2);
		}
		return stack;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider access) {
		return output.get();
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<?> getJEIComponents() {
		Ingredient ing = this.machineReqd ? Ingredient.of(Registry.getItem("kinetic_grinder"), Registry.getItem("electric_grinder"))
				: Ingredient.of(Registry.getItem("hand_grinder"), Registry.getItem("kinetic_grinder"), Registry.getItem("electric_grinder"));
		List<ItemStack> stacks = new ArrayList<>();
		stacks.add(output.get());
		if(chanceToDouble != 0f) stacks.add(new ItemStack(output.get().getItem(), output.get().getCount() * 2));

		return List.of(input.get(), ing, Blade.getAllBladesAtMinTier(this.tier.tier), stacks);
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
		return GRINDER_RECIPE;
	}

	public static class GrinderSerializer implements RecipeSerializer<GrinderCrafting>{

		private static final MapCodec<GrinderCrafting> CODEC = new MapCodec<>() {
			@Override
			public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
				return Stream.of("input", "output", "grinds", "bladetype", "machine_required", "chanceToDouble").map(ops::createString);
			}

			@Override
			public <T> com.mojang.serialization.DataResult<GrinderCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
				try {
					JsonObject json = new JsonObject();
					input.entries().forEach(e -> {
						String key = ops.getStringValue(e.getFirst()).result().orElse("");
						if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
					});
					Lazy<Ingredient> ing = Lazy.of(() -> net.minecraft.world.item.crafting.Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "input")).getOrThrow());
					PredicateLazy<ItemStack> supplier = Utils.getItemStackWithTag(GsonHelper.getAsJsonObject(json, "output"));
					int grinds = GsonHelper.getAsInt(json, "grinds");
					Blade tier = Enum.valueOf(Blade.class, GsonHelper.getAsString(json, "bladetype"));
					boolean machineReqd = GsonHelper.isValidNode(json, "machine_required") && GsonHelper.getAsBoolean(json, "machine_required");
					float chanceToDouble = GsonHelper.isValidNode(json, "chanceToDouble") ? GsonHelper.getAsFloat(json, "chanceToDouble") : 0f;
					return com.mojang.serialization.DataResult.success(new GrinderCrafting(null, ing, supplier, grinds, tier, machineReqd, chanceToDouble));
				} catch (Exception e) {
					return com.mojang.serialization.DataResult.error(e::getMessage);
				}
			}

			@Override
			public <T> com.mojang.serialization.RecordBuilder<T> encode(GrinderCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
				prefix.add("grinds", ops.createInt(recipe.grinds));
				prefix.add("bladetype", ops.createString(recipe.tier.name()));
				return prefix;
			}
		};

		private static final StreamCodec<RegistryFriendlyByteBuf, GrinderCrafting> STREAM_CODEC = new StreamCodec<>() {
			@Override
			public GrinderCrafting decode(RegistryFriendlyByteBuf buffer) {
				Ingredient ing = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
				ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
				int grinds = buffer.readInt();
				Blade tier = buffer.readEnum(Blade.class);
				boolean machineReqd = buffer.readBoolean();
				float chanceToDouble = buffer.readFloat();
				return new GrinderCrafting(null, Lazy.of(() -> ing), PredicateLazy.of(() -> stack), grinds, tier, machineReqd, chanceToDouble);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buffer, GrinderCrafting recipe) {
				Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input.get());
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output.get());
				buffer.writeInt(recipe.grinds);
				buffer.writeEnum(recipe.tier);
				buffer.writeBoolean(recipe.machineReqd);
				buffer.writeFloat(recipe.chanceToDouble);
			}
		};

		@Override
		public MapCodec<GrinderCrafting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GrinderCrafting> streamCodec() {
			return STREAM_CODEC;
		}

	}

	public static enum SharpenerResult{
		PASS, FAIL_NO_RECIPE, FAIL_INCORRECT_BLADE;
	}

	public static class GrinderResult implements ILegacyResult {
		private final ResourceLocation rl;
		private final Ingredient input;
		private final TagKey<Item> outputTag;
		private final int outputCount;
		private final int grinds;
		private final float chanceToDouble;
		private final boolean machineRequired;
		private final Blade bladeType;
		private ConfigCondition condition = null;

		public GrinderResult(ResourceLocation rl, Ingredient input, TagKey<Item> outputTag, int outputCount, int grinds, float chanceToDouble, boolean machineRequired, Blade bladeType) {
			this.rl = rl;
			this.input = input;
			this.outputTag = outputTag;
			this.outputCount = outputCount;
			this.grinds = grinds;
			this.chanceToDouble = chanceToDouble;
			this.machineRequired = machineRequired;
			this.bladeType = bladeType;
		}

		@Override
		public void serializeRecipeData(JsonObject json) {
			json.add("input", Ingredient.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, input).getOrThrow());
			if(chanceToDouble != 0f) json.addProperty("chanceToDouble", chanceToDouble);
			json.addProperty("bladetype", bladeType.toString());
			json.addProperty("grinds", grinds);
			if(machineRequired) json.addProperty("machine_required", true);

			JsonObject outputJson = new JsonObject();
			outputJson.addProperty("tag", outputTag.location().toString());
			if(outputCount != 1) outputJson.addProperty("count", outputCount);
			json.add("output", outputJson);

			JsonArray conditions = new JsonArray();
			if(condition != null) conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, condition).getOrThrow());
			if(json.getAsJsonObject("input").has("tag")) conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(json.getAsJsonObject("input").get("tag").getAsString()))).getOrThrow());
			conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(outputTag.location()))).getOrThrow());
			json.add("conditions", conditions);
		}

		public GrinderResult addIMCIfTrue(boolean check) {
			if(check) {
				this.condition = new ConfigCondition("grinderIMC", true);
			}
			return this;
		}
		public ResourceLocation getId() {
			return rl;
		}

		@Override
		public RecipeSerializer<?> getType() {
			return SERIALIZER;
		}

	}


}
