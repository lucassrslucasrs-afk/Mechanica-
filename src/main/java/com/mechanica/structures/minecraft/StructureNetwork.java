package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.minecraft.LinkedShaftBlockEntity;
import com.mechanica.industrial.minecraft.ShaftParts;
import com.mechanica.network.PacketGuard;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.registry.Ids;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.DataParts;
import com.mechanica.structures.sync.PartMotions;
import com.mechanica.structures.sync.StructureReplica;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import io.netty.handler.codec.DecoderException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pacotes das estruturas. O cliente nunca informa estado: so pede para sentar e diz que teclas o piloto aperta. */
public final class StructureNetwork {
    private static final double FUEL_REACH = 8.0;
    private static final String VERSION = "19";
    /** Limite de memoria ao ler o NBT recebido. */
    private static final long MAX_NBT_BYTES = 64L * 1024 * 1024;

    /** Uma parte dos blocos da estrutura, enviada quando o jogador passa a ve-la. */
    public record DataPayload(int entityId, DataParts.Part part) implements CustomPacketPayload {
        public static final Type<DataPayload> TYPE = new Type<>(Ids.id("structure_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DataPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeVarInt(p.part.index());
                    buf.writeVarInt(p.part.total());
                    buf.writeByteArray(p.part.bytes());
                },
                buf -> new DataPayload(buf.readVarInt(),
                        new DataParts.Part(buf.readVarInt(), buf.readVarInt(), buf.readByteArray(DataParts.PART_BYTES))));

        @Override
        public Type<DataPayload> type() {
            return TYPE;
        }
    }

    /** Pose num tick do servidor. */
    public record PosePayload(int entityId, long tick, double[] values) implements CustomPacketPayload {
        public static final Type<PosePayload> TYPE = new Type<>(Ids.id("structure_pose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PosePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeVarLong(p.tick);
                    for (double v : p.values) {
                        buf.writeDouble(v);
                    }
                },
                buf -> {
                    int id = buf.readVarInt();
                    long tick = buf.readVarLong();
                    double[] v = new double[BodyState.VALUES];
                    for (int i = 0; i < v.length; i++) {
                        v[i] = buf.readDouble();
                    }
                    return new PosePayload(id, tick, v);
                });

        @Override
        public Type<PosePayload> type() {
            return TYPE;
        }
    }

    /** Pedido para sentar. */
    public record SitPayload(int entityId, int seat) implements CustomPacketPayload {
        public static final Type<SitPayload> TYPE = new Type<>(Ids.id("structure_sit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SitPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeVarInt(p.seat);
                },
                buf -> new SitPayload(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<SitPayload> type() {
            return TYPE;
        }
    }

    /** Clique num bloco de um corpo montado: abre um porta-malas ou, com carvao na mao, abastece um motor. */
    public record FuelPayload(int entityId, GridPos engine) implements CustomPacketPayload {
        public static final Type<FuelPayload> TYPE = new Type<>(Ids.id("structure_fuel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FuelPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeInt(p.engine.x());
                    buf.writeInt(p.engine.y());
                    buf.writeInt(p.engine.z());
                },
                buf -> new FuelPayload(buf.readVarInt(), new GridPos(buf.readInt(), buf.readInt(), buf.readInt())));

        @Override
        public Type<FuelPayload> type() {
            return TYPE;
        }
    }

    /** Teclas do piloto. @param toggleEngine liga ou desliga o motor */
    public record KeysPayload(PilotKeys keys, PilotActions actions) implements CustomPacketPayload {
        public static final Type<KeysPayload> TYPE = new Type<>(Ids.id("structure_keys"));
        public static final StreamCodec<RegistryFriendlyByteBuf, KeysPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeByte(p.keys.forward());
                    buf.writeByte(p.keys.side());
                    buf.writeByte(p.keys.vertical());
                    buf.writeByte(p.keys.arms());
                    buf.writeBoolean(p.actions.engine());
                    buf.writeByte(p.actions.shift());
                    buf.writeBoolean(p.actions.clutch());
                    buf.writeBoolean(p.actions.lights());
                    buf.writeBoolean(p.actions.horn());
                    buf.writeBoolean(p.actions.gear());
                    buf.writeBoolean(p.actions.flaps());
                    buf.writeBoolean(p.actions.autopilot());
                    buf.writeBoolean(p.actions.ride());
                    buf.writeBoolean(p.actions.lock());
                    buf.writeBoolean(p.actions.park());
                    buf.writeBoolean(p.actions.dump());
                },
                buf -> new KeysPayload(new PilotKeys(buf.readByte(), buf.readByte(), buf.readByte(), buf.readUnsignedByte()),
                        new PilotActions(buf.readBoolean(), buf.readByte(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean())));

        @Override
        public Type<KeysPayload> type() {
            return TYPE;
        }
    }

