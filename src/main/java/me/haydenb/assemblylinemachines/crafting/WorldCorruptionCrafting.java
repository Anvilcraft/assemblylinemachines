package me.haydenb.assemblylinemachines.crafting;

import java.util.*;
import java.util.stream.Stream;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import me.haydenb.assemblylinemachines.block.machines.BlockCorruptingBasin.TECorruptingBasin;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class WorldCorruptionCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder {

    public static final RecipeType<WorldCorruptionCrafting> WORLD_CORRUPTION_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:world_corruption";
        }
    };

    public static final WorldCorruptionSerializer SERIALIZER = new WorldCorruptionSerializer();

    private final Lazy<Ingredient> input;

    private final Fluid inputFluid;

    private final Block output;

    private final List<Pair<Float, Block>> additionalOutputs = new ArrayList<>();

    private final Fluid outputFluid;

    private final ResourceLocation id;

    public WorldCorruptionCrafting(ResourceLocation id, Lazy<Ingredient> input, Fluid inputFluid, ItemStack output, Fluid outputFluid, List<Pair<Float, ItemStack>> additionalOutputs) {
        this.id = id;
        this.input = input;
        this.output = output.isEmpty() ? Blocks.AIR : ((BlockItem) output.getItem()).getBlock();
        this.inputFluid = inputFluid;
        this.outputFluid = outputFluid;
        for (Pair<Float, ItemStack> pair : additionalOutputs) {
            this.additionalOutputs.add(Pair.of(pair.getFirst(), ((BlockItem) pair.getSecond().getItem()).getBlock()));
        }
        this.additionalOutputs.sort(new Comparator<>() {

            @Override
            public int compare(Pair<Float, Block> o1, Pair<Float, Block> o2) {
                return Math.round((o1.getFirst() * 100f) / (o2.getFirst() * 100f));
            }
        });
    }

    @Override
    public boolean matches(ContainerRecipeInput container, Level level) {
        if (container == null)
            return true;
        if (container instanceof TECorruptingBasin) {
            return input.get().test(container.getItem(2));
        }
        return false;
    }

    @Override
    public boolean canCraftInDimensions(int p_43999_, int p_44000_) {
        return false;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
        return output.asItem().getDefaultInstance().copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider access) {
        return output.asItem().getDefaultInstance();
    }
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return WORLD_CORRUPTION_RECIPE;
    }

    @Override
    public List<?> getJEIComponents() {
        List<ItemStack> stacks = new ArrayList<>();
        if (!output.equals(Blocks.AIR)) {
            stacks.add(output.asItem().getDefaultInstance());
            for (Pair<Float, Block> pair : this.additionalOutputs) {
                stacks.add(pair.getSecond().asItem().getDefaultInstance());
            }
        }
        return List.of(!input.get().isEmpty() ? input.get() : new FluidStack(inputFluid, 1000), !outputFluid.equals(Fluids.EMPTY) ? new FluidStack(outputFluid, 1000) : stacks);
    }

    public Optional<Either<Block, Fluid>> testBlock(RandomSource rand, Level level, BlockPos pos) {
        if (input.get().test(level.getBlockState(pos).getBlock().asItem().getDefaultInstance()))
            return Optional.of(Either.left(getRandom(rand)));
        if (!inputFluid.equals(Fluids.EMPTY) && inputFluid.equals(level.getFluidState(pos).getType()))
            return Optional.of(Either.right(outputFluid));
        return Optional.empty();
    }

    public Block getRandom(RandomSource rand) {
        for (Pair<Float, Block> pair : additionalOutputs) {
            if (rand.nextFloat() <= pair.getFirst()) {
                return pair.getSecond();
            }
        }
        return output;
    }

    public Optional<Float> getChanceOfSubdrop(Item stack) {
        for (Pair<Float, Block> pair : this.additionalOutputs) {
            if (pair.getSecond().asItem().equals(stack)) {
                return Optional.of(pair.getFirst());
            }
        }
        return Optional.empty();
    }

    public boolean hasOptionalResults() {
        return this.additionalOutputs.size() != 0;
    }

    public static class WorldCorruptionSerializer implements RecipeSerializer<WorldCorruptionCrafting> {

        private static final MapCodec<WorldCorruptionCrafting> CODEC = new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return Stream.of("input", "fluidInput", "output", "fluidOutput", "additionalOutputs").map(ops::createString);
            }

            @Override
            public <T> com.mojang.serialization.DataResult<WorldCorruptionCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> mapInput) {
                try {
                    JsonObject json = new JsonObject();
                    mapInput.entries().forEach(e -> {
                        String key = ops.getStringValue(e.getFirst()).result().orElse("");
                        if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
                    });
                    Fluid inputFluid = GsonHelper.isValidNode(json, "fluidInput") ? BuiltInRegistries.FLUID.get(ResourceLocation.parse(GsonHelper.getAsString(json, "fluidInput"))) : Fluids.EMPTY;
                    ItemStack output = GsonHelper.isValidNode(json, "output") ? ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "output")).getOrThrow() : ItemStack.EMPTY;
                    Fluid outputFluid = GsonHelper.isValidNode(json, "fluidOutput") ? BuiltInRegistries.FLUID.get(ResourceLocation.parse(GsonHelper.getAsString(json, "fluidOutput"))) : Fluids.EMPTY;
                    List<Pair<Float, ItemStack>> additionalOutputs;
                    if (GsonHelper.isValidNode(json, "additionalOutputs")) {
                        additionalOutputs = new ArrayList<>();
                        Iterator<JsonElement> iter = GsonHelper.getAsJsonArray(json, "additionalOutputs").iterator();
                        while (iter.hasNext()) {
                            JsonObject subJson = iter.next().getAsJsonObject();
                            additionalOutputs.add(Pair.of(GsonHelper.getAsFloat(subJson, "chance"), ItemStack.STRICT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(subJson, "output")).getOrThrow()));
                        }
                    } else {
                        additionalOutputs = List.of();
                    }
                    Lazy<Ingredient> input = Lazy.of(() -> {
                        if (GsonHelper.isValidNode(json, "input")) {
                            return Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "input")).getOrThrow();
                        } else {
                            return Ingredient.EMPTY;
                        }
                    });
                    return com.mojang.serialization.DataResult.success(new WorldCorruptionCrafting(null, input, inputFluid, output, outputFluid, additionalOutputs));
                } catch (Exception e) {
                    return com.mojang.serialization.DataResult.error(e::getMessage);
                }
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(WorldCorruptionCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
                return prefix;
            }
        };

        private static final StreamCodec<RegistryFriendlyByteBuf, WorldCorruptionCrafting> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public WorldCorruptionCrafting decode(RegistryFriendlyByteBuf buf) {
                Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
                Fluid fluidInput = BuiltInRegistries.FLUID.get(buf.readResourceLocation());
                ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                Fluid fluidOutput = BuiltInRegistries.FLUID.get(buf.readResourceLocation());
                List<Pair<Float, ItemStack>> additionalOutputs = new ArrayList<>();
                int size = buf.readInt();
                for (int i = 0; i < size; i++) {
                    float a = buf.readFloat();
                    ItemStack b = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                    additionalOutputs.add(Pair.of(a, b));
                }
                return new WorldCorruptionCrafting(null, Lazy.of(() -> input), fluidInput, output, fluidOutput, additionalOutputs);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, WorldCorruptionCrafting recipe) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.input.get());
                buf.writeResourceLocation(BuiltInRegistries.FLUID.getKey(recipe.inputFluid));
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe.output.asItem().getDefaultInstance());
                buf.writeResourceLocation(BuiltInRegistries.FLUID.getKey(recipe.outputFluid));
                buf.writeInt(recipe.additionalOutputs.size());
                for (Pair<Float, Block> pair : recipe.additionalOutputs) {
                    buf.writeFloat(pair.getFirst());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pair.getSecond().asItem().getDefaultInstance());
                }
            }
        };

        @Override
        public MapCodec<WorldCorruptionCrafting> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorldCorruptionCrafting> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
