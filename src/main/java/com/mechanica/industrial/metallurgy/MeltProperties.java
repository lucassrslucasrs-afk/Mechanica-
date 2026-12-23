package com.mechanica.industrial.metallurgy;

import com.mechanica.materials.MaterialDefinition;
import java.util.Optional;

/**
 * Comportamento de um material no cadinho.
 *
 * @param specificHeat J/(kg·K), igual para solido e liquido
 * @param meltingKelvin infinito = nao derrete; so se dissolve em outro metal (carvao, redstone)
 * @param latentHeat calor para derreter 1 kg depois de chegar la (J/kg)
 */
public record MeltProperties(double specificHeat, double meltingKelvin, double latentHeat) {
    /** Chaves nas propriedades do material (JSON do Modulo 06). */
    public static final String MELTING_POINT = "melting_point";
    public static final String LATENT_HEAT = "latent_heat";

    public MeltProperties {
        if (!(specificHeat > 0.0) || !Double.isFinite(specificHeat) || !(meltingKelvin > 0.0)
                || !(latentHeat >= 0.0) || !Double.isFinite(latentHeat) || (Double.isFinite(meltingKelvin) && latentHeat == 0.0)) {
            throw new IllegalArgumentException("Propriedades de fusao invalidas");
        }
    }

    public boolean melts() {
        return Double.isFinite(meltingKelvin);
    }

    /** Vazio se o material nao tem propriedades fisicas. */
    public static Optional<MeltProperties> of(MaterialDefinition m) {
        return m.physical().map(p -> new MeltProperties(p.specificHeat(), m.properties().getOrDefault(MELTING_POINT, Double.POSITIVE_INFINITY),
                m.properties().getOrDefault(LATENT_HEAT, 0.0)));
    }
}
