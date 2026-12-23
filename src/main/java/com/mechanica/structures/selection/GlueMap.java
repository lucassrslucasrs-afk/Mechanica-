package com.mechanica.structures.selection;

import com.mechanica.api.network.Face;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A cola aplicada num mundo, separada por chunk para achar depressa a que esta perto. */
public final class GlueMap {
    private static final int CHUNK_BITS = 4;

    private final Map<Long, Set<Bond>> chunks = new HashMap<>();
    private int size;

    private static long chunk(int x, int z) {
        return ((long) (x >> CHUNK_BITS) << Integer.SIZE) | ((z >> CHUNK_BITS) & 0xFFFFFFFFL);
    }

    /** Quantas eram novas. */
    public int add(Collection<Bond> bonds) {
        int before = size;
        for (Bond b : bonds) {
            size += chunks.computeIfAbsent(chunk(b.pos().x(), b.pos().z()), k -> new HashSet<>()).add(b) ? 1 : 0;
        }
        return size - before;
    }

    /** Solta um bloco de todos os vizinhos; retorna de quantos. */
    public int unglue(GridPos pos) {
        int before = size;
        for (Face face : Face.values()) {
            Bond b = new Bond(pos, face);
            long key = chunk(b.pos().x(), b.pos().z());
            Set<Bond> here = chunks.get(key);
            if (here != null && here.remove(b)) {
                size--;
                if (here.isEmpty()) {
                    chunks.remove(key);
                }
            }
        }
        return before - size;
    }

    /** As que tem os dois blocos dentro da caixa. */
    public Set<Bond> within(GridBox box) {
        Set<Bond> out = new HashSet<>();
        for (int x = box.min().x() >> CHUNK_BITS; x <= box.max().x() >> CHUNK_BITS; x++) {
            for (int z = box.min().z() >> CHUNK_BITS; z <= box.max().z() >> CHUNK_BITS; z++) {
                for (Bond b : chunks.getOrDefault(chunk(x << CHUNK_BITS, z << CHUNK_BITS), Set.of())) {
                    if (box.contains(b.pos()) && box.contains(b.pos().relative(b.face()))) {
                        out.add(b);
                    }
                }
            }
        }
        return out;
    }

    public Set<Bond> all() {
        Set<Bond> out = new HashSet<>();
        chunks.values().forEach(out::addAll);
        return out;
    }

    public int size() {
        return size;
    }
}
