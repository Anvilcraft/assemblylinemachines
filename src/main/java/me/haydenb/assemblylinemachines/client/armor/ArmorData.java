package me.haydenb.assemblylinemachines.client.armor;

import java.util.*;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import net.minecraft.client.model.geom.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = AssemblyLineMachines.MODID, bus = Bus.MOD, value = Dist.CLIENT)
public class ArmorData {

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void registerLayers(RegisterLayerDefinitions event) {
        event.registerLayerDefinition(Models.MYSTIUM_OUTER_LAYER, () -> MystiumArmorModel.outerLayer());
        event.registerLayerDefinition(Models.MYSTIUM_INNER_LAYER, () -> MystiumArmorModel.innerLayer());
        event.registerLayerDefinition(Models.ENHANCED_MYSTIUM_OUTER_LAYER, () -> MystiumArmorModel.outerLayerEnhanced());
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void addLayers(AddLayers event) {
        EntityModelSet ems = event.getEntityModels();
        Models.BAKED_MODELS.put("mystium", bake(ems, Models.MYSTIUM_OUTER_LAYER, Models.MYSTIUM_INNER_LAYER));
        Models.BAKED_MODELS.put("enhanced_mystium", bake(ems, Models.ENHANCED_MYSTIUM_OUTER_LAYER, Models.MYSTIUM_INNER_LAYER));
    }

    @OnlyIn(Dist.CLIENT)
    private static Map<EquipmentSlot, ArmorModel> bake(EntityModelSet ems, ModelLayerLocation outer, ModelLayerLocation inner) {
        Map<EquipmentSlot, ArmorModel> map = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ModelPart model = ems.bakeLayer(slot == EquipmentSlot.LEGS ? inner : outer);
            map.put(slot, new ArmorModel(model, slot));
        }
        return map;
    }

    @OnlyIn(Dist.CLIENT)
    private static ModelLayerLocation get(String setName, String part) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, setName + "_" + part), part + "_armor");
    }

    @OnlyIn(Dist.CLIENT)
    public static Optional<ArmorModel> get(String cat, EquipmentSlot slot) {
        return Optional.ofNullable(Models.BAKED_MODELS.getOrDefault(cat, Collections.emptyMap()).get(slot));
    }

    @OnlyIn(Dist.CLIENT)
    public static class Models {

        private static final HashMap<String, Map<EquipmentSlot, ArmorModel>> BAKED_MODELS = new HashMap<>();

        private static final ModelLayerLocation MYSTIUM_OUTER_LAYER = get("mystium", "outer");

        private static final ModelLayerLocation MYSTIUM_INNER_LAYER = get("mystium", "inner");

        private static final ModelLayerLocation ENHANCED_MYSTIUM_OUTER_LAYER = get("enhanced_mystium", "outer");
    }
}
