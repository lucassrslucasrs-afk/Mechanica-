package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.storage.BatteryPolicy;
import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Pacotes da central de baterias: o cliente pede e manda ordens; o servidor responde com as leituras do banco. */
public final class BatteryBankNetwork {
    private static final String VERSION = "1";
    private static final double REACH = 8.0;

    public record Request(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Ids.id("battery_bank_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((buf, p) -> buf.writeBlockPos(p.pos), buf -> new Request(buf.readBlockPos()));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Order(BlockPos pos, int mode, double reserve) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(Ids.id("battery_bank_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeByte(p.mode);
            buf.writeDouble(p.reserve);
        }, buf -> new Order(buf.readBlockPos(), buf.readByte(), buf.readDouble()));

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    public record View(BlockPos pos, boolean open, BatteryBankBlockEntity.Report report) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Ids.id("battery_bank_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.pos);
            buf.writeBoolean(p.open);
            BatteryBankBlockEntity.Report r = p.report;
            buf.writeVarInt(r.batteries());
            buf.writeDouble(r.storedJoules());
            buf.writeDouble(r.capacityJoules());
            buf.writeDouble(r.watts());
            buf.writeDouble(r.maxChargeWatts());
            buf.writeDouble(r.maxDischargeWatts());
            buf.writeDouble(r.hottestKelvin());
            buf.writeVarInt(r.stopped());
            buf.writeByte(r.policy().mode().ordinal());
            buf.writeDouble(r.policy().reserve());
            buf.writeBoolean(r.redstoneOff());
        }, buf -> {
            BlockPos pos = buf.readBlockPos();
            boolean open = buf.readBoolean();
            BatteryBankBlockEntity.Report r = new BatteryBankBlockEntity.Report(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readVarInt(), new BatteryPolicy(mode(buf.readByte()), buf.readDouble()), buf.readBoolean());
            return new View(pos, open, r);
        });

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    private static Consumer<View> screen = v -> { };

    private BatteryBankNetwork() {}

    static BatteryPolicy.Mode mode(int i) {
        BatteryPolicy.Mode[] all = BatteryPolicy.Mode.values();
        return all[Math.floorMod(i, all.length)];
    }

    public static void setScreen(Consumer<View> receiver) {
        screen = receiver;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar(VERSION);
        r.playToClient(View.TYPE, View.CODEC, (view, context) -> screen.accept(view));
        r.playToServer(Request.TYPE, Request.CODEC, BatteryBankNetwork::receive);
        r.playToServer(Order.TYPE, Order.CODEC, BatteryBankNetwork::order);
    }

    static void open(ServerPlayer player, BlockPos pos, BatteryBankBlockEntity bank) {
        PacketDistributor.sendToPlayer(player, new View(pos, true, bank.reading()));
    }

    private static BatteryBankBlockEntity near(ServerPlayer player, BlockPos pos) {
        return player.distanceToSqr(pos.getCenter()) <= REACH * REACH && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof BatteryBankBlockEntity b ? b : null;
    }

    private static void receive(Request p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && PacketGuard.allowRequest(player)) {
            BatteryBankBlockEntity b = near(player, p.pos);
            if (b != null) {
                PacketDistributor.sendToPlayer(player, new View(p.pos, false, b.reading()));
            }
        }
    }

    private static void order(Order p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowRequest(player) || !Double.isFinite(p.reserve)) {
            return;
        }
        BatteryBankBlockEntity b = near(player, p.pos);
        if (b == null || !com.mechanica.world.access.AccessControl.check(player, b)) {
            return;
        }
        b.setPolicy(new BatteryPolicy(mode(p.mode), p.reserve));
        PacketDistributor.sendToPlayer(player, new View(p.pos, false, b.reading()));
    }
}
