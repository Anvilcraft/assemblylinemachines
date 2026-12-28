package me.haydenb.assemblylinemachines.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.item.ItemTiers.ToolDefaults.Stats;
import me.haydenb.assemblylinemachines.item.powertools.IToolWithCharge.PowerToolType;
import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public enum ItemTiers {

    TITANIUM(ToolDefaults.TITANIUM, "titanium", () -> {
        return Ingredient.of(Registry.getItem("titanium_ingot"));
    }),
    STEEL(ToolDefaults.STEEL, "steel", () -> {
        return Ingredient.of(Registry.getItem("steel_ingot"));
    }),
    CRANK(ToolDefaults.CRANK, null, () -> {
        return Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("assemblylinemachines", "precious_gears")));
    }),
    MYSTIUM(ToolDefaults.MYSTIUM, "mystium", () -> {
        return Ingredient.of(Registry.getItem("mystium_ingot"));
    }),
    NOVASTEEL(ToolDefaults.NOVASTEEL, null, () -> {
        return Ingredient.of(Registry.getItem("novasteel_ingot"));
    }),
    CRG(ToolDefaults.CRG, "crg", () -> Ingredient.EMPTY);

    private final Tier itemTier;

    private final Holder<ArmorMaterial> armorTier;

    private PowerToolType powerToolType = null;

    private final ToolDefaults toolDefaults;

    private final Cache<Stats, Number> statCache = CacheBuilder.newBuilder().build();

    ItemTiers(ToolDefaults toolDefaults, String armorSetName, Supplier<Ingredient> ingredient) {
        class ItemTier implements Tier {

            private final TagKey<Block> blockTag;

            public ItemTier() {
                this.blockTag = tagForTier(toolDefaults);
            }

            @Override
            public int getUses() {
                return getStat(Stats.DURABILITY).intValue();
            }

            @Override
            public float getSpeed() {
                return getStat(Stats.HRV_SPEED).floatValue();
            }

            @Override
            public float getAttackDamageBonus() {
                return getStat(Stats.ATTACK).floatValue();
            }

            @Override
            public int getEnchantmentValue() {
                return getStat(Stats.ENCHANT).intValue();
            }

            @Override
            public Ingredient getRepairIngredient() {
                return ingredient.get();
            }

            @Override
            public TagKey<Block> getIncorrectBlocksForDrops() {
                return blockTag != null ? blockTag
                    : TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "incorrect_for_" + ItemTiers.this.name().toLowerCase() + "_tool"));
            }
        }

        this.toolDefaults = toolDefaults;
        this.itemTier = new ItemTier();

        if (armorSetName != null) {
            int dRed = toolDefaults.getOrDefault(Stats.D_REDUCTION, 0).intValue();
            int enchant = toolDefaults.getOrDefault(Stats.ENCHANT, 0).intValue();
            float tough = toolDefaults.getOrDefault(Stats.TOUGH, 0).floatValue();
            float kbRes = toolDefaults.getOrDefault(Stats.KB_RES, 0).floatValue();

            Map<Type, Integer> defenseMap = Map.of(
                Type.HELMET, Math.round(dRed * 1.0f),
                Type.CHESTPLATE, Math.round(dRed * 1.5f),
                Type.LEGGINGS, Math.round(dRed * 1.25f),
                Type.BOOTS, Math.round(dRed * 0.8f)
            );

            String finalName = armorSetName;
            ArmorMaterial mat = new ArmorMaterial(
                defenseMap,
                enchant,
                SoundEvents.ARMOR_EQUIP_DIAMOND,
                ingredient,
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, finalName))),
                tough,
                kbRes
            );
            this.armorTier = Holder.direct(mat);
        } else {
            this.armorTier = null;
        }

        try {
            this.powerToolType = PowerToolType.valueOf(this.toString());
        } catch (IllegalArgumentException e) {
        }
    }

    private static TagKey<Block> tagForTier(ToolDefaults toolDefaults) {
        return null;
    }

    public Tier getItemTier() {
        return itemTier;
    }

    public Holder<ArmorMaterial> getArmorTier() {
        return armorTier;
    }

    public PowerToolType getPowerToolType() {
        return powerToolType;
    }

    public static ItemTiers getTier(Tier tier) {
        for (ItemTiers vals : ItemTiers.values()) {
            if (vals.getItemTier().equals(tier)) {
                return vals;
            }
        }
        return null;
    }

    public static ItemTiers getTier(Holder<ArmorMaterial> tier) {
        for (ItemTiers vals : ItemTiers.values()) {
            if (vals.armorTier != null && vals.armorTier.equals(tier)) {
                return vals;
            }
        }
        return null;
    }

    private Number getStat(Stats stat) {
        try {
            return statCache.get(stat, () -> toolDefaults.get(stat));
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public static enum ToolDefaults {

        TITANIUM(List.of(Stats.ATTACK, Stats.HRV_SPEED, Stats.ENCHANT, Stats.DURABILITY, Stats.KB_RES, Stats.D_REDUCTION, Stats.TOUGH), 5, 7, 8, 1150, 0, 4, 0),
        STEEL(List.of(Stats.ATTACK, Stats.HRV_SPEED, Stats.ENCHANT, Stats.DURABILITY, Stats.KB_RES, Stats.D_REDUCTION, Stats.TOUGH), 7, 9, 6, 1800, 0.1, 4, 2.5),
        CRANK(List.of(Stats.ATTACK, Stats.HRV_SPEED, Stats.ENCHANT, Stats.DURABILITY, Stats.SP_ENERGY), 8, 11, 16, 75, 750),
        MYSTIUM(List.of(Stats.ATTACK, Stats.HRV_SPEED, Stats.ENCHANT, Stats.DURABILITY, Stats.KB_RES, Stats.D_REDUCTION, Stats.TOUGH, Stats.SP_ENERGY, Stats.SP_ENH_ENERGY), 9, 19, 28, 150, 0.15, 7, 5, 1000000, 10000000),
        NOVASTEEL(List.of(Stats.ATTACK, Stats.HRV_SPEED, Stats.ENCHANT, Stats.DURABILITY, Stats.SP_ENERGY), 10.5, 23, 37, 300, 20000000),
        CRG(List.of(Stats.ENCHANT, Stats.DURABILITY, Stats.KB_RES, Stats.D_REDUCTION, Stats.TOUGH), 3, 750, 0, 5, 0);

        private final HashMap<Stats, Number> stats = new HashMap<>();

        ToolDefaults(List<Stats> statTypes, Number... data) {
            if (statTypes.size() != data.length)
                throw new IllegalArgumentException("Stat types does not equal data length.");
            for (int i = 0; i < statTypes.size(); i++) stats.put(statTypes.get(i), data[i]);
        }

        public Number get(Stats stat) {
            return stats.get(stat);
        }

        public Number getOrDefault(Stats stat, Number def) {
            return stats.getOrDefault(stat, def);
        }

        public static enum Stats {

            ATTACK,
            HRV_SPEED,
            ENCHANT,
            DURABILITY,
            KB_RES,
            D_REDUCTION,
            TOUGH,
            SP_ENERGY,
            SP_ENH_ENERGY
        }
    }
}
