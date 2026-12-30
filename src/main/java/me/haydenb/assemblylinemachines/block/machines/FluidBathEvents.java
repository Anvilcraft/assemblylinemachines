package me.haydenb.assemblylinemachines.block.machines;

import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(bus = Bus.GAME, modid = AssemblyLineMachines.MODID)
public class FluidBathEvents {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isShiftKeyDown() && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BlockFluidBath) {
            event.setUseBlock(TriState.TRUE);
        }
    }
}