    /** Painel, enviado a quem esta sentado. */
    public record PanelPayload(int entityId, long flags, float[] values) implements CustomPacketPayload {
        public static final Type<PanelPayload> TYPE = new Type<>(Ids.id("structure_panel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PanelPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeVarLong(p.flags);
                    for (float v : p.values) {
                        buf.writeFloat(v);
                    }
                },
                buf -> {
                    int id = buf.readVarInt();
                    long flags = buf.readVarLong();
                    float[] v = new float[Instruments.VALUES];
                    for (int i = 0; i < v.length; i++) {
                        v[i] = buf.readFloat();
                    }
                    return new PanelPayload(id, flags, v);
                });

        @Override
        public Type<PanelPayload> type() {
            return TYPE;
        }
    }

    /** Movimento das pecas; ver {@link PartMotions}. */
    public record MotionsPayload(int entityId, float[] values) implements CustomPacketPayload {
        public static final Type<MotionsPayload> TYPE = new Type<>(Ids.id("structure_motions"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MotionsPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeVarInt(p.values.length);
                    for (float v : p.values) {
                        buf.writeFloat(v);
                    }
                },
                buf -> {
                    int id = buf.readVarInt();
                    int count = buf.readVarInt();
                    if (count < 0 || count > PartMotions.MAX_PARTS) {
                        throw new DecoderException("Pecas demais: " + count);
                    }
                    float[] v = new float[count];
                    for (int i = 0; i < count; i++) {
                        v[i] = buf.readFloat();
                    }
                    return new MotionsPayload(id, v);
                });

        @Override
        public Type<MotionsPayload> type() {
            return TYPE;
        }
    }

    /** Blocos que mudaram de aparencia com o veiculo montado, como as luzes das baterias. @param changed posicao e numero do estado novo */
    public record BlocksPayload(int entityId, Map<GridPos, Integer> changed) implements CustomPacketPayload {
        public static final Type<BlocksPayload> TYPE = new Type<>(Ids.id("structure_blocks"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BlocksPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeMap(p.changed, (b, pos) -> {
                        b.writeInt(pos.x());
                        b.writeInt(pos.y());
                        b.writeInt(pos.z());
                    }, (b, state) -> b.writeVarInt(state));
                },
                buf -> new BlocksPayload(buf.readVarInt(), buf.readMap(b -> new GridPos(b.readInt(), b.readInt(), b.readInt()), b -> b.readVarInt())));

        @Override
        public Type<BlocksPayload> type() {
            return TYPE;
        }
    }

    /** O que a mao faz com um corpo solto. */
    public enum HandAction { GRAB, RELEASE, SHOVE }

    /** Mao vazia num corpo solto. O servidor refaz a mira: daqui so vem qual corpo. */
    public record HandPayload(int entityId, HandAction action) implements CustomPacketPayload {
        public static final Type<HandPayload> TYPE = new Type<>(Ids.id("structure_hand"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HandPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeEnum(p.action);
                },
                buf -> new HandPayload(buf.readVarInt(), buf.readEnum(HandAction.class)));

        @Override
        public Type<HandPayload> type() {
            return TYPE;
        }
    }

