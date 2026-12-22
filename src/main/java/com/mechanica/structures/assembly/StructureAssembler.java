package com.mechanica.structures.assembly;

import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Move blocos entre o mundo e uma {@link AssembledStructure}. Regra central: a qualquer momento, inclusive depois de um
 * erro, cada bloco existe em exatamente um lugar.
 *
 * <ol>
 *   <li>Tudo que pode ser recusado e verificado antes da primeira alteracao, e todos os dados sao copiados antes.</li>
 *   <li>Se uma alteracao falha, as anteriores sao desfeitas.</li>
 *   <li>Se nem desfazer for possivel, o bloco fica do lado em que esta e o resultado diz qual.</li>
 *   <li>Vizinhos so sao avisados no fim, com tudo no lugar.</li>
 * </ol>
 */
public final class StructureAssembler {
    private static final int PUT_BACK_ATTEMPTS = 2;

    private StructureAssembler() {}

    /**
     * Retira a estrutura do mundo.
     *
     * @param approved previa que o jogador confirmou
     */
    public static <B> AssemblyResult<B> assemble(StructureWorld<B> world, SelectionRequest request, StructureSelection approved) {
        StructureSelection now = StructureSelector.select(world, request);
        if (!now.valid()) {
            return new AssemblyResult<>(AssemblyResult.Status.INVALID, now, null, null);
        }
        if (!now.sameBlocksAs(approved)) {
            return new AssemblyResult<>(AssemblyResult.Status.CHANGED, now, null, null);
        }
        SortedMap<GridPos, AssembledStructure.Part<B>> taken = new TreeMap<>();
        try {
            now.blocks().forEach((pos, traits) -> taken.put(pos, new AssembledStructure.Part<>(traits, world.capture(pos))));
        } catch (RuntimeException e) {
            return new AssemblyResult<>(AssemblyResult.Status.ROLLED_BACK, now, null, describe("copiar os dados", e));
        }
        AssembledStructure<B> structure = structure(taken, request);

        List<GridPos> order = supportFirst(now.blocks()).reversed(); // tochas saem antes da parede
        List<GridPos> touched = new ArrayList<>();
        String failure = null;
        for (GridPos pos : order) {
            touched.add(pos);
            try {
                world.clear(pos);
                if (!world.isFree(pos)) {
                    failure = "O mundo nao liberou " + pos;
                }
            } catch (RuntimeException e) {
                failure = describe("retirar " + pos, e);
            }
            if (failure != null) {
                return undoAssembly(world, now, request, taken, touched, failure);
            }
        }
        return new AssemblyResult<>(AssemblyResult.Status.ASSEMBLED, now, structure, settle(world, order));
    }

    private static <B> AssemblyResult<B> undoAssembly(StructureWorld<B> world, StructureSelection selection, SelectionRequest request,
                                                      SortedMap<GridPos, AssembledStructure.Part<B>> taken, List<GridPos> touched,
                                                      String failure) {
        SortedMap<GridPos, AssembledStructure.Part<B>> stranded = new TreeMap<>();
        // inclui o bloco que falhou: ele pode estar no lugar, mas ja esvaziado
        for (GridPos pos : touched.reversed()) {
            if (!putBack(world, pos, taken.get(pos).block())) {
                stranded.put(pos, taken.get(pos));
            }
        }
        String settled = settle(world, touched);
        String text = settled == null ? failure : failure + "; " + settled;
        return stranded.isEmpty() ? new AssemblyResult<>(AssemblyResult.Status.ROLLED_BACK, selection, null, text)
                : new AssemblyResult<>(AssemblyResult.Status.PARTIAL, selection, structure(stranded, request), text);
    }

    /**
     * Recoloca um bloco com seus dados. Um erro nao diz se o bloco ficou no mundo, entao quem decide e o proprio mundo:
     * verdadeiro se ele esta la, falso se quem chama deve continuar com ele. Nunca os dois.
     */
    private static <B> boolean putBack(StructureWorld<B> world, GridPos pos, B block) {
        for (int attempt = 0; attempt < PUT_BACK_ATTEMPTS; attempt++) {
            try {
                if (world.place(pos, block) && world.holds(pos, block)) {
                    return true;
                }
            } catch (RuntimeException e) {
                // tenta de novo: colocar sobre o mesmo bloco recompoe os dados
            }
        }
        if (!world.holds(pos, block)) {
            return false;
        }
        if (world.capture(pos).equals(block)) {
            return true;
        }
        try {
            world.clear(pos); // esta no mundo, mas incompleto: a copia completa e a que vale
        } catch (RuntimeException e) {
            // decide pelo que ficou no mundo
        }
        return world.holds(pos, block);
    }

    private static <B> AssembledStructure<B> structure(SortedMap<GridPos, AssembledStructure.Part<B>> world, SelectionRequest request) {
        GridPos origin = request.seed();
        SortedMap<GridPos, AssembledStructure.Part<B>> local = new TreeMap<>();
        world.forEach((pos, part) -> local.put(minus(pos, origin), part));
        Set<Bond> bonds = new HashSet<>();
        request.bonds().forEach(b -> bonds.add(new Bond(minus(b.pos(), origin), b.face())));
        return new AssembledStructure<>(UUID.randomUUID(), local, bonds);
    }

