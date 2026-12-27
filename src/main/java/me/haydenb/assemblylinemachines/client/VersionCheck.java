package me.haydenb.assemblylinemachines.client;

import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.ClickEvent.Action;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.VersionChecker;
import net.neoforged.fml.VersionChecker.CheckResult;
import net.neoforged.fml.VersionChecker.Status;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = AssemblyLineMachines.MODID, value = {Dist.CLIENT})
public class VersionCheck {

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void join(LoggingIn event) {
		if(ALMConfig.getClientConfig().receiveUpdateMessages().get()) {
			CheckResult result = VersionChecker.getResult(AssemblyLineMachines.MOD_CONTAINER.get().getModInfo());
			if(result.status() == Status.BETA_OUTDATED || result.status() == Status.OUTDATED) {
				MutableComponent tc = Component.literal("[AssemblyLineMachines] Update available, version " + result.target().getCanonical() + ". ").append(Component.literal("Click to Update!").withStyle(ChatFormatting.DARK_GREEN));
				tc.withStyle(tc.getStyle().withClickEvent(new ClickEvent(Action.OPEN_URL, result.url())));
				event.getPlayer().sendSystemMessage(tc);
			}
		}
	}
}
