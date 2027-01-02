package com.mechanica.backpack;

/**
 * As cinco geracoes da mochila. O armazenamento e o mesmo em todas (45 + 5 compartimentos); a geracao libera os espacos de
 * melhoria, alivia a estrutura e pede um peitoral a altura, porque a mochila pendura no quadro dele.
 *
 * <ul>
 *   <li>MK-I, primitiva: estrutura de aco e couro, so armazenamento, um espaco de melhoria.</li>
 *   <li>MK-II, industrial: barramento eletrico e painel; dois espacos; pede peitoral MK-II.</li>
 *   <li>MK-III, avancada: controlador de motor, quadro de veridium; tres espacos; peitoral MK-III.</li>
 *   <li>MK-IV, alta tecnologia: zenithium e bobinas de alta resistencia; quatro espacos; peitoral MK-IV.</li>
 *   <li>MK-V, experimental: nucleo de plasma e hastes de eter; cinco espacos; ainda no peitoral MK-IV (o ultimo).</li>
 * </ul>
 * As anteriores continuam uteis: levam tudo, so com menos melhorias e mais peso.
 */
public enum BackpackGeneration {
    MK1(9.0, 1, 1),
    MK2(10.0, 2, 2),
    MK3(8.5, 3, 3),
    MK4(7.5, 4, 4),
    MK5(7.0, 5, 4);

    private final double frameKg;
    private final int upgradeSlots;
    private final int chestGeneration;

    BackpackGeneration(double frameKg, int upgradeSlots, int chestGeneration) {
        this.frameKg = frameKg;
        this.upgradeSlots = upgradeSlots;
        this.chestGeneration = chestGeneration;
    }

    /** Geracao pelo numero (1 a 5); fora disso, a mais proxima. */
    public static BackpackGeneration of(int level) {
        return values()[Math.clamp(level, 1, 5) - 1];
    }

    public int level() {
        return ordinal() + 1;
    }

    public BackpackGeneration next() {
        return this == MK5 ? null : values()[ordinal() + 1];
    }

    /** Peso da estrutura vazia (kg). */
    public double frameKg() {
        return frameKg;
    }

    /** Quantos dos cinco espacos de melhoria estao liberados. */
    public int upgradeSlots() {
        return upgradeSlots;
    }

    /** Geracao minima do peitoral que aguenta a mochila. */
    public int chestGeneration() {
        return chestGeneration;
    }

    public boolean fits(int chestLevel) {
        return chestLevel >= chestGeneration;
    }

    public String label() {
        return "MK-" + switch (this) {
            case MK1 -> "I";
            case MK2 -> "II";
            case MK3 -> "III";
            case MK4 -> "IV";
            case MK5 -> "V";
        };
    }
}
