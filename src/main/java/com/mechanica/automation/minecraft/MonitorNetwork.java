package com.mechanica.automation.minecraft;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import com.mechanica.world.access.AccessControl;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pacotes do painel. Com a tela aberta o cliente pede; o servidor so responde, sem guardar quem esta olhando. */
public final class MonitorNetwork {
    private static final String VERSION = "1";
    private static final int NONE = -1;

    /** @param charted grandeza do grafico; nula = a que o servidor escolher */
    public record Request(BlockPos pos, Quantity charted) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Ids.id("monitor_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeByte(p.charted == null ? NONE : p.charted.ordinal());
                },
                buf -> new Request(buf.readBlockPos(), MonitorView.quantity(buf.readByte())));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    /** @param open verdadeiro = abrir a tela; falso = atualizar a que esta aberta */
    public record View(BlockPos pos, boolean open, MonitorView content) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("monitor_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeBoolean(p.open);
                    p.content.write(buf);
                },
                buf -> new View(buf.readBlockPos(), buf.readBoolean(), MonitorView.read(buf)));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente: este pacote tambem e carregado em servidores, que nao tem telas. */
    private static Consumer<View> screen = v -> { };

    private MonitorNetwork() {}

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view))
                .playToServer(Request.TYPE, Request.CODEC, MonitorNetwork::receive);
    }

    static void open(ServerPlayer player, MonitorBlockEntity monitor) {
        PacketDistributor.sendToPlayer(player, new View(monitor.getBlockPos(), true, monitor.view(null)));
    }

    private static void receive(Request p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player) && AccessControl.canWatch(player, p.pos)
                && player.level().getBlockEntity(p.pos) instanceof MonitorBlockEntity monitor) {
            PacketDistributor.sendToPlayer(player, new View(p.pos, false, monitor.view(p.charted)));
        }
    }
}