    /** O piloto quer desmontar o veiculo onde ele esta. */
    public record DockPayload() implements CustomPacketPayload {
        public static final Type<DockPayload> TYPE = new Type<>(Ids.id("structure_dock"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DockPayload> CODEC = StreamCodec.unit(new DockPayload());

        @Override
        public Type<DockPayload> type() {
            return TYPE;
        }
    }

    /** Partes recebidas por entidade; so usado na thread do cliente. */
    private static final Map<StructureEntity, DataParts> INCOMING = new WeakHashMap<>();

    private StructureNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(DataPayload.TYPE, DataPayload.CODEC, StructureNetwork::receiveData)
                .playToClient(PosePayload.TYPE, PosePayload.CODEC, StructureNetwork::receivePose)
                .playToClient(PanelPayload.TYPE, PanelPayload.CODEC, StructureNetwork::receivePanel)
                .playToClient(MotionsPayload.TYPE, MotionsPayload.CODEC, StructureNetwork::receiveMotions)
                .playToClient(BlocksPayload.TYPE, BlocksPayload.CODEC, StructureNetwork::receiveBlocks)
                .playToServer(HandPayload.TYPE, HandPayload.CODEC, StructureNetwork::receiveHand)
                .playToServer(DockPayload.TYPE, DockPayload.CODEC, StructureNetwork::receiveDock)
                .playToServer(SitPayload.TYPE, SitPayload.CODEC, StructureNetwork::receiveSit)
                .playToServer(FuelPayload.TYPE, FuelPayload.CODEC, StructureNetwork::receiveFuel)
                .playToServer(KeysPayload.TYPE, KeysPayload.CODEC, StructureNetwork::receiveKeys);
    }

    // ---------- servidor ----------

    static void sendPose(StructureEntity entity, long tick, BodyState state) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, new PosePayload(entity.getId(), tick, state.toArray()));
    }

