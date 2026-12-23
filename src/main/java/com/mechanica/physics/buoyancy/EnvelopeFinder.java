package com.mechanica.physics.buoyancy;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Acha os espacos que seguram gas leve, em qualquer formato. O gas so escapa para cima e para os lados: um espaco fechado
 * segura, e um aberto embaixo (balao de ar quente) tambem. Divisorias de envelope criam compartimentos separados.
 */
public final class EnvelopeFinder {
    /** Vaos menores que isso (m³) sao ignorados: cantos da estrutura, nao envelopes. */
    private static final int MIN_VOLUME = 4;

    private static final byte BLOCKED = 1;
    /** Alcancado pelo ar de fora por qualquer caminho. */
    private static final byte OUTSIDE = 2;
    /** Gas leve daqui escapa. */
    private static final byte ESCAPES = 4;
    private static final byte FULL = 8;
    private static final byte DONE = 16;

    private final byte[] grid;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private int[] stack = new int[1024];
    private int depth;

    private EnvelopeFinder(Set<GridPos> airtight, Set<GridPos> porous) {
        minX = airtight.stream().mapToInt(GridPos::x).min().orElseThrow() - 1;
        minY = airtight.stream().mapToInt(GridPos::y).min().orElseThrow() - 1;
        minZ = airtight.stream().mapToInt(GridPos::z).min().orElseThrow() - 1;
        sizeX = airtight.stream().mapToInt(GridPos::x).max().orElseThrow() + 2 - minX;
        sizeY = airtight.stream().mapToInt(GridPos::y).max().orElseThrow() + 2 - minY;
        sizeZ = airtight.stream().mapToInt(GridPos::z).max().orElseThrow() + 2 - minZ;
        grid = new byte[Math.multiplyExact(Math.multiplyExact(sizeX, sizeY), sizeZ)];
        airtight.forEach(p -> grid[index(p.x() - minX, p.y() - minY, p.z() - minZ)] = BLOCKED);
        for (GridPos p : porous) {
            int x = p.x() - minX;
            int y = p.y() - minY;
            int z = p.z() - minZ;
            if (x >= 0 && x < sizeX && y >= 0 && y < sizeY && z >= 0 && z < sizeZ) {
                grid[index(x, y, z)] |= FULL;
            }
        }
    }

    /**
     * @param airtight blocos que seguram gas
     * @param porous outros blocos da estrutura: o gas passa por eles, mas nao os ocupa (armacao dentro do envelope)
     * @param up cima do veiculo na grade local
     */
    public static List<Compartment> find(Set<GridPos> airtight, Set<GridPos> porous, Face up) {
        return airtight.isEmpty() ? List.of() : new EnvelopeFinder(airtight, porous).search(up);
    }

    private List<Compartment> search(Face up) {
        Face down = Arrays.stream(Face.values()).filter(f -> f.axis() == up.axis() && f != up).findFirst().orElseThrow();
        List<Face> all = List.of(Face.values());
        // ao contrario do gas: de fora, para baixo e para os lados
        List<Face> reversed = all.stream().filter(f -> f != up).toList();
        seedBorder(OUTSIDE);
        flood(OUTSIDE, all, (byte) (BLOCKED | OUTSIDE));
        seedBorder(ESCAPES);
        flood(ESCAPES, reversed, (byte) (BLOCKED | ESCAPES));
        List<Compartment> found = new ArrayList<>();
        for (int i = 0; i < grid.length; i++) {
            if ((grid[i] & (BLOCKED | ESCAPES | DONE)) == 0) {
                collect(i, down, found);
            }
        }
        return List.copyOf(found);
    }

    private void seedBorder(byte mark) {
        for (int y = 0; y < sizeY; y++) {
            for (int z = 0; z < sizeZ; z++) {
                boolean edge = y == 0 || y == sizeY - 1 || z == 0 || z == sizeZ - 1;
                for (int x = 0; x < sizeX; x += edge || sizeX == 1 ? 1 : sizeX - 1) {
                    int i = index(x, y, z);
                    grid[i] |= mark;
                    push(i);
                }
            }
        }
    }

    private void flood(byte mark, List<Face> moves, byte stop) {
        while (depth > 0) {
            int i = stack[--depth];
            for (Face f : moves) {
                int n = neighbor(i, f);
                if (n >= 0 && (grid[n] & stop) == 0) {
                    grid[n] |= mark;
                    push(n);
                }
            }
        }
    }

    private void collect(int start, Face down, List<Compartment> found) {
        Set<GridPos> cells = new HashSet<>();
        int skin = 0;
        boolean open = false;
        grid[start] |= DONE;
        push(start);
        while (depth > 0) {
            int i = stack[--depth];
            open |= (grid[i] & OUTSIDE) != 0;
            if ((grid[i] & FULL) == 0) {
                cells.add(position(i));
            }
            for (Face f : Face.values()) {
                int n = neighbor(i, f); // a borda sempre escapa, entao uma celula presa tem todos os vizinhos
                if ((grid[n] & BLOCKED) != 0) {
                    skin++;
                } else if ((grid[n] & ESCAPES) != 0) {
                    if (f != down) {
                        throw new IllegalStateException("Gas escaparia por " + f);
                    }
                } else if ((grid[n] & DONE) == 0) {
                    grid[n] |= DONE;
                    push(n);
                }
            }
        }
        if (cells.size() >= MIN_VOLUME) {
            found.add(new Compartment(cells, skin, open));
        }
    }

    private void push(int i) {
        if (depth == stack.length) {
            stack = Arrays.copyOf(stack, 2 * depth);
        }
        stack[depth++] = i;
    }

    private int index(int x, int y, int z) {
        return (y * sizeZ + z) * sizeX + x;
    }

    private GridPos position(int i) {
        return new GridPos(i % sizeX + minX, i / (sizeX * sizeZ) + minY, i / sizeX % sizeZ + minZ);
    }

    /** -1 fora da grade. */
    private int neighbor(int i, Face f) {
        int x = i % sizeX;
        int z = i / sizeX % sizeZ;
        int y = i / (sizeX * sizeZ);
        return switch (f) {
            case WEST -> x > 0 ? i - 1 : -1;
            case EAST -> x < sizeX - 1 ? i + 1 : -1;
            case NORTH -> z > 0 ? i - sizeX : -1;
            case SOUTH -> z < sizeZ - 1 ? i + sizeX : -1;
            case DOWN -> y > 0 ? i - sizeX * sizeZ : -1;
            case UP -> y < sizeY - 1 ? i + sizeX * sizeZ : -1;
        };
    }
}
