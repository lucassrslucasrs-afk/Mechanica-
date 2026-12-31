package com.mechanica.industrial.minecraft;

import com.mechanica.registry.Ids;
import com.mechanica.network.PacketGuard;
import com.mechanica.world.access.AccessControl;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Pacotes do painel industrial: o cliente pede e manda comandos; o servidor responde com o estado do motor. */
public final class IndustrialPanelNetwork {
    private static final String VERSION = "1";
    private static final double REACH = 8.0;

    public record Request(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Ids.id("industrial_panel_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((buf, p) -> buf.writeBlockPos(p.pos), buf -> new Request(buf.readBlockPos()));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Order(BlockPos pos, IndustrialController.Command command, double value) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(Ids.id("industrial_panel_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeByte(p.command.ordinal());
            buf.writeDouble(p.value);
        }, buf -> new Order(buf.readBlockPos(), IndustrialController.Command.values()[Math.clamp(buf.readByte(), 0, IndustrialController.Command.values().length - 1)],
                buf.readDouble()));

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    public record View(BlockPos pos, boolean open, PanelView content) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("industrial_panel_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeBoolean(p.open);
            p.content.write(buf);
        }, buf -> new View(buf.readBlockPos(), buf.readBoolean(), PanelView.read(buf)));

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** Preenchido pelo cliente. */
    private static Consumer<View> screen = v -> { };

    private IndustrialPanelNetwork() {}

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar(VERSION);
        r.playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view));
        r.playToServer(Request.TYPE, Request.CODEC, IndustrialPanelNetwork::receive);
        r.playToServer(Order.TYPE, Order.CODEC, IndustrialPanelNetwork::order);
    }

    static void open(ServerPlayer player, BlockPos pos, IndustrialController controller) {
        PacketDistributor.sendToPlayer(player, new View(pos, true, controller.panel()));
    }

    private static IndustrialController near(ServerPlayer player, BlockPos pos) {
        return player.distanceToSqr(pos.getCenter()) <= REACH * REACH && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof IndustrialController c
                ? c : null;
    }

    private static void receive(Request p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player) && AccessControl.canWatch(player, p.pos)) {
            IndustrialController c = near(player, p.pos);
            if (c != null) {
                PacketDistributor.sendToPlayer(player, new View(p.pos, false, c.panel()));
            }
        }
    }

    private static void order(Order p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowRequest(player) || !AccessControl.canWatch(player, p.pos) || !Double.isFinite(p.value)) {
            return;
        }
        IndustrialController c = near(player, p.pos);
        if (c == null) {
            return;
        }
        if (p.command == IndustrialController.Command.SERVICE) {
            if (!player.getAbilities().instabuild) {
                int slot = player.getInventory().findSlotMatchingItem(Items.IRON_INGOT.getDefaultInstance());
                if (slot < 0) {
                    player.displayClientMessage(Component.translatable("panel.mechanica.need_iron"), true);
                    return;
                }
                player.getInventory().removeItem(slot, 1);
            }
        }
        c.command(p.command, Math.clamp(p.value, 0.0, 3.0));
        PacketDistributor.sendToPlayer(player, new View(p.pos, false, c.panel()));
    }
}
