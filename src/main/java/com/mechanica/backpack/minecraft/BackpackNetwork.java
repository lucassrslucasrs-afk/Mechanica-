package com.mechanica.backpack.minecraft;

import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * A propulsao pela rede. O cliente manda so o comando (armada, subir, frente, lado) a cada tick em que esta armada; o servidor
 * decide o empuxo com os recursos dele e manda de volta o empuxo e o estado, que o cliente usa para mover o jogador.
 */
public final class BackpackNetwork {
    private BackpackNetwork() {}

    private static final String VERSION = "1";

    /** Comando do jogador. {@code forward} e {@code strafe} de -1 a 1. */
    public record Input(boolean armed, boolean up, float forward, float strafe) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(Ids.id("backpack_thrust_input"));
        public static final StreamCodec<ByteBuf, Input> CODEC = StreamCodec.of((buf, v) -> {
            buf.writeByte((v.armed ? 1 : 0) | (v.up ? 2 : 0));
            buf.writeFloat(v.forward);
            buf.writeFloat(v.strafe);
        }, buf -> {
            int flags = buf.readByte();
            return new Input((flags & 1) != 0, (flags & 2) != 0, clamp(buf.readFloat()), clamp(buf.readFloat()));
        });

        private static float clamp(float f) {
            return Float.isFinite(f) ? Math.clamp(f, -1.0F, 1.0F) : 0.0F;
        }

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    /**
     * O que o servidor decidiu: empuxo que sai (N), o que sairia a toda, massa levada (kg), o modulo (-1 sem modulo), o estado e
     * as grandezas para o painel.
     */
    public record View(float thrust, float available, float massKg, int kind, int status, float bar, float boilerC, float water, float tankKg,
            float engineC, boolean enabled, int intensity, boolean electricFirst) implements CustomPacketPayload {
        public static final View NONE = new View(0, 0, 0, -1, 0, 0, 0, 0, 0, 0, false, 100, false);
        public static final Type<View> TYPE = new Type<>(Ids.id("backpack_thrust_view"));
        public static final StreamCodec<ByteBuf, View> CODEC = StreamCodec.of((buf, v) -> {
            buf.writeFloat(v.thrust);
            buf.writeFloat(v.available);
            buf.writeFloat(v.massKg);
            buf.writeByte(v.kind);
            buf.writeByte(v.status);
            buf.writeFloat(v.bar);
            buf.writeFloat(v.boilerC);
            buf.writeFloat(v.water);
            buf.writeFloat(v.tankKg);
            buf.writeFloat(v.engineC);
            buf.writeByte((v.enabled ? 1 : 0) | (v.electricFirst ? 2 : 0));
            buf.writeByte(v.intensity);
        }, buf -> {
            float thrust = buf.readFloat();
            float available = buf.readFloat();
            float kg = buf.readFloat();
            int kind = buf.readByte();
            int status = buf.readByte();
            float bar = buf.readFloat();
            float boiler = buf.readFloat();
            float water = buf.readFloat();
            float tank = buf.readFloat();
            float engine = buf.readFloat();
            int flags = buf.readByte();
            int intensity = buf.readByte();
            return new View(thrust, available, kg, kind, status, bar, boiler, water, tank, engine, (flags & 1) != 0, intensity, (flags & 2) != 0);
        });

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** O ultimo estado que chegou do servidor (so usado no cliente). */
    public static volatile View seen = View.NONE;

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(Input.TYPE, Input.CODEC, (input, context) -> {
            if (context.player() instanceof ServerPlayer p && PacketGuard.allowKeys(p)) {
                BackpackPropulsion.input(p, input);
            }
        }).playToClient(View.TYPE, View.CODEC, (view, context) -> seen = view);
    }
}
