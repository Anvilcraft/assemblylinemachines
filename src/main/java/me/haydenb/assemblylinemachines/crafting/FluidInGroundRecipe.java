package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.stream.Stream;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class FluidInGroundRecipe implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder {

    public static final RecipeType<FluidInGroundRecipe> FIG_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:fluid_in_ground";
        }
    };

    public static final FluidInGroundSerializer SERIALIZER = new FluidInGroundSerializer();

    private final Fluid fluid;

    private final ResourceLocation id;

    public int odds;

    private int minAmount;

    private int maxAmount;

    public FluidInGroundCriteria criteria;

    public FluidInGroundRecipe(ResourceLocation id, Fluid fluid, int odds, int minAmount, int maxAmount, FluidInGroundCriteria figc) {
        this.fluid = fluid;
        this.id = id;
        this.odds = odds;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.criteria = figc;
    }

    @Override
    public boolean matches(ContainerRecipeInput inv, Level worldIn) {
        return true;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider access) {
        return ItemStack.EMPTY;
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
        return FIG_RECIPE;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public List<?> getJEIComponents() {
        return List.of(new FluidStack(fluid, 1000));
    }

    public static FluidStack assemble(ChunkPos pos, Level world) {
        List<FluidInGroundRecipe> recipes = world.getRecipeManager().getAllRecipesFor(FluidInGroundRecipe.FIG_RECIPE).stream().map(RecipeHolder::value).toList();
        float tc = world.getBiome(pos.getMiddleBlockPosition(63)).value().getBaseTemperature();
        ResourceLocation currentDim = world.dimension().location();
        for (FluidInGroundRecipe recipe : recipes) {
            boolean canProcess = false;
            boolean notPreferredBiome = false;
            switch(recipe.criteria) {
                case END:
                    if (currentDim.equals(BuiltinDimensionTypes.END.location()))
                        canProcess = true;
                    break;
                case NETHER:
                    if (currentDim.equals(BuiltinDimensionTypes.NETHER.location()))
                        canProcess = true;
                    break;
                case OVERWORLD_ANY, OVERWORLD_ONLYCOLD, OVERWORLD_ONLYHOT, OVERWORLD_PREFCOLD, OVERWORLD_PREFHOT:
                    Pair<Boolean, Boolean> pair = getAllowanceForOverworld(recipe.criteria, currentDim, tc);
                    if (pair.getFirst())
                        canProcess = true;
                    if (pair.getSecond())
                        notPreferredBiome = true;
            }
            if (canProcess) {
                if (world.getRandom().nextInt(100) <= recipe.odds) {
                    int amt = (recipe.minAmount + world.getRandom().nextInt(recipe.maxAmount - recipe.minAmount)) * 10000;
                    if (notPreferredBiome)
                        amt = Math.round(amt / 2f);
                    return new FluidStack(recipe.fluid, amt);
                }
            }
        }
        return FluidStack.EMPTY;
    }

    private static Pair<Boolean, Boolean> getAllowanceForOverworld(FluidInGroundCriteria criteria, ResourceLocation currentDim, float temperature) {
        if (!currentDim.equals(BuiltinDimensionTypes.OVERWORLD.location()))
            return Pair.of(false, false);
        switch(criteria) {
            case OVERWORLD_ONLYCOLD:
            case OVERWORLD_PREFCOLD:
                float maximumTempOffset = criteria == FluidInGroundCriteria.OVERWORLD_ONLYCOLD ? 0f : 1f;
                if (temperature > maximumTempOffset) {
                    return Pair.of(false, false);
                } else if (criteria == FluidInGroundCriteria.OVERWORLD_PREFCOLD && temperature > 0f) {
                    return Pair.of(true, true);
                }
                break;
            case OVERWORLD_ONLYHOT:
            case OVERWORLD_PREFHOT:
                float minimumTempOffset = criteria == FluidInGroundCriteria.OVERWORLD_ONLYHOT ? 1f : 0f;
                if (temperature < minimumTempOffset) {
                    return Pair.of(false, false);
                } else if (criteria == FluidInGroundCriteria.OVERWORLD_PREFHOT && temperature < 1f) {
                    return Pair.of(true, true);
                }
            default:
        }
        return Pair.of(true, false);
    }

    public static class FluidInGroundSerializer implements RecipeSerializer<FluidInGroundRecipe> {

        private static final MapCodec<FluidInGroundRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(r -> r.fluid),
            com.mojang.serialization.Codec.INT.xmap(c -> c - 1, o -> o + 1).fieldOf("chance").forGetter(r -> r.odds),
            com.mojang.serialization.Codec.INT.fieldOf("min").forGetter(r -> r.minAmount),
            com.mojang.serialization.Codec.INT.fieldOf("max").forGetter(r -> r.maxAmount),
            com.mojang.serialization.Codec.STRING.xmap(s -> FluidInGroundCriteria.valueOf(s.toUpperCase()), FluidInGroundCriteria::name).fieldOf("criteria_set").forGetter(r -> r.criteria)
        ).apply(instance, (f, odds, min, max, figc) -> new FluidInGroundRecipe(null, f, odds, min, max, figc)));

        private static final StreamCodec<RegistryFriendlyByteBuf, FluidInGroundRecipe> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public FluidInGroundRecipe decode(RegistryFriendlyByteBuf buf) {
                Fluid f = BuiltInRegistries.FLUID.get(buf.readResourceLocation());
                int odds = buf.readInt();
                int min = buf.readInt();
                int max = buf.readInt();
                FluidInGroundCriteria figc = buf.readEnum(FluidInGroundCriteria.class);
                return new FluidInGroundRecipe(null, f, odds, min, max, figc);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, FluidInGroundRecipe recipe) {
                buf.writeResourceLocation(BuiltInRegistries.FLUID.getKey(recipe.fluid));
                buf.writeInt(recipe.odds);
                buf.writeInt(recipe.minAmount);
                buf.writeInt(recipe.maxAmount);
                buf.writeEnum(recipe.criteria);
            }
        };

        @Override
        public MapCodec<FluidInGroundRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FluidInGroundRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }

    public static enum FluidInGroundCriteria {

        OVERWORLD_PREFCOLD(68, 111, true, Component.literal("Favors very cold biomes.").withStyle(ChatFormatting.BLUE)),
        OVERWORLD_PREFHOT(102, 77, true, Component.literal("Favors very hot biomes.").withStyle(ChatFormatting.RED)),
        OVERWORLD_ONLYCOLD(68, 111, true, Component.literal("Only in very cold biomes.").withStyle(ChatFormatting.BLUE)),
        OVERWORLD_ONLYHOT(102, 77, true, Component.literal("Only in very hot biomes.").withStyle(ChatFormatting.RED)),
        OVERWORLD_ANY(0, 111, false, Component.literal("Found in The Overworld.").withStyle(ChatFormatting.DARK_GREEN)),
        NETHER(34, 111, false, Component.literal("Found in The Nether.").withStyle(ChatFormatting.DARK_RED)),
        END(68, 77, false, Component.literal("Found in The End.").withStyle(ChatFormatting.DARK_PURPLE));

        private final int jeiBlitX, jeiBlitY;

        private final MutableComponent descriptor;

        private final boolean isOverworld;

        FluidInGroundCriteria(int jeiBlitX, int jeiBlitY, boolean isOverworld, MutableComponent descriptor) {
            this.jeiBlitX = jeiBlitX;
            this.jeiBlitY = jeiBlitY;
            this.descriptor = descriptor;
            this.isOverworld = isOverworld;
        }

        public int getJeiBlitX() {
            return jeiBlitX;
        }

        public int getJeiBlitY() {
            return jeiBlitY;
        }

        public List<Component> getTooltip(int chanceToGenerate) {
            if (isOverworld) {
                return List.of(OVERWORLD_ANY.descriptor, this.descriptor, Component.literal(chanceToGenerate + "% chance to generate.").withStyle(ChatFormatting.YELLOW));
            } else {
                return List.of(this.descriptor, Component.literal(chanceToGenerate + "% chance to generate.").withStyle(ChatFormatting.YELLOW));
            }
        }
    }
}
