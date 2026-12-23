package com.mechanica.industrial.metallurgy;

/** Tamanho dos itens de metal. */
public final class MetalUnits {
    /**
     * Volume de um lingote (m³): cerca de 0,9 kg de ferro. Aqui vale o peso de um lingote de verdade, e nao o do bloco de 1 m³:
     * derreter 9 toneladas para fazer uma ferramenta nao teria graca nem combustivel que desse conta.
     */
    public static final double INGOT_VOLUME = 1.0 / 9000.0;

    private MetalUnits() {}

    /** Massa de tantos lingotes de um material (kg). */
    public static double kilograms(double ingots, double density) {
        return ingots * INGOT_VOLUME * density;
    }
}