    /**
     * Devolve a estrutura ao mundo. So acontece por inteiro: se um bloco nao cabe, nada muda.
     *
     * @param origin posicao do mundo para o bloco inicial da estrutura
     */
    public static <B> DisassemblyResult disassemble(StructureWorld<B> world, AssembledStructure<B> structure, GridPos origin,
                                                    QuarterTurn turn) {
        structure.requireOwned();
        SortedMap<GridPos, BlockTraits> targets = new TreeMap<>();
        TreeMap<GridPos, GridPos> locals = new TreeMap<>();
        structure.parts().forEach((local, part) -> {
            GridPos pos = plus(turn.rotate(local), origin);
            targets.put(pos, turn.rotate(part.traits()));
            locals.put(pos, local);
        });
        List<GridPos> blocked = targets.keySet().stream().filter(p -> !world.canEdit(p) || !world.isFree(p)).toList();
        if (!blocked.isEmpty()) {
            return new DisassemblyResult(DisassemblyResult.Status.BLOCKED, blocked, Set.of(), null);
        }
        TreeMap<GridPos, B> blocks = new TreeMap<>();
        TreeMap<GridPos, B> previous = new TreeMap<>();
        try {
            for (GridPos pos : targets.keySet()) {
                blocks.put(pos, world.rotated(structure.parts().get(locals.get(pos)).block(), turn));
                previous.put(pos, world.capture(pos));
            }
        } catch (RuntimeException e) {
            return new DisassemblyResult(DisassemblyResult.Status.ROLLED_BACK, List.of(), Set.of(), describe("preparar a volta", e));
        }

        List<GridPos> order = supportFirst(targets);
        List<GridPos> touched = new ArrayList<>();
        String failure = null;
        for (GridPos pos : order) {
            touched.add(pos);
            try {
                if (!world.place(pos, blocks.get(pos)) || !world.holds(pos, blocks.get(pos))) {
                    failure = "O mundo recusou " + pos;
                }
            } catch (RuntimeException e) {
                failure = describe("colocar " + pos, e);
            }
            if (failure != null) {
                break;
            }
        }
        List<GridPos> placed = order;
        if (failure != null) {
            placed = new ArrayList<>();
            for (GridPos pos : touched.reversed()) {
                if (!takeBack(world, pos, blocks.get(pos), previous.get(pos))) {
                    placed.add(pos); // continua no mundo: a estrutura nao pode ficar com ele tambem
                }
            }
        }
        Set<Bond> bonds = new HashSet<>();
        Set<GridPos> inWorld = new HashSet<>(placed);
        for (Bond b : structure.bonds()) {
            Bond moved = new Bond(plus(turn.rotate(b.pos()), origin), turn.rotate(b.face()));
            if (inWorld.contains(moved.pos()) && inWorld.contains(moved.pos().relative(moved.face()))) {
                bonds.add(moved);
            }
        }
        // antes de avisar vizinhos: um erro la nao pode deixar a estrutura com blocos que ja estao no mundo
        Set<GridPos> gone = new HashSet<>();
        placed.forEach(p -> gone.add(locals.get(p)));
        structure.release(gone);
        String settled = settle(world, touched);
        if (failure == null) {
            return new DisassemblyResult(DisassemblyResult.Status.PLACED, placed, bonds, settled);
        }
        return new DisassemblyResult(placed.isEmpty() ? DisassemblyResult.Status.ROLLED_BACK : DisassemblyResult.Status.PARTIAL,
                placed, bonds, settled == null ? failure : failure + "; " + settled);
    }

    /** Verdadeiro se o bloco saiu do mundo. */
    private static <B> boolean takeBack(StructureWorld<B> world, GridPos pos, B block, B previous) {
        try {
            world.clear(pos);
        } catch (RuntimeException e) {
            // decide pelo que ficou no mundo
        }
        if (world.holds(pos, block)) {
            return !putBack(world, pos, block); // pode ter sido esvaziado: recompoe os dados
        }
        try {
            world.restore(pos, previous);
        } catch (RuntimeException e) {
            // so havia algo substituivel ali
        }
        return true;
    }

    private static <B> String settle(StructureWorld<B> world, List<GridPos> changed) {
        try {
            world.settle(changed);
            return null;
        } catch (RuntimeException e) {
            return describe("avisar os vizinhos", e);
        }
    }

    /** De baixo para cima, com os blocos apoiados em outros por ultimo. */
    private static List<GridPos> supportFirst(SortedMap<GridPos, BlockTraits> blocks) {
        List<GridPos> order = new ArrayList<>(blocks.keySet());
        order.sort(Comparator.comparing((GridPos p) -> blocks.get(p).support() != null).thenComparing(Comparator.naturalOrder()));
        return order;
    }

    private static String describe(String action, RuntimeException e) {
        return "Falha ao " + action + ": " + e;
    }

    private static GridPos plus(GridPos a, GridPos b) {
        return new GridPos(a.x() + b.x(), a.y() + b.y(), a.z() + b.z());
    }

    private static GridPos minus(GridPos a, GridPos b) {
        return new GridPos(a.x() - b.x(), a.y() - b.y(), a.z() - b.z());
    }
}
