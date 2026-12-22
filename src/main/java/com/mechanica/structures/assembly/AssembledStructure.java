package com.mechanica.structures.assembly;

import com.mechanica.api.structure.IPhysicalBody;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Estrutura fora do mundo: dona unica dos blocos e do que ha dentro deles. Depois de desmontada fica
 * {@link #released()} e nao pode mais ser usada, entao os mesmos blocos nunca voltam duas vezes.
 *
 * <p>As posicoes sao relativas ao bloco inicial da selecao.
 */
public final class AssembledStructure<B> implements IPhysicalBody {
    /** Um bloco da estrutura. */
    public record Part<B>(BlockTraits traits, B block) {
        public Part {
            if (traits == null || block == null) {
                throw new IllegalArgumentException("traits e block obrigatorios");
            }
        }
    }

    private final UUID id;
    private final SortedMap<GridPos, Part<B>> parts;
    private final Set<Bond> bonds;
    private boolean released;

    public AssembledStructure(UUID id, SortedMap<GridPos, Part<B>> parts, Set<Bond> bonds) {
        if (id == null || parts.isEmpty()) {
            throw new IllegalArgumentException("Estrutura sem id ou sem blocos");
        }
        this.id = id;
        this.parts = new TreeMap<>(parts);
        this.bonds = new HashSet<>();
        for (Bond b : bonds) {
            if (parts.containsKey(b.pos()) && parts.containsKey(b.pos().relative(b.face()))) {
                this.bonds.add(b); // colas de fora da estrutura nao interessam
            }
        }
    }

    public UUID id() {
        return id;
    }

    public SortedMap<GridPos, Part<B>> parts() {
        return Collections.unmodifiableSortedMap(parts);
    }

    public Set<Bond> bonds() {
        return Collections.unmodifiableSet(bonds);
    }

    @Override
    public double massKg() {
        double sum = 0.0;
        for (Part<B> p : parts.values()) {
            sum += p.traits().massKg();
        }
        return sum;
    }

    public GridBox bounds() {
        GridBox box = new GridBox(parts.firstKey(), parts.firstKey());
        for (GridPos p : parts.keySet()) {
            box = box.including(p);
        }
        return box;
    }

    /** Ja desmontada: os blocos pertencem ao mundo. */
    public boolean released() {
        return released;
    }

    /** Atualiza os dados de um bloco, como o inventario de um bau aberto durante a viagem. */
    public void update(GridPos local, B block) {
        requireOwned();
        Part<B> old = parts.get(local);
        if (old == null) {
            throw new IllegalArgumentException("Bloco inexistente na estrutura: " + local);
        }
        parts.put(local, new Part<>(old.traits(), block));
    }

    void requireOwned() {
        if (released) {
            throw new IllegalStateException("Estrutura " + id + " ja foi desmontada");
        }
    }

    /** Entrega blocos ao mundo; quando nao resta nenhum, a estrutura acaba. */
    void release(Set<GridPos> locals) {
        parts.keySet().removeAll(locals);
        released |= parts.isEmpty();
    }
}
