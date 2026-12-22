package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.registry.Ids;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.DataParts;
import com.mechanica.structures.sync.StructureReplica;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pacotes das estruturas. So do servidor para o cliente: o cliente nunca informa estado. */
public final class StructureNetwork {
    private static final String VERSION = "1";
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

    /** Partes recebidas por entidade; so usado na thread do cliente. */
    private static final Map<StructureEntity, DataParts> INCOMING = new WeakHashMap<>();

    private StructureNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(DataPayload.TYPE, DataPayload.CODEC, StructureNetwork::receiveData)
                .playToClient(PosePayload.TYPE, PosePayload.CODEC, StructureNetwork::receivePose);
    }

    // ---------- servidor ----------

    static void sendPose(StructureEntity entity, long tick, BodyState state) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, new PosePayload(entity.getId(), tick, state.toArray()));
    }

    /** Envia blocos (sem inventarios) e a pose atual a quem comecou a ver a estrutura. */
    static void sendAll(ServerPlayer player, StructureEntity entity, StructureRecord<BlockSnapshot> record) {
        TreeMap<GridPos, AssembledStructure.Part<BlockSnapshot>> visual = new TreeMap<>();
        record.structure().parts().forEach((pos, part) ->
                visual.put(pos, new AssembledStructure.Part<>(part.traits(), new BlockSnapshot(part.block().state(), null))));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            NbtIo.writeCompressed(StructureNbt.save(new AssembledStructure<>(record.structure().id(), visual, record.structure().bonds())), bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao preparar os dados da estrutura", e);
        }
        PacketDistributor.sendToPlayer(player, new PosePayload(entity.getId(), entity.level().getGameTime(), record.state().toArray()));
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
            entity.setVisibleBlocks(visible(s));
            entity.setReplica(new StructureReplica(shape, StructureBody.massOf(s), BodyState.atRest(
                    new org.joml.Vector3d(entity.getX(), entity.getY(), entity.getZ()))));
        } catch (DataCorruptionException | IOException | RuntimeException e) {
            Mechanica.LOGGER.error("[mechanica] Dados de estrutura invalidos ignorados", e);
        }
    }

    /** Blocos com pelo menos um lado a mostra. */
    private static List<StructureEntity.VisibleBlock> visible(AssembledStructure<BlockSnapshot> s) {
        List<StructureEntity.VisibleBlock> out = new ArrayList<>();
        s.parts().forEach((pos, part) -> {
            for (com.mechanica.api.network.Face face : com.mechanica.api.network.Face.values()) {
                AssembledStructure.Part<BlockSnapshot> next = s.parts().get(pos.relative(face));
                if (next == null || !next.block().state().canOcclude()) {
                    out.add(new StructureEntity.VisibleBlock(pos, part.block().state()));
                    return;
                }
            }
        });
        return out;
    }
}
