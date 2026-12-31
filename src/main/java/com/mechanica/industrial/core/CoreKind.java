package com.mechanica.industrial.core;

import java.util.Locale;

/**
 * Tipo do nucleo, pelo bloco de nucleo usado.
 *
 * @param watts potencia que cada bloco de nucleo tira do combustivel (W)
 * @param efficiency parte que vira forca ou eletricidade
 * @param joulesPerItem energia de cada item de combustivel (J)
 */
public enum CoreKind {
    /** Celula de hidrogenio: converte o gas direto, sem chama. Gasta cilindros de hidrogenio. */
    HYDROGEN(36_000.0, 0.55, 60.0e6, 0.0),
    /** Nucleo experimental de fluxo: muita forca, mas instavel; pede um estabilizador por nucleo. */
    FLUX(100_000.0, 0.80, 200.0e6, 1.0),
    /** Nucleo de eter (ficticio): calor enorme e combustivel que dura muito; meio estabilizador por nucleo. */
    AETHER(300_000.0, 0.35, 3.0e9, 0.5);

    private final double watts;
    private final double efficiency;
    private final double joulesPerItem;
    private final double stabilizersPerCore;

    CoreKind(double watts, double efficiency, double joulesPerItem, double stabilizersPerCore) {
        this.watts = watts;
        this.efficiency = efficiency;
        this.joulesPerItem = joulesPerItem;
        this.stabilizersPerCore = stabilizersPerCore;
    }

    public double watts() {
        return watts;
    }

    public double efficiency() {
        return efficiency;
    }

    public double joulesPerItem() {
        return joulesPerItem;
    }

    public double stabilizersPerCore() {
        return stabilizersPerCore;
    }

    /** Instaveis precisam de controle de seguranca. */
    public boolean unstable() {
        return stabilizersPerCore > 0.0;
    }

    public String translationKey() {
        return "core.mechanica.kind." + name().toLowerCase(Locale.ROOT);
    }
}
