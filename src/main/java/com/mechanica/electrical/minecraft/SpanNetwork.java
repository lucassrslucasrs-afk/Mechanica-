package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.grid.WireGrid;
import com.mechanica.registry.Ids;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Manda aos jogadores os cabos aereos para desenhar. */
public final class SpanNetwork {
    private static final String VERSION = "1";
    private static final int EVERY = 100;

    public record Shown(BlockPos a, BlockPos b, float meters) {}

    public record SpansPayload(List<Shown> spans) implements CustomPacketPayload {
        public static final Type<SpansPayload> TYPE = new Type<>(Ids.id("spans"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SpansPayload> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.spans.size());
            for (Shown s : p.spans) {
                buf.writeBlockPos(s.a);
                buf.writeBlockPos(s.b);
                buf.writeFloat(s.meters);
            }
        }, buf -> {
            int n = Math.min(buf.readVarInt(), 8192);
            List<Shown> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                list.add(new Shown(buf.readBlockPos(), buf.readBlockPos(), buf.readFloat()));
            }
            return new SpansPayload(list);
        });

        @Override
        public Type<SpansPayload> type() {
            return TYPE;
        }
    }

    private static volatile List<Shown> shown = List.of();
    private static final Map<ServerLevel, Integer> SENT = new WeakHashMap<>();

    private SpanNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToClient(SpansPayload.TYPE, SpansPayload.CODEC, (p, context) -> shown = List.copyOf(p.spans));
    }

    /** Cliente: o que desenhar. */
    public static List<Shown> shown() {
        return shown;
    }

    /** Quando algo muda, e a cada 5 s para quem acabou de entrar. */
    static void send(ServerLevel level) {
        int version = LevelWires.spanVersion(level);
        Integer sent = SENT.get(level);
        if (sent != null && sent == version && level.getGameTime() % EVERY != 0) {
            return;
        }
        Map<WireGrid.Span, Double> spans = LevelWires.spans(level);
        if (spans.isEmpty() && sent != null && sent == version) {
            return;
        }
        SENT.put(level, version);
        List<Shown> list = new ArrayList<>();
        spans.forEach((s, m) -> list.add(new Shown(LevelStructureView.toBlockPos(s.a()), LevelStructureView.toBlockPos(s.b()), m.floatValue())));
        SpansPayload payload = new SpansPayload(list);
        for (ServerPlayer p : level.players()) {
            if (p.connection != null && p.connection.hasChannel(SpansPayload.TYPE)) {
                PacketDistributor.sendToPlayer(p, payload);
            }
        }
    }
}
