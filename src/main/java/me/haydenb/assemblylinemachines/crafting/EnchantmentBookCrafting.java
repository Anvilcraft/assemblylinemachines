package me.haydenb.assemblylinemachines.crafting;

import java.util.List;
import java.util.stream.Stream;
import com.google.common.cache.*;
import com.mojang.serialization.MapCodec;
import me.haydenb.assemblylinemachines.block.machines.BlockExperienceMill.TEExperienceMill;
import me.haydenb.assemblylinemachines.item.ItemUpgrade.Upgrades;
import me.haydenb.assemblylinemachines.plugins.jei.RecipeCategoryBuilder.IRecipeCategoryBuilder;
import me.haydenb.assemblylinemachines.registry.utils.CountIngredient;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class EnchantmentBookCrafting implements Recipe<ContainerRecipeInput>, IRecipeCategoryBuilder {

    public static final RecipeType<EnchantmentBookCrafting> ENCHANTMENT_BOOK_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:enchantment_book";
        }
    };

    public static final EnchantmentBookSerializer SERIALIZER = new EnchantmentBookSerializer();

    private static final Ingredient BOOK = Ingredient.of(Items.BOOK);

    private final CountIngredient input;

    private final Holder<Enchantment> enchantment;

    private final int cost;

    private final ResourceLocation id;

    private final LoadingCache<Integer, ItemStack> bookCache;

    public EnchantmentBookCrafting(ResourceLocation id, CountIngredient input, Holder<Enchantment> enchantment, int cost) {
        this.input = input;
        this.enchantment = enchantment;
        this.id = id;
        this.cost = cost;
        this.bookCache = CacheBuilder.newBuilder().build(CacheLoader.from((key) -> EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, key))));
    }

    @Override
    public boolean matches(ContainerRecipeInput inv, Level worldIn) {
        if (inv instanceof TEExperienceMill) {
            if (input.test(inv.getItem(1))) {
                if (BOOK.test(inv.getItem(2))) {
                    return true;
                }
            }
            if (input.test(inv.getItem(2))) {
                if (BOOK.test(inv.getItem(1))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput inv, HolderLookup.Provider access) {
        int level = 1;
        if (inv instanceof TEExperienceMill te) {
            level = switch(te.getUpgradeAmount(Upgrades.EXP_MILL_LEVEL)) {
                case 3 ->
                    enchantment.value().getMaxLevel();
                case 2 ->
                    (int) Math.ceil(enchantment.value().getMaxLevel() / 2d);
                case 1 ->
                    (int) Math.ceil(enchantment.value().getMaxLevel() / 3d);
                default ->
                    1;
            };
            float spUp = te.getUpgradeAmount(Upgrades.UNIVERSAL_SPEED);
            int cost = Math.round(this.cost * (1f + (0.1f * spUp))) * level;
            int cycles = spUp != 0f ? Math.round((this.cost * (0.75f / spUp)) / 10f) * level : Math.round(this.cost / 10f) * level;
            if (te.tank.getAmount() < cost)
                return ItemStack.EMPTY;
            int bookSlot = inv.getItem(1).getItem() == Items.BOOK ? 1 : 2;
            int catalystSlot = bookSlot == 2 ? 1 : 2;
            if (inv.getItem(catalystSlot).getCount() < this.input.getCount() * level)
                return ItemStack.EMPTY;
            te.tank.shrink(cost);
            inv.getItem(bookSlot).shrink(1);
            inv.getItem(catalystSlot).shrink(this.input.getCount() * level);
            te.cycles = cycles;
        }
        return bookCache.getUnchecked(level).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider access) {
        return bookCache.getUnchecked(1);
    }
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public List<?> getJEIComponents() {
        return List.of(input, BOOK, bookCache.getUnchecked(1));
    }

    @Override
    public RecipeType<?> getType() {
        return ENCHANTMENT_BOOK_RECIPE;
    }

    public static class EnchantmentBookSerializer implements RecipeSerializer<EnchantmentBookCrafting> {

        private static final MapCodec<EnchantmentBookCrafting> CODEC = new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return Stream.of("input", "cost", "enchantment").map(ops::createString);
            }

            @Override
            public <T> com.mojang.serialization.DataResult<EnchantmentBookCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> mapInput) {
                try {
                    com.google.gson.JsonObject json = new com.google.gson.JsonObject();
                    mapInput.entries().forEach(e -> {
                        String key = ops.getStringValue(e.getFirst()).result().orElse("");
                        if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
                    });
                    CountIngredient ingredient = CountIngredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
                    int cost = GsonHelper.getAsInt(json, "cost");
                    ResourceLocation enchRL = ResourceLocation.parse(GsonHelper.getAsString(json, "enchantment"));
                    net.minecraft.resources.ResourceKey<Enchantment> enchKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, enchRL);
                    @SuppressWarnings("unchecked")
                    java.util.Optional<net.minecraft.core.HolderGetter<Enchantment>> getter = (ops instanceof net.minecraft.resources.RegistryOps<?> regOps) ? ((net.minecraft.resources.RegistryOps<T>) ops).getter(net.minecraft.core.registries.Registries.ENCHANTMENT) : java.util.Optional.empty();
                    Holder<Enchantment> enchantment = getter.flatMap(g -> g.get(enchKey))
                        .orElseThrow(() -> new IllegalArgumentException("This enchantment does not exist: " + enchRL));
                    return com.mojang.serialization.DataResult.success(new EnchantmentBookCrafting(null, ingredient, enchantment, cost));
                } catch (Exception e) {
                    return com.mojang.serialization.DataResult.error(e::getMessage);
                }
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(EnchantmentBookCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
                prefix.add("cost", ops.createInt(recipe.cost));
                return prefix;
            }
        };

        private static final StreamCodec<RegistryFriendlyByteBuf, EnchantmentBookCrafting> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public EnchantmentBookCrafting decode(RegistryFriendlyByteBuf buf) {
                CountIngredient input = CountIngredient.fromNetwork(buf);
                Holder<Enchantment> enchantment = ByteBufCodecs.holderRegistry(Registries.ENCHANTMENT).decode(buf);
                int cost = buf.readInt();
                return new EnchantmentBookCrafting(null, input, enchantment, cost);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, EnchantmentBookCrafting recipe) {
                recipe.input.toNetwork(buf);
                ByteBufCodecs.holderRegistry(Registries.ENCHANTMENT).encode(buf, recipe.enchantment);
                buf.writeInt(recipe.cost);
            }
        };

        @Override
        public MapCodec<EnchantmentBookCrafting> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnchantmentBookCrafting> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
