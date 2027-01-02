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

    /**
     * Comando do voo: armada, quanto do empuxo maximo do modulo o modo pediu (0 a 1) e quanto disso e para cima (0 a 1). O
     * servidor limita pela intensidade, pelo modo e pelo desgaste; pedir mais so gasta mais.
     */
    public record Input(boolean armed, float throttle, float lift) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(Ids.id("backpack_thrust_input"));
        public static final StreamCodec<ByteBuf, Input> CODEC = StreamCodec.of((buf, v) -> {
            buf.writeBoolean(v.armed);
            buf.writeFloat(v.throttle);
            buf.writeFloat(v.lift);
        }, buf -> new Input(buf.readBoolean(), unit(buf.readFloat()), unit(buf.readFloat())));

        private static float unit(float f) {
            return Float.isFinite(f) ? Math.clamp(f, 0.0F, 1.0F) : 0.0F;
        }

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    /** Ordens das teclas e da Central de Controle, conferidas no servidor ({@link BackpackControls}). */
    public record Command(int action) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(Ids.id("backpack_command"));
        public static final StreamCodec<ByteBuf, Command> CODEC = StreamCodec.of((buf, v) -> net.minecraft.network.VarInt.write(buf, v.action), buf -> new Command(net.minecraft.network.VarInt.read(buf)));

        @Override
        public Type<Command> type() {
            return TYPE;
        }
    }

    /** Para quem esta perto: o empuxo de outro jogador (0 a 1) e o modulo, para animar e soltar vapor e chama. */
    public record Active(int entity, float fraction, int kind) implements CustomPacketPayload {
        public static final Type<Active> TYPE = new Type<>(Ids.id("backpack_thrust_active"));
        public static final StreamCodec<ByteBuf, Active> CODEC = StreamCodec.of((buf, v) -> {
            net.minecraft.network.VarInt.write(buf, v.entity);
            buf.writeByte(Math.round(Math.clamp(v.fraction, 0.0F, 1.0F) * 100));
            buf.writeByte(v.kind);
        }, buf -> new Active(net.minecraft.network.VarInt.read(buf), buf.readByte() / 100.0F, buf.readByte()));

        @Override
        public Type<Active> type() {
            return TYPE;
        }
    }

    /**
     * O que o servidor decidiu: empuxo que sai (N), o que sairia a toda, massa levada (kg), o modulo (-1 sem modulo), o estado e
     * as grandezas para o painel.
     */
    public record View(float thrust, float available, float massKg, int kind, int status, float bar, float boilerC, float water, float tankKg,
            float engineC, boolean enabled, int intensity, boolean electricFirst, float requested, int mode, float wearA, float wearB) implements CustomPacketPayload {
        public static final View NONE = new View(0, 0, 0, -1, 0, 0, 0, 0, 0, 0, false, 100, false, 0, 1, 1, 1);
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
            buf.writeFloat(v.requested);
            buf.writeByte(v.mode);
            buf.writeFloat(v.wearA);
            buf.writeFloat(v.wearB);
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
            float requested = buf.readFloat();
            int mode = buf.readByte();
            float wa = buf.readFloat();
            float wb = buf.readFloat();
            return new View(thrust, available, kg, kind, status, bar, boiler, water, tank, engine, (flags & 1) != 0, intensity, (flags & 2) != 0, requested, mode, wa, wb);
        });

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** O ultimo estado que chegou do servidor (so usado no cliente). */
    public static volatile View seen = View.NONE;
    /** Empuxo dos outros jogadores por id de entidade, e o tick do jogo em que chegou (so no cliente). */
    public static final java.util.Map<Integer, Active> OTHERS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(Input.TYPE, Input.CODEC, (input, context) -> {
            if (context.player() instanceof ServerPlayer p && PacketGuard.allowKeys(p)) {
                BackpackPropulsion.input(p, input);
            }
        }).playToServer(Command.TYPE, Command.CODEC, (c, context) -> {
            if (context.player() instanceof ServerPlayer p && PacketGuard.allowRequest(p)) {
                BackpackControls.apply(p, c.action());
            }
        }).playToClient(View.TYPE, View.CODEC, (view, context) -> seen = view)
                .playToClient(Active.TYPE, Active.CODEC, (a, context) -> {
                    if (a.fraction() <= 0.0F) {
                        OTHERS.remove(a.entity());
                    } else {
                        OTHERS.put(a.entity(), a);
                    }
                });
    }
}
