package com.mechanica.industrial.minecraft;

import com.mechanica.mechanical.Spin;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;

/** Conta aos clientes o que gira num mundo, so quando a rotacao muda de verdade. Eles completam o movimento sozinhos. */
public final class LevelMotion {
    private static final int INTERVAL = 4;
    private static final Map<ServerLevel, LevelMotion> LEVELS = new WeakHashMap<>();

    private static final class Entry {
        private final MotionSource source;
        private Spin shaft = Spin.REST;
        private Spin work = Spin.REST;
        /** Ainda nao anunciado: o cliente pode ter guardado o giro do bloco que estava ali antes. */
        private boolean fresh = true;
        private boolean aligned;

        private Entry(MotionSource source) {
            this.source = source;
        }
    }

    private final Map<Long, Map<BlockPos, Entry>> chunks = new HashMap<>();
    /** Modulos que se mexem com um nucleo. */
    private final Map<BlockPos, Set<BlockPos>> followers = new HashMap<>();

    private LevelMotion() {}

    public static LevelMotion get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> new LevelMotion());
    }

    static void forget(ServerLevel level) {
        LEVELS.remove(level);
    }

    void add(BlockPos pos, MotionSource source) {
        Map<BlockPos, Entry> chunk = chunks.computeIfAbsent(ChunkPos.asLong(pos), k -> new HashMap<>());
        Entry old = chunk.get(pos);
        if (old == null || old.source != source) {
            chunk.put(pos.immutable(), new Entry(source));
        }
    }

    void remove(BlockPos pos) {
        long key = ChunkPos.asLong(pos);
        Map<BlockPos, Entry> chunk = chunks.get(key);
        if (chunk != null) {
            chunk.remove(pos);
            if (chunk.isEmpty()) {
                chunks.remove(key);
            }
        }
        Set<BlockPos> own = followers.remove(pos);
        if (own != null) {
            own.forEach(p -> add(p, STILL)); // o proximo aviso os para
        }
    }

    /** Os modulos dados passam a se mexer com o nucleo; os que nao estao mais na lista param. */
    void follow(BlockPos core, Set<BlockPos> modules, MotionSource source) {
        Set<BlockPos> before = followers.getOrDefault(core, Set.of());
        if (before.equals(modules)) {
            return;
        }
        for (BlockPos p : before) {
            if (!modules.contains(p)) {
                add(p, STILL); // o bloco pode continuar ali, solto
            }
        }
        modules.forEach(p -> add(p, source));
        followers.put(core.immutable(), new HashSet<>(modules));
    }

    private static final MotionSource STILL = new MotionSource() {
        @Override
        public double shaftRate() {
            return 0.0;
        }

        @Override
        public double workRate() {
            return 0.0;
        }
    };

    static void tick(ServerLevel level) {
        LevelMotion motion = LEVELS.get(level);
        if (motion != null && level.getGameTime() % INTERVAL == 0) {
            motion.announce(level);
        }
    }

    private void announce(ServerLevel level) {
        long now = level.getGameTime();
        alignFresh(now);
        List<BlockPos> stopped = new ArrayList<>();
        chunks.forEach((key, chunk) -> {
            List<MotionNetwork.Item> changed = new ArrayList<>();
            chunk.forEach((pos, e) -> {
                double shaft = e.source.shaftRate();
                double work = e.source.workRate();
                boolean turned = e.shaft.differsFrom(shaft);
                boolean worked = e.work.differsFrom(work);
                if (!(e.fresh || turned || worked)) {
                    return;
                }
                if (turned) {
                    e.shaft = e.shaft.withRate(shaft, now);
                }
                if (worked) {
                    e.work = e.work.withRate(work, now);
                }
                e.fresh = false;
                changed.add(item(pos, e, now));
                if (e.source == STILL) {
                    stopped.add(pos);
                }
            });
            if (!changed.isEmpty()) {
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(key), new MotionNetwork.Update(now, changed));
            }
        });
        stopped.forEach(this::remove);
    }

    private Entry entry(BlockPos pos) {
        return chunks.getOrDefault(ChunkPos.asLong(pos), Map.of()).get(pos);
    }

    /** Os blocos que chegam copiam a posicao dos que ja giram presos a eles: dentes encaixam e eixos parecem uma peca so. */
    private void alignFresh(long now) {
        ArrayDeque<Entry> open = new ArrayDeque<>();
        chunks.values().forEach(chunk -> chunk.values().stream().filter(e -> e.fresh && align(e, now)).forEach(open::add));
        while (!open.isEmpty()) {
            for (BlockPos p : open.poll().source.linked().keySet()) {
                Entry next = entry(p);
                if (next != null && next.fresh && align(next, now)) {
                    open.add(next);
                }
            }
        }
    }

    /** Falso se nao ha vizinho com posicao conhecida, ou se ja foi alinhado. */
    private boolean align(Entry e, long now) {
        if (e.aligned) {
            return false;
        }
        for (Map.Entry<BlockPos, Double> link : e.source.linked().entrySet()) {
            Entry other = entry(link.getKey());
            if (other != null && (!other.fresh || other.aligned)) {
                e.shaft = new Spin(link.getValue() * other.shaft.angleAt(now), now, link.getValue() * other.shaft.omega());
                e.aligned = true;
                return true;
            }
        }
        return false;
    }

    private static MotionNetwork.Item item(BlockPos pos, Entry e, long now) {
        return new MotionNetwork.Item(pos, e.shaft.angleAt(now), e.shaft.omega(), e.work.angleAt(now), e.work.omega());
    }

    /** Tudo o que ja se mexeu num chunk que acabou de chegar a um jogador. */
    void sendChunk(ServerPlayer player, ChunkPos chunk, long now) {
        List<MotionNetwork.Item> items = new ArrayList<>();
        chunks.getOrDefault(chunk.toLong(), Map.of()).forEach((pos, e) -> {
            if (!(e.shaft.equals(Spin.REST) && e.work.equals(Spin.REST))) {
                items.add(item(pos, e, now));
            }
        });
        if (!items.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new MotionNetwork.Update(now, items));
        }
    }
}
