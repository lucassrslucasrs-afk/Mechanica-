package com.mechanica.structures.minecraft;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Montar tira blocos do mundo e desmontar os poe de volta. Mods que protegem terrenos so sabem do que passa pelos eventos do jogo: aqui
 * eles sao perguntados como se o jogador quebrasse ou pusesse um bloco. Terrenos sao divididos em chunks: basta um bloco de cada.
 */
final class LandPermit {
    private LandPermit() {}

    private static Set<BlockPos> onePerChunk(Collection<BlockPos> blocks) {
        Set<Long> seen = new HashSet<>();
        Set<BlockPos> out = new HashSet<>();
        blocks.forEach(p -> {
            if (seen.add(ChunkPos.asLong(p))) {
                out.add(p);
            }
        });
        return out;
    }

    static boolean take(Player player, Collection<BlockPos> blocks) {
        ServerLevel level = (ServerLevel) player.level();
        for (BlockPos p : onePerChunk(blocks)) {
            if (!level.mayInteract(player, p)
                    || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, p, level.getBlockState(p), player)).isCanceled()) {
                return false;
            }
        }
        return true;
    }

    /** Os lugares ainda estao vazios. */
    static boolean place(ServerPlayer player, Collection<BlockPos> blocks) {
        for (BlockPos p : onePerChunk(blocks)) {
            BlockState below = player.serverLevel().getBlockState(p.below());
            if (!player.serverLevel().mayInteract(player, p)
                    || NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(player.serverLevel().dimension(), player.serverLevel(), p), below, player)).isCanceled()) {
                return false;
            }
        }
        return true;
    }
}
