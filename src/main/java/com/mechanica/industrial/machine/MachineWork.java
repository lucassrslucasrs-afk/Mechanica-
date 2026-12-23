package com.mechanica.industrial.machine;

import java.util.Optional;

/** Trabalho por lotes que uma maquina faz: de onde vem a entrada e para onde vai a saida. */
public interface MachineWork {
    /**
     * Um lote.
     *
     * @param id identifica o trabalho; se mudar, o progresso recomeca
     * @param joules energia para completar
     * @param massKg material por lote
     * @param strengthPascals resistencia do material a vencer (0 = nao se aplica)
     */
    record Job(String id, double joules, double massKg, double strengthPascals) {
        public Job {
            if (id == null || id.isEmpty() || !(joules > 0.0) || !Double.isFinite(joules) || !(massKg >= 0.0) || !(strengthPascals >= 0.0)) {
                throw new IllegalArgumentException("Trabalho invalido: " + id);
            }
        }
    }

    /** Proximo lote que a entrada atual permite, sem consumir nada. */
    Optional<Job> next();

    /** Verdadeiro se o resultado cabe na saida. */
    boolean hasRoom(Job job);

    /** Motivo proprio para recusar o lote (ferramenta, precisao); vazio se aceita. */
    default Optional<MachineIssue> refusal(Job job) {
        return Optional.empty();
    }

    /** Consome a entrada e entrega a saida; so chamado logo apos {@link #next} e {@link #hasRoom}. */
    void complete(Job job);
}
