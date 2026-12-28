package me.haydenb.assemblylinemachines.item;

import java.util.List;

import com.google.common.cache.*;

import me.haydenb.assemblylinemachines.block.pipes.BlockPipe;
import me.haydenb.assemblylinemachines.registry.Registry;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ItemWrenchOMatic extends Item {

	private static final LoadingCache<Integer, ItemAttributeModifiers> WRATH_MODE_ATTRIBUTE_CACHE = CacheBuilder.newBuilder().build(CacheLoader.from((i) -> {
		return ItemAttributeModifiers.builder()
			.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(ResourceLocation.fromNamespaceAndPath("assemblylinemachines", "wrench_attack_damage"), ALMConfig.getServerConfig().engineersFuryMultiplier().get(), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
			.add(Attributes.ATTACK_SPEED, new AttributeModifier(ResourceLocation.fromNamespaceAndPath("assemblylinemachines", "wrench_attack_speed"), -0.8d, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
			.add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(ResourceLocation.fromNamespaceAndPath("assemblylinemachines", "wrench_knockback"), Math.min(5d, 0.5d + (i * ALMConfig.getServerConfig().engineersFuryMultiplier().get())), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
			.build();
	}));

	public ItemWrenchOMatic() {
		super(new Item.Properties().stacksTo(1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
		if(!pLevel.isClientSide && pPlayer.isCrouching() && pUsedHand == InteractionHand.MAIN_HAND){
			CompoundTag compound = pPlayer.getMainHandItem().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
			int newMode = switch(compound.getInt("assemblylinemachines:wrenchmode")) {
			case 0 -> 1;
			case 1 -> 2;
			default -> 0;
			};

			pPlayer.displayClientMessage(Component.literal(switch(newMode) {
			case 1 -> "Switched to Interact Mode.";
			case 2 -> "Switched to Wrath Mode.";
			default -> "Switched to Wrench Mode.";
			}), true);

			compound.putInt("assemblylinemachines:wrenchmode", newMode);
		}
		return super.use(pLevel, pPlayer, pUsedHand);
	}

	@Override
	public InteractionResult useOn(UseOnContext pContext) {
		if(!pContext.getLevel().isClientSide() && pContext.getHand() == InteractionHand.MAIN_HAND) {
			switch(pContext.getItemInHand().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("assemblylinemachines:wrenchmode")) {
			//WRENCH
			case 0 -> {
				BlockState state = pContext.getLevel().getBlockState(pContext.getClickedPos());
				if(state.getBlock() instanceof BlockPipe pipe) {
					pContext.getLevel().setBlockAndUpdate(pContext.getClickedPos(), pipe.updateConnections(state, Direction.values(), pContext.getLevel(), pContext.getClickedPos(), pContext.getPlayer(), pContext.getClickedFace().getOpposite()));
				}
			}
			//INTERACT
			case 1 -> {
				BlockState state = pContext.getLevel().getBlockState(pContext.getClickedPos());
				if(state.hasProperty(HorizontalDirectionalBlock.FACING)) {
					Direction dir = state.getValue(HorizontalDirectionalBlock.FACING);
					dir = pContext.getPlayer().isCrouching() ? dir.getCounterClockWise() : dir.getClockWise();
					pContext.getLevel().setBlockAndUpdate(pContext.getClickedPos(), state.setValue(HorizontalDirectionalBlock.FACING, dir));
				}
			}
			}
		}
		return InteractionResult.SUCCESS;
	}
	
	@Override
	public void appendHoverText(ItemStack pStack, Item.TooltipContext pLevel, List<Component> pTooltipComponents,
			TooltipFlag pIsAdvanced) {
		pTooltipComponents.addAll(switch(pStack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("assemblylinemachines:wrenchmode")) {
		//Interact
		case 1 -> List.of(Component.literal("Interact Mode:").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC), Component.literal("- Can rotate machines and other blocks.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		//Wrath
		case 2 -> List.of(Component.literal("Wrath Mode:").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), Component.literal("- Deals additional damage and knockback.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC),
				Component.literal("- Can be enchanted with Engineer's Fury.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		//Wrench
		default -> List.of(Component.literal("Wrench Mode:").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC), Component.literal("- Can reconfigure connections on Pipes.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		});
		super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
	}

	@Override
	public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
		if(stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("assemblylinemachines:wrenchmode") == 2) {
			return WRATH_MODE_ATTRIBUTE_CACHE.getUnchecked(stack.getEnchantmentLevel(Registry.ENGINEERS_FURY));
		}
		return super.getDefaultAttributeModifiers(stack);
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return true;
	}

	@Override
	public int getEnchantmentValue(ItemStack stack) {
		return 30;
	}

}
