package com.mechanica.structures.minecraft;

import com.mechanica.registry.Ids;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Manda aos jogadores de um mundo os cabos, barras e molas para desenhar. */
public final class TetherNetwork {
    private static final String VERSION = "1";

    /** Uma ponta como o cliente a acha: a entidade do veiculo (ou -1 no mundo) e o bloco. */
    public record ShownEnd(int entity, GridPos pos) {}

    public record Shown(TetherKind kind, ShownEnd a, ShownEnd b, float length) {}

    public record TethersPayload(List<Shown> tethers) implements CustomPacketPayload {
        public static final Type<TethersPayload> TYPE = new Type<>(Ids.id("tethers"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TethersPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.tethers.size());
                    for (Shown s : p.tethers) {
                        buf.writeByte(s.kind.ordinal());
                        end(buf, s.a);
                        end(buf, s.b);
                        buf.writeFloat(s.length);
                    }
                },
                buf -> {
                    int n = Math.min(buf.readVarInt(), 4096);
                    List<Shown> list = new ArrayList<>(n);
                    TetherKind[] kinds = TetherKind.values();
                    for (int i = 0; i < n; i++) {
                        TetherKind kind = kinds[Math.floorMod(buf.readByte(), kinds.length)];
                        list.add(new Shown(kind, end(buf), end(buf), buf.readFloat()));
                    }
                    return new TethersPayload(list);
                });

        private static void end(RegistryFriendlyByteBuf buf, ShownEnd e) {
            buf.writeVarInt(e.entity + 1);
            buf.writeVarInt(e.pos.x());
            buf.writeVarInt(e.pos.y());
            buf.writeVarInt(e.pos.z());
        }

        private static ShownEnd end(RegistryFriendlyByteBuf buf) {
            return new ShownEnd(buf.readVarInt() - 1, new GridPos(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }

        @Override
        public Type<TethersPayload> type() {
            return TYPE;
        }
    }

    private static volatile List<Shown> shown = List.of();

    private TetherNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToClient(TethersPayload.TYPE, TethersPayload.CODEC, (p, context) -> shown = List.copyOf(p.tethers));
    }

    /** Cliente: o que desenhar. */
    public static List<Shown> shown() {
        return shown;
    }

    /** Servidor: manda a lista a todos do mundo. */
    static void send(ServerLevel level, List<Tether> tethers, java.util.function.Function<java.util.UUID, Integer> entityOf) {
        List<Shown> list = new ArrayList<>();
        for (Tether t : tethers) {
            ShownEnd a = shown(t.a(), entityOf);
            ShownEnd b = shown(t.b(), entityOf);
            if (a != null && b != null) {
                list.add(new Shown(t.kind(), a, b, (float) t.length()));
            }
        }
        TethersPayload payload = new TethersPayload(list);
        for (net.minecraft.server.level.ServerPlayer p : level.players()) {
            if (p.connection != null && p.connection.hasChannel(TethersPayload.TYPE)) { // jogadores falsos dos testes nao tem o canal
                PacketDistributor.sendToPlayer(p, payload);
            }
        }
    }

    private static ShownEnd shown(Tether.End e, java.util.function.Function<java.util.UUID, Integer> entityOf) {
        if (e.inWorld()) {
            return new ShownEnd(-1, e.pos());
        }
        Integer id = entityOf.apply(e.structure());
        return id == null ? null : new ShownEnd(id, e.pos());
    }
}