    static void sendPanel(StructureEntity entity, Instruments i) {
        for (Entity e : entity.getPassengers()) {
            if (e instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new PanelPayload(entity.getId(), i.flags(), i.values()));
            }
        }
    }

    static void sendMotions(StructureEntity entity, float[] values) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, new MotionsPayload(entity.getId(), values));
    }

    static void sendBlocks(StructureEntity entity, AssembledStructure<BlockSnapshot> structure, List<GridPos> changed) {
        Map<GridPos, Integer> states = new HashMap<>();
        changed.forEach(p -> states.put(p, Block.getId(structure.parts().get(p).block().state())));
        PacketDistributor.sendToPlayersTrackingEntity(entity, new BlocksPayload(entity.getId(), states));
    }

    private static void receiveDock(DockPayload p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player) && player.getVehicle() instanceof StructureEntity entity
                && entity.pilot() == player) {
            player.displayClientMessage(VehicleAssembly.disassemble(StructureManager.get(player.serverLevel()), entity.structureId(), player, player), true);
        }
    }

    private static void receiveHand(HandPayload p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        Hands hands = StructureManager.get(player.serverLevel()).hands();
        if (p.action == HandAction.RELEASE) {
            hands.release(player);
        } else if (PacketGuard.allowRequest(player) && entity(p.entityId, context) instanceof StructureEntity entity) {
            hands.touch(player, entity.structureId(), p.action == HandAction.GRAB); // confere alcance e mao
        }
    }

    private static void receiveSit(SitPayload p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowRequest(player)) {
            return;
        }
        StructureEntity entity = entity(p.entityId, context);
        if (entity != null && p.seat == entity.cabin().pilot() && !StructureAccess.mayPilot(player, StructureManager.get(player.serverLevel()).record(entity.structureId()).orElse(null))) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.not_yours"), true);
        } else if (entity != null) {
            entity.sit(player, p.seat); // confere alcance e se esta livre
        }
    }

    private static void receiveFuel(FuelPayload p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !PacketGuard.allowRequest(player)
                || !(entity(p.entityId, context) instanceof StructureEntity entity)) {
            return;
        }
        StructureManager manager = StructureManager.get(player.serverLevel());
        StructureRecord<BlockSnapshot> record = manager.record(entity.structureId()).orElse(null);
        if (record == null || !record.structure().parts().containsKey(p.engine) || !near(player, manager.where(entity.structureId(), p.engine))) {
            return;
        }
        if (!StructureAccess.allowed(player, record, p.engine)) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.not_yours"), true);
            return;
        }
        if (manager.tetherClick(entity.structureId(), p.engine, player) || manager.passHatch(entity.structureId(), p.engine, player) || manager.openTrunk(entity.structureId(), p.engine, player)) {
            return;
        }
        Component answer = manager.refuel(entity.structureId(), p.engine, player.getMainHandItem(), player);
        if (answer != null) {
            player.swing(InteractionHand.MAIN_HAND, true);
            player.displayClientMessage(answer, true);
        }
    }

    /** Se o bloco esta ao alcance da mao, com a mesma folga que o jogo da. */
    private static boolean near(ServerPlayer player, org.joml.Vector3d at) {
        return at != null && player.getEyePosition().distanceTo(new Vec3(at.x, at.y, at.z)) <= FUEL_REACH;
    }

    private static void receiveKeys(KeysPayload p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowKeys(player) && player.getVehicle() instanceof StructureEntity entity
                && entity.pilot() == player) {
            StructureManager.get(player.serverLevel()).control(entity.structureId(), p.keys, p.actions);
        }
    }

    /** Envia blocos (sem inventarios) e a pose atual a quem comecou a ver a estrutura. */
    static void sendAll(ServerPlayer player, StructureEntity entity, StructureRecord<BlockSnapshot> record) {
        TreeMap<GridPos, AssembledStructure.Part<BlockSnapshot>> visual = new TreeMap<>();
        record.structure().parts().forEach((pos, part) -> { // so mandam dados as polias e cardas, para onde vai a ligacao, e as rodas, que freio tem
            CompoundTag data = LinkedShaftBlockEntity.links(part.block().state()) ? part.block().data() : part.block().state().getBlock() instanceof WheelBlock ? VehiclePartBlockEntity.visible(part.block().data()) : null;
            visual.put(pos, new AssembledStructure.Part<>(part.traits(), new BlockSnapshot(part.block().state(), data)));
        });
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(StructureNbt.save(new AssembledStructure<>(record.structure().id(), visual, record.structure().bonds())), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao preparar os dados da estrutura", e);
        }
        PacketDistributor.sendToPlayer(player, new PosePayload(entity.getId(), StructureManager.get(player.serverLevel()).steps(), record.state().toArray()));
        for (DataParts.Part part : DataParts.split(bytes.toByteArray())) {
            PacketDistributor.sendToPlayer(player, new DataPayload(entity.getId(), part));
        }
    }

    // ---------- cliente ----------

    private static StructureEntity entity(int id, IPayloadContext context) {
        return context.player().level().getEntity(id) instanceof StructureEntity s ? s : null;
    }

    private static void receivePose(PosePayload p, IPayloadContext context) {
        StructureEntity entity = entity(p.entityId, context);
        if (entity == null) {
            return;
        }
        try {
            entity.receivePose(p.tick, BodyState.fromStored(p.values));
        } catch (DataCorruptionException e) {
            Mechanica.LOGGER.warn("[mechanica] Pose de estrutura invalida ignorada", e);
        }
    }

    private static void receiveMotions(MotionsPayload p, IPayloadContext context) {
        StructureEntity entity = entity(p.entityId, context);
        if (entity != null && entity.motions() != null) {
            entity.motions().receive(p.values);
        }
    }

    /** Suspensao da roda em que a esteira desta continua, ou -1. */
    private static int beside(GridPos pos, BlockState state, boolean right, Map<GridPos, Integer> springs) {
        if (!(state.getBlock() instanceof TrackBlock) || !state.getValue(right ? TrackBlock.RIGHT : TrackBlock.LEFT)) {
            return -1;
        }
        Direction side = right ? state.getValue(TrackBlock.FACING).getClockWise() : state.getValue(TrackBlock.FACING).getCounterClockWise();
        return springs.getOrDefault(new GridPos(pos.x() + side.getStepX(), pos.y(), pos.z() + side.getStepZ()), -1);
    }

    private static void receiveBlocks(BlocksPayload p, IPayloadContext context) {
        StructureEntity entity = entity(p.entityId, context);
        if (entity != null) {
            entity.setVisibleBlocks(entity.visibleBlocks().stream().map(b -> {
                Integer id = p.changed.get(b.pos());
                return id == null ? b : new StructureEntity.VisibleBlock(b.pos(), Block.stateById(id), b.part(), b.turn(), b.spring(), b.covered(), b.brakes(), b.left(), b.right());
            }).toList(), entity.motions());
        }
    }

    private static void receivePanel(PanelPayload p, IPayloadContext context) {
        StructureEntity entity = entity(p.entityId, context);
        if (entity == null) {
            return;
        }
        try {
            entity.setInstruments(Instruments.read(p.flags, p.values));
        } catch (IllegalArgumentException e) {
            Mechanica.LOGGER.warn("[mechanica] Painel invalido ignorado", e);
        }
    }

    private static void receiveData(DataPayload p, IPayloadContext context) {
        StructureEntity entity = entity(p.entityId, context);
        if (entity == null) {
            return;
        }
        try {
            byte[] data = INCOMING.computeIfAbsent(entity, e -> new DataParts()).accept(p.part);
            if (data == null) {
                return;
            }
            INCOMING.remove(entity);
            AssembledStructure<BlockSnapshot> s = StructureNbt.load(
                    NbtIo.readCompressed(new ByteArrayInputStream(data), NbtAccounter.create(MAX_NBT_BYTES)),
                    entity.level().holderLookup(Registries.BLOCK));
            BodyShape shape = LevelTerrainView.shapeOf(s);
            entity.setStructureId(s.id());
            VehicleMotions motions = new VehicleMotions(s, VehicleBlocks.partsOf(s));
            entity.setVisibleBlocks(visible(s, motions), motions.client());
            entity.setBelts(belts(s, motions));
            entity.setEngines(engines(s, motions), motions.effort());
            entity.setCabin(VehicleBlocks.cabinOf(s));
            entity.setCores(VehicleBlocks.coresOf(s));
            entity.setHold(Hulls.of(s, null).dry());
            Limbs limbs = entity.held() ? null : VehicleLimbs.of(s, VehicleBlocks.partsOf(s), entity.cabin());
            if (limbs != null) {
                Map<GridPos, Integer> turns = motions.turns();
                entity.setJoints(limbs.joints().stream().mapToInt(j -> turns.get(j.blocks().get(0))).toArray(), VehicleLimbs.of(s, VehicleBlocks.partsOf(s), entity.cabin()));
            }
            entity.setReplica(new StructureReplica(shape, StructureBody.massOf(s), BodyState.atRest(
                    new org.joml.Vector3d(entity.getX(), entity.getY(), entity.getZ())), limbs, limbs == null ? List.of() : VehicleLimbs.shapes(s, limbs)));
        } catch (DataCorruptionException | IOException | RuntimeException e) {
            Mechanica.LOGGER.error("[mechanica] Dados de estrutura invalidos ignorados", e);
        }
    }

    private static List<StructureEntity.EngineSpot> engines(AssembledStructure<BlockSnapshot> s, VehicleMotions motions) {
        List<StructureEntity.EngineSpot> out = new ArrayList<>();
        Map<GridPos, Integer> spins = motions.spins();
        s.parts().forEach((pos, part) -> {
            EngineSize size = VehicleBlocks.engine(part.block());
            if (size != null) {
                out.add(new StructureEntity.EngineSpot(pos, size, front(part.block().state()), spins.getOrDefault(pos, -1)));
            }
        });
        return out;
    }

    private static Direction front(BlockState state) {
        return state.getValue(state.hasProperty(BlockStateProperties.FACING) ? BlockStateProperties.FACING : BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Cada correia ou barra uma vez, a partir da ponta de posicao menor. */
    private static List<StructureEntity.VisibleBelt> belts(AssembledStructure<BlockSnapshot> s, VehicleMotions motions) {
        List<StructureEntity.VisibleBelt> out = new ArrayList<>();
        Map<GridPos, Integer> spins = motions.spins();
        s.parts().forEach((pos, part) -> {
            GridPos to = ShaftParts.belted(part.block().state(), part.block().data(), pos);
            AssembledStructure.Part<BlockSnapshot> other = to == null ? null : s.parts().get(to);
            if (other != null && pos.compareTo(to) < 0 && pos.equals(ShaftParts.belted(other.block().state(), other.block().data(), to))) {
                out.add(new StructureEntity.VisibleBelt(pos, to, ShaftParts.beltKind(part.block().data()), part.block().state(), other.block().state(), spins.getOrDefault(pos, -1)));
            }
        });
        return out;
    }

    /** As pecas de um motor montado bloco a bloco giram junto com o controlador dele, que e o que esta na transmissao. */
    private static Map<GridPos, Integer> withEngineParts(AssembledStructure<BlockSnapshot> s, Map<GridPos, Integer> spins) {
        Map<GridPos, Integer> out = new java.util.HashMap<>(spins);
        s.parts().forEach((pos, part) -> {
            Integer spin = spins.get(pos);
            if (spin == null || !(part.block().state().getBlock() instanceof BuiltVehicleEngine)) {
                return;
            }
            java.util.ArrayDeque<GridPos> open = new java.util.ArrayDeque<>(List.of(pos));
            java.util.Set<GridPos> seen = new java.util.HashSet<>(List.of(pos));
            while (!open.isEmpty() && seen.size() < 400) {
                GridPos p = open.poll();
                for (Direction d : Direction.values()) {
                    GridPos next = new GridPos(p.x() + d.getStepX(), p.y() + d.getStepY(), p.z() + d.getStepZ());
                    AssembledStructure.Part<BlockSnapshot> n = s.parts().get(next);
                    if (n != null && seen.add(next) && com.mechanica.industrial.minecraft.EngineParts.isPart(n.block().state().getBlock())) {
                        out.putIfAbsent(next, spin);
                        open.add(next);
                    }
                }
            }
        });
        return out;
    }

    /** Blocos com pelo menos um lado a mostra. */
    private static List<StructureEntity.VisibleBlock> visible(AssembledStructure<BlockSnapshot> s, VehicleMotions motions) {
        Map<GridPos, Integer> spins = withEngineParts(s, motions.spins());
        Map<GridPos, Integer> turns = motions.turns();
        Map<GridPos, Integer> springs = motions.springs();
        List<StructureEntity.VisibleBlock> out = new ArrayList<>();
        s.parts().forEach((pos, part) -> {
            boolean open = false;
            int covered = 0;
            for (Direction side : Direction.values()) {
                AssembledStructure.Part<BlockSnapshot> next = s.parts().get(new GridPos(pos.x() + side.getStepX(), pos.y() + side.getStepY(), pos.z() + side.getStepZ()));
                BlockState state = next == null ? null : next.block().state();
                open |= state == null || !state.canOcclude();
                if (state != null && (state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || part.block().state().skipRendering(state, side))) {
                    covered |= 1 << side.ordinal();
                }
            }
            if (open) {
                out.add(new StructureEntity.VisibleBlock(pos, part.block().state(), spins.getOrDefault(pos, -1), turns.getOrDefault(pos, -1), springs.getOrDefault(pos, -1), covered, VehiclePartBlockEntity.brakes(part.block().data()), beside(pos, part.block().state(), false, springs), beside(pos, part.block().state(), true, springs)));
            }
        });
        return out;
    }
}
