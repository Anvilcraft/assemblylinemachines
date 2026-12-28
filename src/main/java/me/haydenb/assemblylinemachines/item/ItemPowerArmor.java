package me.haydenb.assemblylinemachines.item;

import java.util.*;
import java.util.function.Consumer;

import org.jetbrains.annotations.NotNull;

import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.client.armor.ArmorData;
import me.haydenb.assemblylinemachines.client.armor.ArmorModel;
import me.haydenb.assemblylinemachines.item.powertools.IToolWithCharge;
import me.haydenb.assemblylinemachines.registry.Registry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = AssemblyLineMachines.MODID)
public class ItemPowerArmor extends ArmorItem implements IToolWithCharge {

	private final PowerToolType ptt;

	private static final ArrayList<UUID> FLYING = new ArrayList<>();

	public ItemPowerArmor(Holder<ArmorMaterial> pMaterial, ArmorItem.Type pSlot, Properties pProperties) {
		this(ItemTiers.getTier(pMaterial).getPowerToolType(), pMaterial, pSlot, pProperties);
	}

	public ItemPowerArmor(PowerToolType ptt, Holder<ArmorMaterial> pMaterial, ArmorItem.Type pSlot, Properties pProperties) {
		super(pMaterial, pSlot, pProperties);
		this.ptt = ptt;
	}

	@Override
	public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
		ItemStack resStack = damageItem(stack, amount);
		return resStack == null ? super.damageItem(stack, amount, entity, onBroken) : super.damageItem(resStack, 0, entity, onBroken);
	}

	@Override
	public void appendHoverText(ItemStack pStack, Item.TooltipContext pLevel, List<Component> pTooltipComponents,
			TooltipFlag pIsAdvanced) {
		this.addEnergyInfoToHoverText(pStack, pTooltipComponents);
		if(ptt == PowerToolType.ENHANCED_MYSTIUM) pTooltipComponents.add(Component.literal("Enables creative flight at the cost of power.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
	}

	@Override
	public boolean isFoil(ItemStack pStack) {
		return ptt == PowerToolType.ENHANCED_MYSTIUM ? true : super.isFoil(pStack);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		if(!stack.has(DataComponents.CUSTOM_DATA) || stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt(ptt.keyName) == 0) return super.isBarVisible(stack);
		return stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt(ptt.keyName) != this.getMaxPower(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		CompoundTag compound = stack.has(DataComponents.CUSTOM_DATA) ? stack.get(DataComponents.CUSTOM_DATA).copyTag() : new CompoundTag();
		int dmg = compound.getInt(ptt.keyName);
		if(dmg == 0) {
			return super.getBarColor(stack);
		}else {
			float v = (float) dmg / (float) getMaxPower(stack);
			return ARGB32.color(255, Math.round(v * 255f), Math.round(v * 255f), 255);
		}

	}

	@Override
	public int getBarWidth(ItemStack stack) {
		CompoundTag compound = stack.has(DataComponents.CUSTOM_DATA) ? stack.get(DataComponents.CUSTOM_DATA).copyTag() : new CompoundTag();
		int dmg = compound.getInt(ptt.keyName);
		return dmg == 0 ? super.getBarWidth(stack) : Math.round(((float)dmg/ (float) getMaxPower(stack)) * 13.0f);
	}

	@Override
	public PowerToolType getPowerToolType() {
		return ptt;
	}

	@Override
	public boolean canUseSecondaryAbilities(ItemStack stack) {
		return false;
	}

	@Override
	public float getActivePropertyState(ItemStack stack, LivingEntity entity) {
		return 0f;
	}
	
	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new IClientItemExtensions() {
			private Optional<ArmorModel> model = null;

			@Override
			public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
					EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
				if(model == null) model = ArmorData.get(ptt.toString().toLowerCase(), equipmentSlot);
				return model.isPresent() ? model.get() : original;
			}
		});
	}

	@SubscribeEvent
	public static void cancelFlight(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if(!player.getItemBySlot(EquipmentSlot.CHEST).getItem().equals(Registry.getItem("enhanced_mystium_chestplate"))) {
			FlightManagementEvents.remove(player, player.level());
		} else if (!player.level().isClientSide) {
			ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
			CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
			IToolWithCharge.PowerToolType ptt = IToolWithCharge.PowerToolType.ENHANCED_MYSTIUM;
			if(tag.getInt(ptt.keyName) > 0) {
				if(!FLYING.contains(player.getUUID())) {
					FLYING.add(player.getUUID());
					player.getAbilities().mayfly = true;
					player.onUpdateAbilities();
				}
				if(player.getAbilities().flying) {
					int flightTimer = tag.getInt("assemblylinemachines:flight_timer");
					if(flightTimer <= 0) {
						stack.hurtAndBreak(1, player, EquipmentSlot.CHEST);
						tag.putInt("assemblylinemachines:flight_timer", 5);
					} else {
						tag.putInt("assemblylinemachines:flight_timer", flightTimer - 1);
					}
					stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
				}
			} else {
				FlightManagementEvents.remove(player, player.level());
			}
		}
	}

	@EventBusSubscriber(modid = AssemblyLineMachines.MODID, bus = Bus.GAME)
	public static class FlightManagementEvents{

		
		@SubscribeEvent
		public static void clearOnQuit(EntityLeaveLevelEvent event) {
			remove(event.getEntity(), event.getLevel());
		}

		@SubscribeEvent
		public static void clearOnJoin(EntityJoinLevelEvent event) {
			remove(event.getEntity(), event.getLevel());
		}

		private static void remove(Entity entity, Level world) {
			if(!world.isClientSide() && entity instanceof Player player && FLYING.contains(player.getUUID())) {
				FLYING.remove(player.getUUID());
				if(!player.isCreative()) {
					player.getAbilities().flying = false;
					player.getAbilities().mayfly = false;
					player.onUpdateAbilities();
				}

			}
		}
	}

}
