package me.haydenb.assemblylinemachines;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import me.haydenb.assemblylinemachines.plugins.PluginMekanism;
import me.haydenb.assemblylinemachines.plugins.PluginTOP;
import me.haydenb.assemblylinemachines.registry.Registry;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig;
import me.haydenb.assemblylinemachines.world.CapabilityBooks;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(AssemblyLineMachines.MODID)
public final class AssemblyLineMachines {

    public static final String MODID = "assemblylinemachines";

    public static final Lazy<ModContainer> MOD_CONTAINER = Lazy.of(() -> ModList.get().getModContainerById(MODID).orElse(null));

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public AssemblyLineMachines(ModContainer modContainer) {
        //Registers all sided-config files.
        ALMConfig.registerSpecs(modContainer);
        //The One Probe plugin registration.
        PluginTOP.register();
        //Registers Book Capability events using listeners.
        CapabilityBooks.registerAllEvents();
        //Registers all deferred registries.
        Registry.registerDeferredRegistries(modContainer.getEventBus());
        //Registers gases if Mekanism is installed.
        PluginMekanism.INTERFACE.get().registerGases();
    }
}
