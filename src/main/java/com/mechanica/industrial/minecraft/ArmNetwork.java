package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.heavy.ArmPose;
import com.mechanica.registry.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pose dos bracos das maquinas grandes. So vai do servidor para o cliente. */
final class ArmNetwork {
    private static final String VERSION = "1";

    record Moved(BlockPos pos, ArmPose pose) implements CustomPacketPayload {
        static final Type<Moved> TYPE = new Type<>(Ids.id("arm_pose"));
        static final StreamCodec<RegistryFriendlyByteBuf, Moved> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.pos);
            for (float v : p.pose.toArray()) {
                buf.writeFloat(v);
            }
        }, buf -> {
            BlockPos pos = buf.readBlockPos();
            float[] v = new float[ArmPose.VALUES];
            for (int i = 0; i < v.length; i++) {
                v[i] = buf.readFloat();
            }
            return new Moved(pos, ArmPose.of(v));
        });

        @Override
        public Type<Moved> type() {
            return TYPE;
        }
    }

    private ArmNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToClient(Moved.TYPE, Moved.CODEC, ArmNetwork::receive);
    }

    static void send(ServerLevel level, BlockPos pos, ArmPose pose) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(pos), new Moved(pos, pose));
    }

    private static void receive(Moved p, IPayloadContext context) {
        if (context.player().level().getBlockEntity(p.pos) instanceof ArmMachineBlockEntity arm) {
            arm.receive(p.pose);
        }
    }
}
