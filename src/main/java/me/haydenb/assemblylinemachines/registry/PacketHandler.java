package me.haydenb.assemblylinemachines.registry;

import java.util.*;
import java.util.function.BiConsumer;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.block.energy.BlockBatteryCell.TEBatteryCell;
import me.haydenb.assemblylinemachines.block.helpers.MachineBuilder.MachineBlockEntityBuilder.IMachineDataBridge;
import me.haydenb.assemblylinemachines.block.machines.*;
import me.haydenb.assemblylinemachines.block.machines.BlockOmnivoid.TEOmnivoid;
import me.haydenb.assemblylinemachines.block.pipes.PipeConnectorTileEntity;
import me.haydenb.assemblylinemachines.item.ItemSpores;
import me.haydenb.assemblylinemachines.world.CapabilityBooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = AssemblyLineMachines.MODID, bus = EventBusSubscriber.Bus.MOD)
public class PacketHandler {

    public static final HashMap<String, BiConsumer<PacketData, Level>> PACKET_TARGETS = new HashMap<>();

    static {
        //CLIENT -> SERVER
        PACKET_TARGETS.put("item_pipe_gui", (pd, world) -> PipeConnectorTileEntity.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("battery_cell_gui", (pd, world) -> TEBatteryCell.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("autocrafting_gui", (pd, world) -> BlockAutocraftingTable.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("refinery_gui", (pd, world) -> BlockRefinery.dumpFluid(pd, world));
        PACKET_TARGETS.put("fluid_router_gui", (pd, world) -> BlockFluidRouter.setFilter(pd, world));
        PACKET_TARGETS.put("interactor_gui", (pd, world) -> BlockInteractor.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("exp_mill_gui", (pd, world) -> BlockExperienceMill.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("quarry_gui", (pd, world) -> BlockQuarry.updateDataFromPacket(pd, world));
        PACKET_TARGETS.put("quantum_link_gui", (pd, world) -> BlockQuantumLink.receiveFromServer(pd, world));
        PACKET_TARGETS.put("machine_builder_gui", (pd, world) -> ((IMachineDataBridge) world.getBlockEntity(pd.get("pos", BlockPos.class))).receiveButtonPacket(pd));
        PACKET_TARGETS.put("omnivoid_gui", (pd, world) -> ((TEOmnivoid) world.getBlockEntity(pd.get("location", BlockPos.class))).toggleSettings(pd.get("settingtoggle", Integer.class)));
        PACKET_TARGETS.put("request_book", (pd, world) -> CapabilityBooks.guideBookServerRequestHandler(pd.get("uuid", UUID.class)));
        //SERVER -> CLIENT
        PACKET_TARGETS.put("vacuum_hopper_particles", (pd, world) -> BlockVacuumHopper.spawnTeleparticles(pd));
        PACKET_TARGETS.put("experience_hopper_particles", (pd, world) -> BlockExperienceHopper.spawnTeleparticles(pd));
        PACKET_TARGETS.put("spores_growth", (pd, world) -> ItemSpores.spawnGrowParticles(pd));
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(AssemblyLineMachines.MODID)
            .playBidirectional(PacketData.TYPE, PacketData.STREAM_CODEC, PacketHandler::handlePacket);
    }

    private static void handlePacket(PacketData pd, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var cons = PACKET_TARGETS.get(pd.title);
            if (cons != null) {
                Level level = ctx.player() != null ? ctx.player().level() : null;
                cons.accept(pd, level);
            }
        });
    }

    public static class PacketData implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<PacketData> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(AssemblyLineMachines.MODID, "primary"));

        public static final StreamCodec<RegistryFriendlyByteBuf, PacketData> STREAM_CODEC =
            StreamCodec.of(PacketData::encode, PacketData::decode);

        private final Map<String, Object> map;

        private final String title;

        public PacketData(String title) {
            this(title, new HashMap<>());
        }

        private PacketData(String title, Map<String, Object> map) {
            this.map = map;
            this.title = title;
        }

        private static void encode(RegistryFriendlyByteBuf buf, PacketData pd) {
            buf.writeUtf(pd.title);
            buf.writeMap(pd.map, (b, key) -> b.writeUtf(key), (b, val) -> {
                if (val instanceof String string) {
                    b.writeUtf("String");
                    b.writeUtf(string);
                } else if (val instanceof Integer integer) {
                    b.writeUtf("Integer");
                    b.writeInt(integer);
                } else if (val instanceof Boolean bool) {
                    b.writeUtf("Boolean");
                    b.writeBoolean(bool);
                } else if (val instanceof BlockPos pos) {
                    b.writeUtf("BlockPos");
                    b.writeBlockPos(pos);
                } else if (val instanceof Double d) {
                    b.writeUtf("Double");
                    b.writeDouble(d);
                } else if (val instanceof UUID uuid) {
                    b.writeUtf("UUID");
                    b.writeUUID(uuid);
                } else if (val instanceof byte[] byteArray) {
                    b.writeUtf("ByteArray");
                    b.writeByteArray(byteArray);
                } else
                    throw new IllegalArgumentException("Illegal member in PacketData.");
            });
        }

        private static PacketData decode(RegistryFriendlyByteBuf buf) {
            return new PacketData(buf.readUtf(), buf.readMap(b -> b.readUtf(), b -> {
                return switch (b.readUtf()) {
                    case "String" -> b.readUtf();
                    case "Integer" -> b.readInt();
                    case "Boolean" -> b.readBoolean();
                    case "BlockPos" -> b.readBlockPos();
                    case "Double" -> b.readDouble();
                    case "UUID" -> b.readUUID();
                    case "ByteArray" -> b.readByteArray();
                    default -> throw new IllegalArgumentException("Unexpected result from packet.");
                };
            }));
        }

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void writeString(String key, String value) { map.put(key, value); }
        public void writeInteger(String key, Integer value) { map.put(key, value); }
        public void writeBoolean(String key, Boolean value) { map.put(key, value); }
        public void writeBlockPos(String key, BlockPos value) { map.put(key, value); }
        public void writeDouble(String key, Double value) { map.put(key, value); }
        public void writeUUID(String key, UUID value) { map.put(key, value); }
        public void writeByteArray(String key, byte[] value) { map.put(key, value); }

        public <T> T get(String key, Class<T> clazz) {
            return clazz.cast(map.get(key));
        }

        public String getCategory() {
            return this.title;
        }
    }
}
