package com.mechanica.structures.minecraft;

import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import com.mechanica.structures.entity.CarriedEntities;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.entity.StructureTracker;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3d;

/**
 * Quem esta de pe numa estrutura que anda. As posicoes do jogo chegam aos outros com um atraso, e as da estrutura com outro: sem isto,
 * os outros veriam a pessoa tremer e ficar para tras. Vai o lugar em que ela pisa, na grade da estrutura.
 */
public final class RiderNetwork {
    private static final String VERSION = "1";
    /** Nenhuma estrutura. */
    public static final int NONE = -1;
    /** O cliente pode estar adiantado ate isto (m) em relacao ao que o servidor sabe dele. */
    private static final double MAX_ERROR = 12.0;
    /** Mudanca de lugar que vale um aviso (m), e o aviso de rotina (ticks). */
    private static final double STEP = 0.01;
    private static final int REFRESH = 10;

    /** O proprio jogador, ao servidor. @param structure numero da entidade, ou {@link #NONE} */
    public record StandPayload(int structure, float x, float y, float z) implements CustomPacketPayload {
        public static final Type<StandPayload> TYPE = new Type<>(Ids.id("rider_stand"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StandPayload> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.structure);
            buf.writeFloat(p.x);
            buf.writeFloat(p.y);
            buf.writeFloat(p.z);
        }, buf -> new StandPayload(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

        @Override
        public Type<StandPayload> type() {
            return TYPE;
        }
    }

    /** Servidor a quem ve a entidade. */
    public record CarriedPayload(int rider, StandPayload at) implements CustomPacketPayload {
        public static final Type<CarriedPayload> TYPE = new Type<>(Ids.id("rider_carried"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CarriedPayload> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.rider);
            StandPayload.CODEC.encode(buf, p.at);
        }, buf -> new CarriedPayload(buf.readVarInt(), StandPayload.CODEC.decode(buf)));

        @Override
        public Type<CarriedPayload> type() {
            return TYPE;
        }
    }

    /** Ultimo aviso sobre cada entidade; o servidor so guarda as criaturas e itens, o cliente so o proprio jogador. */
    private static final Map<Entity, StandPayload> SENT = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    private RiderNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToServer(StandPayload.TYPE, StandPayload.CODEC, RiderNetwork::receiveStand)
                .playToClient(CarriedPayload.TYPE, CarriedPayload.CODEC, RiderNetwork::receiveCarried);
    }

    /** O que avisar neste tick, ou nulo. */
    private static StandPayload news(Entity rider) {
        StructureTracker.Standing at = StructureTracker.standing(rider);
        StandPayload last = SENT.get(rider);
        if (at == null) {
            return SENT.remove(rider) == null ? null : new StandPayload(NONE, 0.0F, 0.0F, 0.0F);
        }
        StandPayload now = new StandPayload(at.structure().getId(), (float) at.local().x, (float) at.local().y, (float) at.local().z);
        if (last != null && last.structure == now.structure && rider.tickCount % REFRESH != 0
                && Math.abs(last.x - now.x) + Math.abs(last.y - now.y) + Math.abs(last.z - now.z) < STEP) {
            return null;
        }
        SENT.put(rider, now);
        return now;
    }

    /** Cliente: conta ao servidor onde o proprio jogador pisa. */
    static void tellServer(Entity self) {
        StandPayload now = news(self);
        if (now != null) {
            PacketDistributor.sendToServer(now);
        }
    }

    /** Servidor: criaturas e itens. */
    static void tellClients(Entity rider) {
        StandPayload now = news(rider);
        if (now != null) {
            PacketDistributor.sendToPlayersTrackingEntity(rider, new CarriedPayload(rider.getId(), now));
        }
    }

    /** So muda o que os outros veem: a posicao que vale continua a do jogo. */
    private static void receiveStand(StandPayload p, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowKeys(player)) {
            return;
        }
        boolean honest = p.structure == NONE;
        if (!honest && Float.isFinite(p.x + p.y + p.z) && player.level().getEntity(p.structure) instanceof StructureEntity s && s.replica() != null) {
            honest = s.replica().current().toWorld(new Vector3d(p.x, p.y, p.z), new Vector3d()).distance(player.getX(), player.getY(), player.getZ()) < MAX_ERROR;
        }
        if (honest) {
            PacketDistributor.sendToPlayersTrackingEntity(player, new CarriedPayload(player.getId(), p));
        }
    }

    private static void receiveCarried(CarriedPayload p, IPayloadContext context) {
        Entity rider = context.player().level().getEntity(p.rider);
        if (rider != null && rider != context.player()) {
            CarriedEntities.put(rider, p.at.structure, new Vector3d(p.at.x, p.at.y, p.at.z));
        }
    }
}
