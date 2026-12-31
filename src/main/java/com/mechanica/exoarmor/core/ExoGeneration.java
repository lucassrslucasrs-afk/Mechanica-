package com.mechanica.exoarmor.core;

/**
 * As quatro geracoes da exoarmadura. A peca e a mesma; a geracao troca o material das chapas, os atuadores e a eletronica, e
 * com isso os numeros de verdade: armadura, estrutura, massa, torque, rendimento e consumo.
 *
 * <p>Balanceamento (cada passo vale o material que custa):
 * <ul>
 *   <li>MK-I, aco e ferro: a base, os numeros das pecas.</li>
 *   <li>MK-II, aco refinado com cobre: motores eletricos melhores (84%), chapas 15% mais protetoras e 25% mais duras.</li>
 *   <li>MK-III, veridium: liga de aco com netherita, ~25% mais leve que o aco pela resistencia; 60% mais torque com motores
 *   de ima melhor (88%).</li>
 *   <li>MK-IV, zenithium: a liga mais forte e leve do mod; atuadores de duas vezes o torque, 92% de rendimento, eletronica com
 *   gerenciamento que gasta 40% menos, recuperacao 25% maior e um espaco de modulo a mais em cada peca.</li>
 * </ul>
 */
public enum ExoGeneration {
    MK1(1.00, 1.00, 1.00, 1.00, 0.80, 1.00, 1.00, 0),
    MK2(1.15, 1.25, 0.95, 1.25, 0.84, 0.90, 1.00, 0),
    MK3(1.35, 1.60, 0.85, 1.60, 0.88, 0.75, 1.10, 0),
    MK4(1.60, 2.00, 0.75, 2.00, 0.92, 0.60, 1.25, 1);

    private final double armor;
    private final double structure;
    private final double mass;
    private final double torque;
    private final double motorEfficiency;
    private final double electronics;
    private final double regen;
    private final int extraSlots;

    ExoGeneration(double armor, double structure, double mass, double torque, double motorEfficiency, double electronics, double regen, int extraSlots) {
        this.armor = armor;
        this.structure = structure;
        this.mass = mass;
        this.torque = torque;
        this.motorEfficiency = motorEfficiency;
        this.electronics = electronics;
        this.regen = regen;
        this.extraSlots = extraSlots;
    }

    /** Geracao pelo numero (1 a 4); fora disso, a mais proxima. */
    public static ExoGeneration of(int level) {
        return values()[Math.clamp(level, 1, 4) - 1];
    }

    public int level() {
        return ordinal() + 1;
    }

    public ExoGeneration next() {
        return this == MK4 ? null : values()[ordinal() + 1];
    }

    public String label() {
        return "MK-" + switch (this) {
            case MK1 -> "I";
            case MK2 -> "II";
            case MK3 -> "III";
            case MK4 -> "IV";
        };
    }

    public double armor() {
        return armor;
    }

    public double structure() {
        return structure;
    }

    public double mass() {
        return mass;
    }

    public double torque() {
        return torque;
    }

    public double motorEfficiency() {
        return motorEfficiency;
    }

    public double electronics() {
        return electronics;
    }

    public double regen() {
        return regen;
    }

    public int extraSlots() {
        return extraSlots;
    }

    public int slots(ExoPiece piece) {
        return piece.moduleSlots() + extraSlots;
    }
}
