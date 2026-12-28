package me.haydenb.assemblylinemachines.crafting;

import java.util.*;
import java.util.stream.Stream;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.haydenb.assemblylinemachines.block.energy.BlockFluidGenerator.FluidGeneratorTypes;
import me.haydenb.assemblylinemachines.block.energy.BlockFluidGenerator.TEFluidGenerator;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class GeneratorFluidCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder {

    public static final RecipeType<GeneratorFluidCrafting> GENFLUID_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:generator_fluid";
        }
    };

    public static final GeneratorFluidSerializer SERIALIZER = new GeneratorFluidSerializer();

    public final GeneratorFluidTypes fluidType;

    public final Fluid fluid;

    public final int powerPerUnit;

    public final float coolantStrength;

    private final ResourceLocation id;

    public GeneratorFluidCrafting(ResourceLocation id, GeneratorFluidTypes fluidType, Fluid fluid, int powerPerUnit, float coolantStrength) {
        this.fluidType = fluidType;
        this.id = id;
        this.fluid = fluid;
        this.powerPerUnit = powerPerUnit;
        this.coolantStrength = coolantStrength;
    }

    @Override
    public boolean matches(ContainerRecipeInput inv, Level level) {
        if (inv != null && fluidType != GeneratorFluidTypes.COOLANT && inv instanceof TEFluidGenerator generator)
            return this.fluidType.equivalentGenerator.equals(generator.type.get());
        return false;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int p_43999_, int p_44000_) {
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
        return GENFLUID_RECIPE;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public List<?> getJEIComponents() {
        return List.of(fluidType.jeiIngredient.get(), new FluidStack(fluid, 1000));
    }

    public static class GeneratorFluidSerializer implements RecipeSerializer<GeneratorFluidCrafting> {

        private static final MapCodec<GeneratorFluidCrafting> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(r -> r.fluid),
            com.mojang.serialization.Codec.STRING.fieldOf("generator").xmap(GeneratorFluidTypes::valueOf, GeneratorFluidTypes::name).forGetter(r -> r.fluidType),
            com.mojang.serialization.Codec.INT.optionalFieldOf("fe", 0).forGetter(r -> r.powerPerUnit),
            com.mojang.serialization.Codec.FLOAT.optionalFieldOf("coolantstrength", 0f).forGetter(r -> r.coolantStrength)
        ).apply(instance, (f, type, fe, cs) -> new GeneratorFluidCrafting(null, type, f, fe, cs)));

        private static final StreamCodec<RegistryFriendlyByteBuf, GeneratorFluidCrafting> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public GeneratorFluidCrafting decode(RegistryFriendlyByteBuf buf) {
                Fluid f = BuiltInRegistries.FLUID.get(buf.readResourceLocation());
                GeneratorFluidTypes type = buf.readEnum(GeneratorFluidTypes.class);
                int powerPerUnit = buf.readInt();
                float coolantStrength = buf.readFloat();
                return new GeneratorFluidCrafting(null, type, f, powerPerUnit, coolantStrength);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, GeneratorFluidCrafting recipe) {
                buf.writeResourceLocation(BuiltInRegistries.FLUID.getKey(recipe.fluid));
                buf.writeEnum(recipe.fluidType);
                buf.writeInt(recipe.powerPerUnit);
                buf.writeFloat(recipe.coolantStrength);
            }
        };

        @Override
        public MapCodec<GeneratorFluidCrafting> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GeneratorFluidCrafting> streamCodec() {
            return STREAM_CODEC;
        }
    }

    public static enum GeneratorFluidTypes {

        GEOTHERMAL(FluidGeneratorTypes.GEOTHERMAL, Lazy.of(() -> Ingredient.of(Registry.getBlock("geothermal_generator")))), COMBUSTION(FluidGeneratorTypes.COMBUSTION, Lazy.of(() -> Ingredient.of(Registry.getBlock("combustion_generator")))), COOLANT(null, Lazy.of(() -> {
            ArrayList<ItemStack> ingredients = new ArrayList<>();
            for (GeneratorFluidTypes type : GeneratorFluidTypes.values()) {
                if (!type.toString().equalsIgnoreCase("COOLANT"))
                    ingredients.addAll(Arrays.asList(type.jeiIngredient.get().getItems()));
            }
            return Ingredient.of(ingredients.stream());
        }));

        public final FluidGeneratorTypes equivalentGenerator;

        private final Lazy<Ingredient> jeiIngredient;

        GeneratorFluidTypes(FluidGeneratorTypes equivalentGenerator, Lazy<Ingredient> jeiIngredient) {
            this.equivalentGenerator = equivalentGenerator;
            this.jeiIngredient = jeiIngredient;
        }
    }
}
