package com.mechanica.exoarmor.core;

/**
 * Estado de uma peca: integridade estrutural (as chapas e a estrutura, de 0 a 1) e estado dos mecanismos (pistoes,
 * articulacoes, amortecedores, de 0 a 1). A protecao sai da integridade ({@link ExoWear#armor}); o que os mecanismos fazem
 * sai do estado deles. Sao independentes: um tiro amassa a chapa, andar muito gasta os pistoes.
 */
public record ExoCondition(double integrity, double mechanism) {
    public static final ExoCondition NEW = new ExoCondition(1.0, 1.0);

    public ExoCondition {
        if (!Double.isFinite(integrity) || !Double.isFinite(mechanism)) {
            throw new IllegalArgumentException("estado invalido: " + integrity + ", " + mechanism);
        }
        integrity = Math.clamp(integrity, 0.0, 1.0);
        mechanism = Math.clamp(mechanism, 0.0, 1.0);
    }

    public ExoCondition withIntegrity(double value) {
        return new ExoCondition(value, mechanism);
    }

    public ExoCondition withMechanism(double value) {
        return new ExoCondition(integrity, value);
    }

    /** Estrutura destruida: a peca ainda protege um pouco, mas precisa de manutencao. */
    public boolean wrecked() {
        return integrity <= 0.0;
    }

    /** Mecanismo travado: nao amortece nem ajuda mais. */
    public boolean seized() {
        return mechanism <= 0.0;
    }
}
