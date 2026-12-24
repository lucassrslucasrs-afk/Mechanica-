package com.mechanica.structures.recovery;

import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.bearing.Mount;
import com.mechanica.structures.selection.GridPos;

/**
 * Registro salvo de uma estrutura. Os blocos moram so aqui; a entidade do mundo e apenas a imagem dela e nunca e salva.
 *
 * <p>O jogo salva os chunks e este registro em momentos diferentes. Uma queda entre os dois deixaria os blocos nos dois
 * lugares ou em nenhum. Por isso cada troca com o mundo fica anotada ({@link Pending}) ate o mundo ter sido salvo.
 */
public final class StructureRecord<B> {
    /** Salvamentos completos do mundo ate a troca ser considerada segura. */
    public static final int SAVES_TO_CONFIRM = 2;

    /** Sentido da ultima troca com o mundo. */
    public enum Exchange {
        /** Blocos sairam do mundo para a estrutura. */
        TAKEN,
        /** Blocos foram da estrutura para o mundo; o registro guarda uma copia ate confirmar. */
        PLACED
    }

    /**
     * Troca ainda nao confirmada.
     *
     * @param origin posicao do mundo do bloco local (0, 0, 0)
     * @param savesLeft salvamentos que faltam
     */
    public record Pending(Exchange exchange, GridPos origin, QuarterTurn turn, int savesLeft) {
        public Pending {
            if (exchange == null || origin == null || turn == null || savesLeft < 1) {
                throw new IllegalArgumentException("Troca pendente invalida");
            }
        }
    }

    private final AssembledStructure<B> structure;
    private BodyState state;
    private Pending pending;
    private Mount mount;

    public StructureRecord(AssembledStructure<B> structure, BodyState state, Pending pending) {
        this(structure, state, pending, null);
    }

    /** @param mount movimento no mancal ou pistao que a segura; nulo se esta solta */
    public StructureRecord(AssembledStructure<B> structure, BodyState state, Pending pending, Mount mount) {
        if (structure == null || state == null) {
            throw new IllegalArgumentException("structure e state obrigatorios");
        }
        this.structure = structure;
        this.state = state;
        this.pending = pending;
        this.mount = mount;
    }

    /** Copia guardada enquanto a desmontagem nao e confirmada. Tirar ANTES de desmontar. */
    public static <B> AssembledStructure<B> copyOf(AssembledStructure<B> s) {
        return new AssembledStructure<>(s.id(), s.parts(), s.bonds());
    }

    public AssembledStructure<B> structure() {
        return structure;
    }

    public BodyState state() {
        return state;
    }

    public void setState(BodyState s) {
        state = s;
    }

    /** Movimento no mancal ou pistao que a segura; nulo se esta solta. */
    public Mount mount() {
        return mount;
    }

    /** Soltou-se de quem a segurava. */
    public void release() {
        mount = null;
    }

    public Pending pending() {
        return pending;
    }

    /** Verdadeiro se os blocos estao com a estrutura; falso se o registro so espera a confirmacao de uma desmontagem. */
    public boolean owned() {
        return pending == null || pending.exchange() == Exchange.TAKEN;
    }

    /** O mundo inteiro foi salvo. Retorna verdadeiro se o registro terminou e pode ser apagado. */
    public boolean onWorldSaved() {
        if (pending == null) {
            return false;
        }
        if (pending.savesLeft() > 1) {
            pending = new Pending(pending.exchange(), pending.origin(), pending.turn(), pending.savesLeft() - 1);
            return false;
        }
        boolean finished = !owned();
        pending = null;
        return finished;
    }
}
