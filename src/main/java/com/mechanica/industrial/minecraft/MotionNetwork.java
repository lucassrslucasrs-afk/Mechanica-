package com.mechanica.industrial.minecraft;

import com.mechanica.registry.Ids;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Pacote com o giro das maquinas. So vai do servidor para o cliente. */
public final class MotionNetwork {
    private static final String VERSION = "1";

    /** Angulos no instante do pacote (rad; m nos transportadores) e rotacoes, do eixo e da ferramenta. */
    public record Item(BlockPos pos, double shaftAngle, double shaftRate, double workAngle, double workRate) {}

    /** @param tick instante do servidor */
    public record Update(long tick, List<Item> items) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(Ids.id("motion"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.of(Update::write, Update::read);

        private static void write(RegistryFriendlyByteBuf buf, Update p) {
            buf.writeLong(p.tick);
            buf.writeVarInt(p.items.size());
            for (Item i : p.items) {
                buf.writeBlockPos(i.pos);
                buf.writeDouble(i.shaftAngle);
                buf.writeDouble(i.shaftRate);
                buf.writeDouble(i.workAngle);
                buf.writeDouble(i.workRate);
            }
        }

        private static Update read(RegistryFriendlyByteBuf buf) {
            long tick = buf.readLong();
            int count = buf.readVarInt();
            List<Item> items = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                items.add(new Item(buf.readBlockPos(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
            }
            return new Update(tick, items);
        }

        @Override
        public Type<Update> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente: este pacote tambem e carregado em servidores, que nao desenham. */
    private static Consumer<Update> viewer = u -> { };

    private MotionNetwork() {}

    public static void setViewer(Consumer<Update> receiver) {
        viewer = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToClient(Update.TYPE, Update.CODEC, (update, context) -> viewer.accept(update));
    }
}
