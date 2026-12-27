package me.haydenb.assemblylinemachines.registry;

import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Stream;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.block.energy.*;
import me.haydenb.assemblylinemachines.block.energy.BlockBatteryCell.*;
import me.haydenb.assemblylinemachines.block.energy.BlockCoalGenerator.*;
import me.haydenb.assemblylinemachines.block.energy.BlockCrankmill.*;
import me.haydenb.assemblylinemachines.block.energy.BlockEntropyReactor.*;
import me.haydenb.assemblylinemachines.block.energy.BlockFluidGenerator.*;
import me.haydenb.assemblylinemachines.block.energy.BlockGearbox.*;
import me.haydenb.assemblylinemachines.block.energy.BlockSimpleCrankCharger.TESimpleCrankCharger;
import me.haydenb.assemblylinemachines.block.energy.BlockToolCharger.TEToolCharger;
import me.haydenb.assemblylinemachines.block.fluids.*;
import me.haydenb.assemblylinemachines.block.fluids.FluidCondensedVoid.FluidCondensedVoidBlock;
import me.haydenb.assemblylinemachines.block.fluids.FluidNaphtha.BlockNaphthaFire;
import me.haydenb.assemblylinemachines.block.fluids.SplitFluid.GasFluid;
import me.haydenb.assemblylinemachines.block.fluids.SplitFluid.SpecialRenderFluidType;
import me.haydenb.assemblylinemachines.block.helpers.Material;
import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.block.machines.*;
import me.haydenb.assemblylinemachines.block.machines.BlockAutocraftingTable.*;
import me.haydenb.assemblylinemachines.block.machines.BlockBottomlessStorageUnit.*;
import me.haydenb.assemblylinemachines.block.machines.BlockCorruptingBasin.*;
import me.haydenb.assemblylinemachines.block.machines.BlockExperienceHopper.TEExperienceHopper;
import me.haydenb.assemblylinemachines.block.machines.BlockExperienceMill.*;
import me.haydenb.assemblylinemachines.block.machines.BlockExperienceSiphon.TEExperienceSiphon;
import me.haydenb.assemblylinemachines.block.machines.BlockFluidBath.TEFluidBath;
import me.haydenb.assemblylinemachines.block.machines.BlockFluidRouter.*;
import me.haydenb.assemblylinemachines.block.machines.BlockFluidTank.TEFluidTank;
import me.haydenb.assemblylinemachines.block.machines.BlockGreenhouse.*;
import me.haydenb.assemblylinemachines.block.machines.BlockHandGrinder.Blade;
import me.haydenb.assemblylinemachines.block.machines.BlockHandGrinder.TEHandGrinder;
import me.haydenb.assemblylinemachines.block.machines.BlockInteractor.*;
import me.haydenb.assemblylinemachines.block.machines.BlockOmnivoid.*;
import me.haydenb.assemblylinemachines.block.machines.BlockPoweredSpawner.*;
import me.haydenb.assemblylinemachines.block.machines.BlockPump.BlockPumpshaft;
import me.haydenb.assemblylinemachines.block.machines.BlockPump.TEPump;
import me.haydenb.assemblylinemachines.block.machines.BlockQuantumLink.*;
import me.haydenb.assemblylinemachines.block.machines.BlockQuarry.*;
import me.haydenb.assemblylinemachines.block.machines.BlockQuarryAddon.QuarryAddonShapes;
import me.haydenb.assemblylinemachines.block.machines.BlockRefinery.*;
import me.haydenb.assemblylinemachines.block.machines.BlockRefinery.BlockRefineryAddon.RefineryAddon;
import me.haydenb.assemblylinemachines.block.machines.BlockVacuumHopper.TEVacuumHopper;
import me.haydenb.assemblylinemachines.block.misc.*;
import me.haydenb.assemblylinemachines.block.misc.CorruptBlock.*;
import me.haydenb.assemblylinemachines.block.misc.CorruptTallGrassBlock.*;
import me.haydenb.assemblylinemachines.block.pipes.BlockPipe;
import me.haydenb.assemblylinemachines.block.pipes.PipeConnectorTileEntity;
import me.haydenb.assemblylinemachines.block.pipes.PipeConnectorTileEntity.PipeConnectorContainer;
import me.haydenb.assemblylinemachines.block.pipes.PipeConnectorTileEntity.PipeConnectorScreen;
import me.haydenb.assemblylinemachines.block.pipes.PipeProperties.TransmissionType;
import me.haydenb.assemblylinemachines.client.ter.*;
import me.haydenb.assemblylinemachines.crafting.*;
import me.haydenb.assemblylinemachines.item.*;
import me.haydenb.assemblylinemachines.item.IGearboxFuel.ItemGearboxFuel;
import me.haydenb.assemblylinemachines.item.ItemStirringStick.TemperatureResistance;
import me.haydenb.assemblylinemachines.item.ItemWrenchOMatic.EnchantmentEngineersFury;
import me.haydenb.assemblylinemachines.item.powertools.*;
import me.haydenb.assemblylinemachines.item.powertools.IToolWithCharge.EnchantmentOverclock;
import me.haydenb.assemblylinemachines.item.powertools.IToolWithCharge.PowerToolType;
import me.haydenb.assemblylinemachines.registry.config.ConfigCondition.ConfigConditionSerializer;
import me.haydenb.assemblylinemachines.registry.config.ConfigMatchTest;
import me.haydenb.assemblylinemachines.registry.datagen.*;
import me.haydenb.assemblylinemachines.registry.datagen.TagMaster.DataProviderContainer;
import me.haydenb.assemblylinemachines.registry.utils.Utils;
import me.haydenb.assemblylinemachines.registry.utils.WhitelistBiomeFilter;
import me.haydenb.assemblylinemachines.world.EntityCorruptShell;
import me.haydenb.assemblylinemachines.world.EntityCorruptShell.EntityCorruptShellRenderFactory;
import me.haydenb.assemblylinemachines.world.ModCommand.FluidArgument;
import me.haydenb.assemblylinemachines.world.RawFeatureDeserializer;
import me.haydenb.assemblylinemachines.world.chaosplane.ChaosPlaneCarver;
import me.haydenb.assemblylinemachines.world.effects.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.commands.synchronization.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;
import net.minecraft.world.level.material.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.crafting.CraftingHelper;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent.DataGeneratorConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.network.IContainerFactory;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.registries.ForgeRegistries.Keys;
import net.minecraft.core.registries.BuiltInRegistries;

