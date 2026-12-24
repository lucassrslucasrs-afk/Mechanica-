package com.mechanica.world.delivery;

import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import java.util.Optional;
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

/** Pacotes do quadro de contratos. O cliente so diz qual pedido quer: o servidor o inventa de novo e confere. */
public final class DeliveryNetwork {
    private static final String VERSION = "1";

    public record View(BlockPos pos, BoardView content) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("contract_board"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    p.content.write(buf);
                },
                buf -> new View(buf.readBlockPos(), BoardView.read(buf)));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** @param accept aceita um pedido oferecido; falso = desiste de um aceito */
    public record Choice(BlockPos pos, UUID contract, boolean accept) implements CustomPacketPayload {
        public static final Type<Choice> TYPE = new Type<>(Ids.id("contract_choice"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Choice> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos);
                    buf.writeUUID(p.contract);
                    buf.writeBoolean(p.accept);
                },
                buf -> new Choice(buf.readBlockPos(), buf.readUUID(), buf.readBoolean()));

        @Override
        public Type<Choice> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente: servidores nao tem telas. */
    private static Consumer<View> screen = v -> { };

    private DeliveryNetwork() {}

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view))
                .playToServer(Choice.TYPE, Choice.CODEC, DeliveryNetwork::receive);
    }

    static void open(ServerPlayer player, ContractBoardBlockEntity board) {
        Ledger ledger = Deliveries.ledger(player);
        PacketDistributor.sendToPlayer(player, new View(board.getBlockPos(),
                new BoardView(ledger.level(), ledger.toNextLevel(), board.offers(player), ledger.active(), Optional.ofNullable(board.lode()))));
    }

    private static void receive(Choice p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowRequest(player) || !player.canInteractWithBlock(p.pos, 1.0)
                || !(player.level().getBlockEntity(p.pos) instanceof ContractBoardBlockEntity board)) {
            return;
        }
        if (p.accept) {
            board.offers(player).stream().filter(c -> c.id().equals(p.contract)).findFirst()
                    .ifPresent(c -> player.displayClientMessage(Deliveries.accept(player, c), true));
        } else {
            player.displayClientMessage(Deliveries.abandon(player, p.contract), true);
        }
        open(player, board);
    }
}
