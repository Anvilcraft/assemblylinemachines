package me.haydenb.assemblylinemachines.crafting;

import java.util.*;
import java.util.Map.Entry;
import com.google.gson.JsonObject;
import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import me.haydenb.assemblylinemachines.registry.utils.Utils.ContainerRecipeInput;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.common.util.Lazy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.RegistryAccess;

public class UpgradeKitCrafting implements Recipe<ContainerRecipeInput> {

    public static final RecipeType<UpgradeKitCrafting> UPGRADING_RECIPE = new RecipeType<>() {

        @Override
        public String toString() {
            return "assemblylinemachines:upgrade_kit";
        }
    };

    public static final UpgradeKitSerializer SERIALIZER = new UpgradeKitSerializer();

    private final Lazy<Ingredient> inputBlock;

    private final UpgradeKit inputUpgradeKit;

    private final Block outputBlock;

    private final Map<Integer, Integer> slotCopying;

    private final ResourceLocation id;

    public UpgradeKitCrafting(ResourceLocation id, Lazy<Ingredient> inputBlock, UpgradeKit inputUpgradeKit, Block outputBlock, Map<Integer, Integer> slotCopying) {
        this.inputBlock = inputBlock;
        this.inputUpgradeKit = inputUpgradeKit;
        this.outputBlock = outputBlock;
        this.slotCopying = slotCopying;
        this.id = id;
    }

    @Override
    public boolean matches(ContainerRecipeInput p_44002_, Level p_44003_) {
        return true;
    }

    @Override
    public ItemStack assemble(ContainerRecipeInput p_44001_, HolderLookup.Provider access) {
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
        return this.id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return UPGRADING_RECIPE;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public static boolean tryUpgrade(BlockPos upgradeBlock, Level level, ItemStack upgradeKit) {
        if (level.isClientSide)
            throw new IllegalArgumentException("Upgrade attempted from the client side.");
        List<UpgradeKitCrafting> list = level.getRecipeManager().getAllRecipesFor(UPGRADING_RECIPE).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        for (UpgradeKitCrafting recipe : list) {
            if (recipe.inputBlock.get().test(level.getBlockState(upgradeBlock).getBlock().asItem().getDefaultInstance()) && upgradeKit.is(recipe.inputUpgradeKit.item)) {
                HashMap<Integer, ItemStack> copyItems = new HashMap<>();
                if (!recipe.slotCopying.isEmpty() && level.getBlockEntity(upgradeBlock) instanceof Container) {
                    Container container = (Container) level.getBlockEntity(upgradeBlock);
                    for (Entry<Integer, Integer> sourceSlot : recipe.slotCopying.entrySet()) {
                        copyItems.put(sourceSlot.getValue(), container.getItem(sourceSlot.getKey()));
                        container.removeItemNoUpdate(sourceSlot.getKey());
                    }
                    container.setChanged();
                }
                BlockState df = recipe.outputBlock.defaultBlockState();
                DirectionProperty facing = HorizontalDirectionalBlock.FACING;
                if (df.hasProperty(facing) && level.getBlockState(upgradeBlock).hasProperty(facing))
                    df = df.setValue(facing, level.getBlockState(upgradeBlock).getValue(facing));
                level.setBlockAndUpdate(upgradeBlock, df);
                if (!copyItems.isEmpty()) {
                    if (level.getBlockEntity(upgradeBlock) instanceof Container) {
                        Container newContainer = (Container) level.getBlockEntity(upgradeBlock);
                        for (Entry<Integer, ItemStack> destinationSlot : copyItems.entrySet()) {
                            newContainer.setItem(destinationSlot.getKey(), destinationSlot.getValue());
                        }
                        newContainer.setChanged();
                    } else {
                        NonNullList<ItemStack> nnl = NonNullList.create();
                        nnl.addAll(copyItems.values());
                        Containers.dropContents(level, upgradeBlock, nnl);
                    }
                }
                return true;
            }
        }
        return false;
    }

    public static class UpgradeKitSerializer implements RecipeSerializer<UpgradeKitCrafting> {

        private static final com.mojang.serialization.MapCodec<UpgradeKitCrafting> CODEC = new com.mojang.serialization.MapCodec<>() {
            @Override
            public <T> java.util.stream.Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return java.util.stream.Stream.of("input_block", "upgrade_kit", "output_block", "slot_copy").map(ops::createString);
            }

            @Override
            public <T> com.mojang.serialization.DataResult<UpgradeKitCrafting> decode(com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
                try {
                    JsonObject json = new JsonObject();
                    input.entries().forEach(e -> {
                        String key = ops.getStringValue(e.getFirst()).result().orElse("");
                        if (!key.isEmpty()) json.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, e.getSecond()));
                    });
                    Lazy<Ingredient> inputBlock = Lazy.of(() -> Ingredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, GsonHelper.getAsJsonObject(json, "input_block")).getOrThrow());
                    UpgradeKit upgradeKit = UpgradeKit.valueOf(GsonHelper.getAsString(json, "upgrade_kit"));
                    Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(GsonHelper.getAsString(json, "output_block")));
                    Map<Integer, Integer> slotCopy = new HashMap<>();
                    if (GsonHelper.isObjectNode(json, "slot_copy")) {
                        JsonObject slotJson = GsonHelper.getAsJsonObject(json, "slot_copy");
                        slotJson.entrySet().forEach((entry) -> slotCopy.put(Integer.parseInt(entry.getKey()), entry.getValue().getAsInt()));
                    }
                    return com.mojang.serialization.DataResult.success(new UpgradeKitCrafting(null, inputBlock, upgradeKit, block, slotCopy));
                } catch (Exception e) {
                    return com.mojang.serialization.DataResult.error(e::getMessage);
                }
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(UpgradeKitCrafting recipe, com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
                prefix.add("upgrade_kit", ops.createString(recipe.inputUpgradeKit.name()));
                return prefix;
            }
        };

        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, UpgradeKitCrafting> STREAM_CODEC = new net.minecraft.network.codec.StreamCodec<>() {
            @Override
            public UpgradeKitCrafting decode(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
                Ingredient inputBlock = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
                UpgradeKit upgradeKit = buffer.readEnum(UpgradeKit.class);
                Block block = BuiltInRegistries.BLOCK.get(buffer.readResourceLocation());
                Map<Integer, Integer> slotCopy = buffer.readMap((buf) -> buf.readInt(), (buf) -> buf.readInt());
                return new UpgradeKitCrafting(null, Lazy.of(() -> inputBlock), upgradeKit, block, slotCopy);
            }

            @Override
            public void encode(net.minecraft.network.RegistryFriendlyByteBuf buffer, UpgradeKitCrafting recipe) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.inputBlock.get());
                buffer.writeEnum(recipe.inputUpgradeKit);
                buffer.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(recipe.outputBlock));
                buffer.writeMap(recipe.slotCopying, (bufferkey, key) -> bufferkey.writeInt(key), (buffervalue, value) -> buffervalue.writeInt(value));
            }
        };

        @Override
        public com.mojang.serialization.MapCodec<UpgradeKitCrafting> codec() {
            return CODEC;
        }

        @Override
        public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, UpgradeKitCrafting> streamCodec() {
            return STREAM_CODEC;
        }
    }

    public static enum UpgradeKit {

        MKII(Registry.getItem("mkii_upgrade_kit")), ELECTRIC(Registry.getItem("electric_upgrade_kit"));

        private final Item item;

        UpgradeKit(Item item) {
            this.item = item;
        }
    }
}
