package com.mechanica.storage.minecraft;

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

/** Pacotes da mesa de producao, no mesmo esquema do painel: o cliente pede com a tela aberta, o servidor so responde. */
public final class ProductionNetwork {
    private static final String VERSION = "1";

    public record Request(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Ids.id("production_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeBlockPos(p.pos), buf -> new Request(buf.readBlockPos()));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    /** @param open verdadeiro = abrir a tela; falso = atualizar a que esta aberta */
    public record View(BlockPos pos, boolean open, ProductionView content) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("production_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeBoolean(p.open);
                    p.content.write(buf);
                },
                buf -> new View(buf.readBlockPos(), buf.readBoolean(), ProductionView.read(buf)));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente: servidores nao tem telas. */
    private static Consumer<View> screen = v -> { };

    private ProductionNetwork() {}

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view))
                .playToServer(Request.TYPE, Request.CODEC, ProductionNetwork::receive);
    }

    static void open(ServerPlayer player, ProductionDeskBlockEntity desk) {
        PacketDistributor.sendToPlayer(player, new View(desk.getBlockPos(), true, desk.view()));
    }

    private static void receive(Request p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player) && AccessControl.canWatch(player, p.pos)
                && player.level().getBlockEntity(p.pos) instanceof ProductionDeskBlockEntity desk) {
            PacketDistributor.sendToPlayer(player, new View(p.pos, false, desk.view()));
        }
    }
}
