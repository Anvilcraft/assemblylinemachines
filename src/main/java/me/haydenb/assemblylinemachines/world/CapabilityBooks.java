package me.haydenb.assemblylinemachines.world;

import java.util.UUID;
import java.util.function.Supplier;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.plugins.PluginPatchouli;
import me.haydenb.assemblylinemachines.registry.PacketHandler;
import me.haydenb.assemblylinemachines.registry.PacketHandler.PacketData;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class CapabilityBooks {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AssemblyLineMachines.MODID);

    public static final Supplier<AttachmentType<BookDistroCapability>> BOOK_DISTRO =
        ATTACHMENT_TYPES.register("book_distro", () -> AttachmentType.serializable(BookDistroCapability::new).build());

    public static void registerAllEvents() {
        IEventBus bus = NeoForge.EVENT_BUS;
        if (FMLLoader.getDist() == Dist.CLIENT)
            bus.addListener((LoggingIn event) -> {
                if (ALMConfig.getClientConfig().receiveGuideBook().get()) {
                    AssemblyLineMachines.LOGGER.debug("Sending request for guide to server from player " + event.getPlayer().getDisplayName().getString() + ".");
                    PacketData pd = new PacketData("request_book");
                    pd.writeUUID("uuid", event.getPlayer().getUUID());
                    PacketDistributor.sendToServer(pd);
                }
            });
    }

    public static void guideBookServerRequestHandler(UUID uuid) {
        if (ALMConfig.getServerConfig().distributeGuideBook().get()) {
            ServerPlayer player = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(uuid);
            if (player == null)
                throw new NullPointerException("UUID-based player lookup failed.");
            AssemblyLineMachines.LOGGER.debug("Received request to dispense book for player " + player.getDisplayName().getString() + ".");
            player.getData(BOOK_DISTRO.get()).giveBook(player);
            return;
        }
        AssemblyLineMachines.LOGGER.debug("Consuming request to dispense guide from " + uuid.toString() + ".");
    }

    public interface IBookDistroCapability {
        boolean giveBook(Player player);
        boolean receivedBook();
    }

    public static class BookDistroCapability implements IBookDistroCapability, INBTSerializable<CompoundTag> {

        boolean givenBook = false;

        public BookDistroCapability() {}

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("assemblylinemachines:given_book", givenBook);
            return tag;
        }

        @Override
        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
            givenBook = nbt.getBoolean("assemblylinemachines:given_book");
        }

        @Override
        public boolean giveBook(Player player) {
            if (!givenBook) {
                ItemStack book = PluginPatchouli.INTERFACE.get().getBookItem();
                if (!book.isEmpty()) {
                    givenBook = true;
                    player.addItem(book);
                    player.shouldBeSaved();
                    AssemblyLineMachines.LOGGER.debug("Guide dispensed successfully.");
                    return true;
                }
                AssemblyLineMachines.LOGGER.debug("Patchouli is not installed on the server.");
                return false;
            }
            AssemblyLineMachines.LOGGER.debug("Guide has already been dispensed to this player.");
            return false;
        }

        @Override
        public boolean receivedBook() {
            return givenBook;
        }
    }

    public static void registerAttachments(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
