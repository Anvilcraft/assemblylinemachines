package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.Registry;
import me.haydenb.assemblylinemachines.registry.config.ConfigCondition;
import me.haydenb.assemblylinemachines.registry.utils.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.minecraft.core.registries.BuiltInRegistries;

public class PneumaticCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder {

    public static final RecipeType<PneumaticCrafting> PNEUMATIC_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:pneumatic";
        }
    };

    public static final PneumaticSerializer SERIALIZER = new PneumaticSerializer();

    private final CountIngredient input;

    private final PredicateLazy<ItemStack> output;

    public final int time;

    private final ResourceLocation id;

    public final Item mold;

    public PneumaticCrafting(ResourceLocation id, CountIngredient input, PredicateLazy<ItemStack> outputa, int time, Item mold) {
        this.id = id;
        this.input = input;
        this.output = outputa;
        this.time = time;
        this.mold = mold;
    }

    @Override
    public boolean matches(ContainerRecipeInput inv, Level worldIn) {
        if (input.test(inv.getItem(1))) {
            return !mold.equals(Items.AIR) ? mold.equals(inv.getItem(2).getItem()) : inv.getItem(2).isEmpty();
        }
        return false;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
        if (inv instanceof IMachineDataBridge) {
            inv.getItem(1).shrink(input.getCount());
            ((IMachineDataBridge) inv).setCycles(time);
        }
        return output.get().copy();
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
        return List.of(!mold.equals(Items.AIR) ? mold.getDefaultInstance() : ItemStack.EMPTY, input, output.get());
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
        return PNEUMATIC_RECIPE;
    }

    public static class PneumaticSerializer implements RecipeSerializer<PneumaticCrafting> {

        private static final MapCodec<PneumaticCrafting> CODEC = new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return Stream.of("input", "output", "time", "mold", "moldItem").map(ops::createString);
            }

            @Override
            public <T> com.mojang.serialization.DataResult<PneumaticCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
                try {
                    JsonObject json = new JsonObject();
                    input.entries().forEach(e -> {
                        String key = ops.getStringValue(e.getFirst()).result().orElse("");
                        if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
                    });
                    CountIngredient ing = CountIngredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
                    PredicateLazy<ItemStack> output = Utils.getItemStackWithTag(GsonHelper.getAsJsonObject(json, "output"));
                    int time = GsonHelper.getAsInt(json, "time");
                    Mold mold = GsonHelper.isValidNode(json, "mold") ? Mold.valueOf(GsonHelper.getAsString(json, "mold").toUpperCase()) : Mold.NONE;
                    Item moldItem = GsonHelper.isValidNode(json, "moldItem") ? BuiltInRegistries.ITEM.get(ResourceLocation.parse(GsonHelper.getAsString(json, "moldItem"))) : mold.item.orElse(Items.AIR);
                    return com.mojang.serialization.DataResult.success(new PneumaticCrafting(null, ing, output, time, moldItem));
                } catch (Exception e) {
                    return com.mojang.serialization.DataResult.error(e::getMessage);
                }
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(PneumaticCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
                prefix.add("time", ops.createInt(recipe.time));
                return prefix;
            }
        };

        private static final StreamCodec<RegistryFriendlyByteBuf, PneumaticCrafting> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public PneumaticCrafting decode(RegistryFriendlyByteBuf buffer) {
                CountIngredient input = CountIngredient.fromNetwork(buffer);
                ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
                int time = buffer.readInt();
                Item mold = BuiltInRegistries.ITEM.get(buffer.readResourceLocation());
                return new PneumaticCrafting(null, input, PredicateLazy.of(() -> output), time, mold);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buffer, PneumaticCrafting recipe) {
                recipe.input.toNetwork(buffer);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output.get());
                buffer.writeInt(recipe.time);
                buffer.writeResourceLocation(BuiltInRegistries.ITEM.getKey(recipe.mold));
            }
        };

        @Override
        public MapCodec<PneumaticCrafting> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PneumaticCrafting> streamCodec() {
            return STREAM_CODEC;
        }
    }

    public static enum Mold {

        PLATE(Registry.getItem("plate_mold")), ROD(Registry.getItem("rod_mold")), GEAR(Registry.getItem("gear_mold")), NONE(null);

        final Optional<Item> item;

        Mold(Item item) {
            this.item = Optional.ofNullable(item);
        }
    }

    public static class PneumaticResult implements ILegacyResult {

        private final ResourceLocation rl;

        private final CountIngredient input;

        private final Pair<TagKey<Item>, Integer> output;

        private final int time;

        private final Mold mold;

        private ConfigCondition condition = null;

        public PneumaticResult(ResourceLocation rl, CountIngredient input, TagKey<Item> output, int outputCount, Mold mold, int time) {
            this.rl = rl;
            this.input = input;
            this.output = Pair.of(output, outputCount);
            this.time = time;
            this.mold = mold;
        }

        @Override
        public void serializeRecipeData(JsonObject json) {
            json.add("input", input.toJson());
            JsonObject outputJson = new JsonObject();
            outputJson.addProperty("tag", output.getFirst().location().toString());
            if (output.getSecond() > 1)
                outputJson.addProperty("count", output.getSecond());
            json.add("output", outputJson);
            json.addProperty("time", time);
            if (mold != Mold.NONE)
                json.addProperty("mold", mold.toString().toLowerCase());
            JsonArray conditions = new JsonArray();
            if (condition != null)
                conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, condition).getOrThrow());
            if (json.getAsJsonObject("input").has("tag"))
                conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(json.getAsJsonObject("input").get("tag").getAsString()))).getOrThrow());
            conditions.add(ICondition.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, new NotCondition(new TagEmptyCondition(output.getFirst().location()))).getOrThrow());
            json.add("conditions", conditions);
        }

        public PneumaticResult addIMCIfTrue(boolean check, String varName) {
            if (check) {
                this.condition = new ConfigCondition(varName, true);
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
