package com.mechanica.structures.minecraft;

import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pacotes da oficina. O cliente so pede; o servidor le o mundo de novo a cada pedido. */
public final class WorkshopNetwork {
    private static final String VERSION = "1";
    /** Letras no nome de um projeto. */
    public static final int NAME_LENGTH = 32;
    public static final UUID NONE = new UUID(0L, 0L);

    public enum Action {
        /** Mostra um projeto, ou o veiculo se for {@link #NONE}. */
        SHOW,
        SAVE,
        DELETE,
        BUILD,
        /** Usa o item de um espaco do inventario numa peca. */
        FIT,
        /** Tira o que esta encaixado numa peca ou, sem nada, a propria peca. */
        REMOVE
    }

    public record View(BlockPos pos, WorkshopView content) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("workshop"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    p.content.write(buf);
                },
                buf -> new View(buf.readBlockPos(), WorkshopView.read(buf)));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /**
     * @param project so em SHOW, DELETE e BUILD
     * @param part peca, contada a partir do painel, em FIT e REMOVE
     * @param slot espaco do inventario, em FIT
     * @param name em SAVE
     */
    public record Request(BlockPos pos, Action action, UUID project, BlockPos part, int slot, String name) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Ids.id("workshop_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeEnum(p.action);
                    buf.writeUUID(p.project);
                    buf.writeBlockPos(p.part);
                    buf.writeVarInt(p.slot);
                    buf.writeUtf(p.name, NAME_LENGTH);
                },
                buf -> new Request(buf.readBlockPos(), buf.readEnum(Action.class), buf.readUUID(), buf.readBlockPos(), buf.readVarInt(), buf.readUtf(NAME_LENGTH)));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente: servidores nao tem telas. */
    private static Consumer<View> screen = v -> { };

    private WorkshopNetwork() {}

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view))
                .playToServer(Request.TYPE, Request.CODEC, WorkshopNetwork::receive);
    }

    static void send(ServerPlayer player, BlockPos pos, WorkshopView view) {
        PacketDistributor.sendToPlayer(player, new View(pos, view));
    }

    private static void receive(Request p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player) && player.canInteractWithBlock(p.pos, 1.0)
                && player.level().getBlockState(p.pos).getBlock() instanceof WorkshopBlock) {
            send(player, p.pos, new Workshop(player.serverLevel(), p.pos, player).answer(p));
        }
    }
}
