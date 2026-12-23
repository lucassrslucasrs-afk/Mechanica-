package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Mostra a cola a quem esta com ela na mao, e recebe o clique no nucleo de uma estrutura solta. */
public final class GlueNetwork {
    private static final String VERSION = "1";
    private static final int INTERVAL = 5;
    private static final int RANGE = 16;
    /** Andar menos que isto (blocos) nao pede outra lista. */
    private static final int STEP = 4;
    private static final int MAX_BONDS = 2048;

    /** Cola por perto. @param corner primeiro canto marcado, se houver */
    public record GluePayload(List<Bond> bonds, Optional<BlockPos> corner) implements CustomPacketPayload {
        public static final Type<GluePayload> TYPE = new Type<>(Ids.id("glue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GluePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeOptional(p.corner, (b, pos) -> b.writeBlockPos(pos));
                    buf.writeVarInt(p.bonds.size());
                    for (Bond b : p.bonds) {
                        buf.writeBlockPos(LevelStructureView.toBlockPos(b.pos()));
                        buf.writeEnum(b.face());
                    }
                },
                buf -> {
                    Optional<BlockPos> corner = buf.readOptional(b -> b.readBlockPos());
                    int count = buf.readVarInt();
                    if (count < 0 || count > MAX_BONDS) {
                        throw new DecoderException("Colas demais: " + count);
                    }
                    List<Bond> bonds = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        bonds.add(new Bond(LevelStructureView.toGridPos(buf.readBlockPos()), buf.readEnum(Face.class)));
                    }
                    return new GluePayload(bonds, corner);
                });

        @Override
        public Type<GluePayload> type() {
            return TYPE;
        }
    }

    /** Clique num nucleo. */
    public record CorePayload(int entityId) implements CustomPacketPayload {
        public static final Type<CorePayload> TYPE = new Type<>(Ids.id("structure_core"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CorePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeVarInt(p.entityId), buf -> new CorePayload(buf.readVarInt()));

        @Override
        public Type<CorePayload> type() {
            return TYPE;
        }
    }

    /** O que cada jogador ja recebeu. */
    private record Sent(ServerLevel level, int version, BlockPos from, BlockPos corner) {}

    private static final Map<ServerPlayer, Sent> SENT = new WeakHashMap<>();
    /** Cliente: ultima lista recebida. */
    private static GluePayload shown = new GluePayload(List.of(), Optional.empty());

    private GlueNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToClient(GluePayload.TYPE, GluePayload.CODEC, (p, context) -> shown = p)
                .playToServer(CorePayload.TYPE, CorePayload.CODEC, GlueNetwork::receiveCore);
    }

    /** Cliente: o que desenhar. */
    public static GluePayload shown() {
        return shown;
    }

    private static void receiveCore(CorePayload p, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator() && PacketGuard.allowRequest(player)
                && player.level().getEntity(p.entityId) instanceof StructureEntity entity) {
            Component answer = CoreAssembly.deactivate(player, entity); // confere alcance e dono
            if (answer != null) {
                player.displayClientMessage(answer, true);
            }
        }
    }

    /** Reenvia so quando algo mudou. */
    static void update(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0) {
            return;
        }
        if (!player.isHolding(ModItems.STRONG_GLUE.get())) {
            SENT.remove(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        GlueData glue = GlueData.get(level);
        BlockPos at = player.blockPosition();
        BlockPos corner = StrongGlueItem.corner(player);
        Sent last = SENT.get(player);
        if (last != null && last.level == level && last.version == glue.version() && last.from.closerThan(at, STEP) && Objects.equals(last.corner, corner)) {
            return;
        }
        SENT.put(player, new Sent(level, glue.version(), at, corner));
        List<Bond> seen = glue.within(GridBox.around(LevelStructureView.toGridPos(at), RANGE)).stream()
                .filter(b -> exposed(level, b.pos()) || exposed(level, b.pos().relative(b.face()))).limit(MAX_BONDS).toList();
        PacketDistributor.sendToPlayer(player, new GluePayload(seen, Optional.ofNullable(corner)));
    }

    private static boolean exposed(ServerLevel level, GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        for (Direction d : Direction.values()) {
            if (!level.getBlockState(pos.relative(d)).canOcclude()) {
                return true;
            }
        }
        return false;
    }
}