public class Registry {

    //MAP REGISTRIES
    private static final TreeMap<String, Item> ITEMS = new TreeMap<>((o1, o2) -> o1.compareTo(o2));

    private static final ConcurrentHashMap<String, Block> BLOCKS = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, BlockEntityType<?>> BLOCK_ENTITIES = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, Pair<MenuType<?>, Integer>> CONTAINERS = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, RecipeSerializer<?>> RECIPE_SERIALIZERS = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, RecipeType<?>> RECIPE_TYPES = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, Fluid> FLUIDS = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, FluidType> FLUID_TYPES = new ConcurrentHashMap<>();

    //DEFERRED REGISTRIES
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Keys.MOB_EFFECTS, AssemblyLineMachines.MODID);

    private static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(Keys.ENCHANTMENTS, AssemblyLineMachines.MODID);

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Keys.SOUND_EVENTS, AssemblyLineMachines.MODID);

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Keys.ENTITY_TYPES, AssemblyLineMachines.MODID);

    private static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENT_TYPES = DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, AssemblyLineMachines.MODID);

    private static final DeferredRegister<RuleTestType<?>> RULE_TESTS = DeferredRegister.create(Registries.RULE_TEST, AssemblyLineMachines.MODID);

    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENT_MODIFIERS = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, AssemblyLineMachines.MODID);

    private static final DeferredRegister<Codec<? extends BiomeModifier>> BIOME_MODIFIERS = DeferredRegister.create(Keys.BIOME_MODIFIER_SERIALIZERS, AssemblyLineMachines.MODID);

    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AssemblyLineMachines.MODID);

    //EFFECTS
    public static final DeferredHolder<MobEffect, MobEffect> ENTROPY_POISONING = EFFECTS.register("entropy_poisoning", () -> new EffectEntropyPoisoning());

    public static final DeferredHolder<MobEffect, MobEffect> DEEP_BURN = EFFECTS.register("deep_burn", () -> new EffectDeepBurn());

    public static final DeferredHolder<MobEffect, MobEffect> DARK_EXPULSION = EFFECTS.register("dark_expulsion", () -> new EffectDarkExpulsion());

    //ENCHANTMENTS
    public static final DeferredHolder<Enchantment, Enchantment> OVERCLOCK = ENCHANTMENTS.register("overclock", () -> new EnchantmentOverclock());

    public static final DeferredHolder<Enchantment, Enchantment> ENGINEERS_FURY = ENCHANTMENTS.register("engineers_fury", () -> new EnchantmentEngineersFury());

    //SOUND EVENTS
    public static final DeferredHolder<SoundEvent, SoundEvent> CORRUPT_SHELL_AMBIENT = SOUNDS.register("corrupt_shell_ambient", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "corrupt_shell_ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> CORRUPT_SHELL_HURT = SOUNDS.register("corrupt_shell_hurt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "corrupt_shell_hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> CORRUPT_SHELL_DEATH = SOUNDS.register("corrupt_shell_death", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "corrupt_shell_death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> CORRUPT_SHELL_STEP = SOUNDS.register("corrupt_shell_step", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "corrupt_shell_step")));

    public static final DeferredHolder<SoundEvent, SoundEvent> ASSEMBLY_REQUIRED = SOUNDS.register("assembly_required", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "assembly_required")));

    //MISC
    public static final DeferredHolder<EntityType<?>, EntityType<EntityCorruptShell>> CORRUPT_SHELL = ENTITIES.register("corrupt_shell", () -> EntityType.Builder.of(EntityCorruptShell::new, MobCategory.MONSTER).build(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "corrupt_shell").toString()));

    public static final DeferredHolder<SingletonArgumentInfo<FluidArgument>, SingletonArgumentInfo<FluidArgument>> FLUID_ARGUMENT = ARGUMENT_TYPES.register("fluid", () -> ArgumentTypeInfos.registerByClass(FluidArgument.class, SingletonArgumentInfo.contextFree(() -> new FluidArgument())));

    public static final DeferredHolder<RuleTestType<ConfigMatchTest>, RuleTestType<ConfigMatchTest>> CONFIG_RULE_TEST = RULE_TESTS.register("config", () -> () -> ConfigMatchTest.CODEC);

    public static final DeferredHolder<PlacementModifierType<WhitelistBiomeFilter>, PlacementModifierType<WhitelistBiomeFilter>> WHITELIST_BIOME_FILTER = PLACEMENT_MODIFIERS.register("whitelist_biome", () -> () -> WhitelistBiomeFilter.CODEC);

    public static final DeferredHolder<Codec<? extends BiomeModifier>, Codec<? extends BiomeModifier>> RAW_FEATURE_MODIFIER = BIOME_MODIFIERS.register("raw_features", () -> RawFeatureDeserializer.CODEC);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = CREATIVE_TABS.register("creative_tab", () -> CreativeModeTab.builder().title(Component.translatable("item_group." + AssemblyLineMachines.MODID + ".creative_tab")).icon(() -> new ItemStack(Registry.getItem("pure_steel_gear"))).displayItems((params, output) -> {
        ArrayList<Item> items = new ArrayList<>(getAllItems());
        items.sort(new Comparator<Item>() {

            @Override
            public int compare(Item i1, Item i2) {
                if (i1 instanceof BlockItem && !(i2 instanceof BlockItem)) {
                    return -1;
                } else if (i2 instanceof BlockItem && !(i1 instanceof BlockItem)) {
                    return 1;
                } else {
                    return i1.getName(i1.getDefaultInstance()).getContents().toString().compareTo(i2.getName(i2.getDefaultInstance()).getContents().toString());
                }
            }
        });
        for (Item i : items) {
            output.accept(i);
        }
    }).withBackgroundLocation(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "textures/gui/creative/page.png")).withTabsImage(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "textures/gui/creative/tabs.png")).build());

    //REGISTER DEFERRED REGISTRIES
    public static void registerDeferredRegistries() {
        Stream.of(Registry.class.getDeclaredFields()).filter((f) -> f.getType().equals(DeferredRegister.class)).forEach((f) -> {
            try {
                ((DeferredRegister<?>) f.get(null)).register(FMLJavaModLoadingContext.get().getModEventBus());
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }


    //ENTITIES
    @SubscribeEvent
    public static void registerEntAttributes(EntityAttributeCreationEvent event) {
        event.put(CORRUPT_SHELL.get(), EntityCorruptShell.registerAttributeMap().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(CORRUPT_SHELL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMobSpawnRules, Operation.AND);
    }

    //COMMON SETUP
    @SubscribeEvent
    public static void common(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            craftingConditions();
        });
    }

    //CRAFTING CONDITIONS
    private static void craftingConditions() {
        CraftingHelper.register(ConfigConditionSerializer.INSTANCE);
    }

    //CLIENT SETUP
    @OnlyIn(Dist.CLIENT)
    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        FLUIDS.values().forEach((f) -> ItemBlockRenderTypes.setRenderLayer(f, RenderType.translucent()));
        BlockEntityRenderers.register((BlockEntityType<TEFluidTank>) getBlockEntity("fluid_tank"), new TankTER());
        BlockEntityRenderers.register((BlockEntityType<TEPoweredSpawner>) getBlockEntity("powered_spawner"), new PoweredSpawnerTER());
        BlockEntityRenderers.register((BlockEntityType<TEQuantumLink>) getBlockEntity("quantum_link"), new QuantumLinkTER());
        Utils.invokeAllMethods(BlockMachines.class, Void.TYPE);
        registerScreen("gearbox", ContainerGearbox.class, ScreenGearbox.class);
        registerScreen("pipe_connector", PipeConnectorContainer.class, PipeConnectorScreen.class);
        registerScreen("coal_generator", ContainerCoalGenerator.class, ScreenCoalGenerator.class);
        registerScreen("crankmill", ContainerCrankmill.class, ScreenCrankmill.class);
        registerScreen("battery_cell", ContainerBatteryCell.class, ScreenBatteryCell.class);
        registerScreen("autocrafting_table", ContainerAutocraftingTable.class, ScreenAutocraftingTable.class);
        registerScreen("refinery", ContainerRefinery.class, ScreenRefinery.class);
        registerScreen("fluid_router", ContainerFluidRouter.class, ScreenFluidRouter.class);
        registerScreen("interactor", ContainerInteractor.class, ScreenInteractor.class);
        registerScreen("bottomless_storage_unit", ContainerBottomlessStorageUnit.class, ScreenBottomlessStorageUnit.class);
        registerScreen("fluid_generator", ContainerFluidGenerator.class, ScreenFluidGenerator.class);
        registerScreen("experience_mill", ContainerExperienceMill.class, ScreenExperienceMill.class);
        registerScreen("powered_spawner", ContainerPoweredSpawner.class, ScreenPoweredSpawner.class);
        registerScreen("quarry", ContainerQuarry.class, ScreenQuarry.class);
        registerScreen("quantum_link", ContainerQuantumLink.class, ScreenQuantumLink.class);
        registerScreen("entropy_reactor", ContainerEntropyReactor.class, ScreenEntropyReactor.class);
        registerScreen("corrupting_basin", ContainerCorruptingBasin.class, ScreenCorruptingBasin.class);
        registerScreen("omnivoid", ContainerOmnivoid.class, ScreenOmnivoid.class);
        registerScreen("greenhouse", ContainerGreenhouse.class, ScreenGreenhouse.class);
        ItemProperties.registerGeneric(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "active"), (stack, level, entity, seed) -> stack.getItem() instanceof IToolWithCharge charge ? charge.getActivePropertyState(stack, entity) : 0f);
        ItemProperties.register(getItem("wrench_o_matic"), ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "wrenchmode"), (stack, level, entity, seed) -> stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("assemblylinemachines:wrenchmode") / 2f);
    }

    //BLOCK COLORS
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void registerBlockColorHandlers(RegisterColorHandlersEvent.Block event) {
        event.register((state, reader, pos, tint) -> reader.getBlockEntity(pos) instanceof TEGreenhouse greenhouse ? greenhouse.getBlockState().getValue(BlockGreenhouse.SPROUT).getTint(greenhouse.getItem(1).getItem(), tint) : 0, getBlock("greenhouse"));
        event.register((state, reader, pos, tint) -> reader.getBlockTint(pos, BiomeColors.FOLIAGE_COLOR_RESOLVER), getBlock("cocoa_leaves"));
        event.register((state, reader, pos, tint) -> {
            if (reader.getBlockEntity(pos) instanceof IMachineDataBridge bridge) {
                BathCrafting bc = (BathCrafting) bridge.getCurrentRecipe();
                if (bc != null)
                    return bc.getFluidTextureColor();
            }
            return 0;
        }, getBlock("kinetic_fluid_mixer"), getBlock("electric_fluid_mixer"), getBlock("mkii_fluid_mixer"));
        event.register((state, reader, pos, tint) -> {
            if (reader.getBlockEntity(pos) instanceof TEFluidBath bath) {
                if (bath.getRecipe() != null) {
                    return bath.getRecipe().getOutputTextureColor();
                } else {
                    return switch(bath.getBlockState().getValue(BlockFluidBath.FLUID)) {
                        case LAVA ->
                            0xcb3d07;
                        case WATER ->
                            BiomeColors.getAverageWaterColor(reader, pos);
                        case NONE ->
                            0;
                    };
                }
            }
            return 0;
        }, getBlock("fluid_bath"));
    }

    //ITEM COLORS
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void registerItemColorHandlers(RegisterColorHandlersEvent.Item event) {
        event.register((stack, index) -> {
            if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) {
                EntityType<?> entity = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(stack.getTag().getString("assemblylinemachines:mob")));
                if (entity != null)
                    return ItemMobCrystal.MOB_COLORS.getUnchecked(entity);
            }
            return 0x7d7d7d;
        }, getItem("mob_crystal"));
    }

    //ENTITY RENDERERS
    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void registerEntityRenderers(RegisterRenderers event) {
        event.registerEntityRenderer(CORRUPT_SHELL.get(), new EntityCorruptShellRenderFactory());
    }

    //DATAGEN
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) throws Exception {
        craftingConditions();
        Field f = ObfuscationReflectionHelper.findField(GatherDataEvent.class, "config");
        f.trySetAccessible();
        Collection<Path> inputs = ((DataGeneratorConfig) f.get(event)).getInputs();
        PrintWriter pw = new PrintWriter("logs/almdatagen.log", "UTF-8");
        pw.println("[DATAGEN SYSTEM - INFO]: Commencing ALM data generation...");
        if (event.includeServer()) {
            new DataProviderContainer(pw, event);
            new AutoRecipeGenerator(event, pw, inputs);
            new LootTableGenerator(event, pw);
        }
        if (event.includeClient()) {
            new ItemModelGenerator(event, pw, inputs);
        }
        event.getGenerator().run();
        pw.close();
    }

    //===============================================
    //ITEMS
    private static void createItem(String... names) {
        for (String s : names) {
            createItem(s);
        }
    }

    private static void createItem(String name) {
        Item.Properties properties = new Item.Properties();
        createItem(name, properties);
    }

    static void createItem(String name, Item.Properties properties) {
        Item i = new Item(properties);
        createItem(name, i);
    }

    static void createItem(String name, Item item) {
        ITEMS.put(name, item);
    }

    public static Item getItem(String name) {
        return ITEMS.get(name);
    }

    public static Collection<Item> getAllItems() {
        return Collections.unmodifiableCollection(ITEMS.values());
    }

    //BLOCKS
    private static void createBlock(String name, Material material, float hardness, float resistance, SoundType sound, boolean requireToolToDrop, TagKey<Block> type, TagKey<Block> level, boolean item) {
        Block.Properties properties = material.createBlockProperties().strength(hardness, resistance).sound(sound);
        if (requireToolToDrop) {
            properties = properties.requiresCorrectToolForDrops();
        }
        createBlock(name, properties, type, level, item);
    }

    private static void createBlock(String name, Material material, float hardness, float resistance, SoundType sound, boolean requireToolToDrop, boolean item) {
        Block.Properties properties = material.createBlockProperties().strength(hardness, resistance).sound(sound);
        if (requireToolToDrop) {
            properties = properties.requiresCorrectToolForDrops();
        }
        createBlock(name, properties, item);
    }

    private static void createBlock(String name, Block.Properties properties, TagKey<Block> type, TagKey<Block> level, boolean item) {
        class BlockWithTags extends Block implements TagMaster.IMiningLevelDataGenProvider {

            public BlockWithTags(Properties p) {
                super(p);
            }

            @Override
            public TagKey<Block> getToolType() {
                return type;
            }

            @Override
            public TagKey<Block> getToolLevel() {
                return level;
            }
        }
        createBlock(name, new BlockWithTags(properties), item);
    }

    private static void createBlock(String name, Block.Properties properties, boolean item) {
        Block b = new Block(properties);
        createBlock(name, b, item);
    }

    public static void createBlock(String name, Block block, boolean item) {
        BLOCKS.put(name, block);
        if (item) {
            createItem(name, new BlockItem(block, new Item.Properties()));
        }
    }

    public static Block getBlock(String name) {
        return BLOCKS.get(name);
    }

    public static Collection<Block> getAllBlocks() {
        return Collections.unmodifiableCollection(BLOCKS.values());
    }

    //FLUIDS
    public static Fluid getFluid(String name) {
        return FLUIDS.get(name);
    }

    public static FluidType getFluidType(String name) {
        return FLUID_TYPES.get(name);
    }

    public static Set<Entry<String, Fluid>> getAllFluids() {
        return Collections.unmodifiableSet(FLUIDS.entrySet());
    }

    public static BaseFlowingFluid.Properties basicFFFProperties(String name) {
        return new BaseFlowingFluid.Properties(() -> Registry.FLUID_TYPES.get(name), () -> Registry.FLUIDS.get(name), () -> Registry.FLUIDS.get(name + "_flowing")).block(() -> (LiquidBlock) BLOCKS.get(name + "_block")).bucket(() -> ITEMS.get(name + "_bucket"));
    }

    public static void createFluid(String name, Function<Boolean, Fluid> fluidFunction, Either<LiquidBlock, Boolean> block, boolean bucket, FluidType.Properties typeProperties) {
        createFluid(name, Optional.of(fluidFunction.apply(true)), Optional.of(fluidFunction.apply(false)), block, bucket, typeProperties);
    }

    public static void createFluid(String name, Optional<Fluid> still, Optional<Fluid> flowing, Either<LiquidBlock, Boolean> block, boolean bucket, FluidType.Properties typeProperties) {
        createFluid(name, still, flowing, block, bucket, typeProperties, null);
    }

    public static void createFluid(String name, Function<Boolean, Fluid> fluidFunction, Either<LiquidBlock, Boolean> block, boolean bucket, FluidType.Properties typeProperties, Function<SpecialRenderFluidType, SpecialRenderFluidType> typeModifier) {
        createFluid(name, Optional.of(fluidFunction.apply(true)), Optional.of(fluidFunction.apply(false)), block, bucket, typeProperties, typeModifier);
    }

    public static void createFluid(String name, Optional<Fluid> still, Optional<Fluid> flowing, Either<LiquidBlock, Boolean> block, boolean bucket, FluidType.Properties typeProperties, Function<SpecialRenderFluidType, SpecialRenderFluidType> typeModifier) {
        SpecialRenderFluidType srft = new SpecialRenderFluidType(typeProperties.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.FLUID_VAPORIZE, SoundEvents.LAVA_EXTINGUISH), name, flowing.isPresent());
        if (typeModifier != null)
            srft = typeModifier.apply(srft);
        FLUID_TYPES.put(name, srft);
        if (still.isPresent())
            FLUIDS.put(name, still.get());
        if (flowing.isPresent())
            FLUIDS.put(name + "_flowing", flowing.get());
        if (block.left().isPresent() || block.right().get() == true) {
            LiquidBlock regBlock = block.left().isPresent() ? block.left().get() : new LiquidBlock(() -> (FlowingFluid) FLUIDS.get(name), Material.WATER.createBlockProperties().noLootTable());
            BLOCKS.put(name + "_block", regBlock);
        }
        if (bucket)
            ITEMS.put(name + "_bucket", new BucketItem(() -> FLUIDS.get(name), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    }

    //TILE ENTITIES
    public static BlockEntityType<?> getBlockEntity(String name) {
        return BLOCK_ENTITIES.get(name);
    }

    public static void createBlockEntity(String name, BlockEntityType<?> type) {
        BLOCK_ENTITIES.put(name, type);
    }

    public static <T extends BlockEntity> void createBlockEntity(String name, Class<T> clazz, List<Block> blocks) {
        createBlockEntity(name, clazz, blocks.toArray(new Block[blocks.size()]));
    }

    public static <T extends BlockEntity> void createBlockEntity(String name, Class<T> clazz, Block... blocks) {
        BLOCK_ENTITIES.put(name, BlockEntityType.Builder.of((pos, state) -> {
            T inst;
            try {
                inst = clazz.getConstructor(BlockPos.class, BlockState.class).newInstance(pos, state);
            } catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException e) {
                inst = null;
                e.printStackTrace();
            }
            return inst;
        }, blocks).build(null));
    }

    public static <T extends BlockEntity> void createBlockEntity(String name, Class<T> clazz) {
        createBlockEntity(name, clazz, Registry.getBlock(name));
    }

    //CONTAINERS, CONTAINER IDS, SCREENS
    public static MenuType<?> getContainerType(String name) {
        return CONTAINERS.get(name).getFirst();
    }

    public static Integer getContainerId(String name) {
        return CONTAINERS.get(name).getSecond();
    }

    public static <T extends AbstractContainerMenu> void createContainer(String name, Class<T> clazz) {
        MenuType<?> mt = IMenuTypeExtension.create(new IContainerFactory<T>() {

            @Override
            public T create(int windowId, Inventory inv, FriendlyByteBuf data) {
                try {
                    return clazz.getConstructor(int.class, Inventory.class, FriendlyByteBuf.class).newInstance(windowId, inv, data);
                } catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException e) {
                    e.printStackTrace();
                    return null;
                }
            }
        });
        createContainer(name, mt);
    }

    public static void createContainer(String name, MenuType<?> menu) {
        int id = CONTAINERS.entrySet().stream().max((entry1, entry2) -> entry1.getValue().getSecond() > entry2.getValue().getSecond() ? 1 : -1).map((o) -> o.getValue().getSecond() + 1).orElse(1000);
        CONTAINERS.put(name, Pair.of(menu, id));
    }

    @SuppressWarnings("unchecked")
    @OnlyIn(Dist.CLIENT)
    public static <//Use carefully! Unchecked
    T extends AbstractContainerMenu, X extends Screen & MenuAccess<T>> void registerScreen(String name, Class<T> ctc, Class<X> scc) {
        MenuScreens.register((MenuType<T>) getContainerType(name), new MenuScreens.ScreenConstructor<T, X>() {

            @Override
            public X create(T p_create_1_, Inventory p_create_2_, Component p_create_3_) {
                try {
                    return scc.getConstructor(ctc, Inventory.class, Component.class).newInstance(p_create_1_, p_create_2_, p_create_3_);
                } catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException e) {
                    e.printStackTrace();
                    return null;
                }
            }
        });
    }

    //CRAFTING
    public static void createRecipe(RecipeType<?> type, RecipeSerializer<?> serializer) {
        RECIPE_TYPES.put(type.toString().split(":")[1], type);
        RECIPE_SERIALIZERS.put(type.toString().split(":")[1], serializer);
    }
}
