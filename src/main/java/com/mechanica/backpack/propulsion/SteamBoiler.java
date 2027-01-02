package com.mechanica.backpack.propulsion;

/**
 * A mini caldeira: agua aquecida por uma fornalha de combustivel solido. A pressao e a de saturacao da agua na temperatura
 * (equacao de Antoine), entao a caldeira precisa aquecer antes de dar empuxo e perde pressao enquanto empurra.
 *
 * <p>O empuxo sai de uma turbina de vapor que gira duas ventoinhas traseiras: cada newton tira {@link #HEAT_PER_NEWTON} W de
 * calor da caldeira, e esse calor sai como vapor (a agua vai embora com o calor latente). Com 130 kg nas costas o pairar pede
 * ~34 kW, mais que a fornalha da (30 kW): a pressao cai devagar e volta quando o jogador pousa.
 *
 * <p>Seguranca: a valvula abre a {@link #VALVE_BAR} bar e solta vapor (agua) em vez de deixar a temperatura subir, e a
 * fornalha apaga se a caldeira secar.
 */
public final class SteamBoiler {
    private SteamBoiler() {}

    public static final double WATER_MAX = 5.0;
    public static final double METAL_J_PER_K = 8_000.0;
    public static final double WATER_J_PER_KG_K = 4_186.0;
    public static final double LATENT = 2.26e6;
    /** Fornalha: calor que entra na agua (W) e rendimento sobre o combustivel. */
    public static final double BURNER_W = 30_000.0;
    public static final double BURNER_EFFICIENCY = 0.7;
    /** Calor do combustivel solido por tick de queima do jogo (J): carvao (1600) da 12,8 MJ. */
    public static final double J_PER_BURN_TICK = 8_000.0;
    public static final double LOSS_W_PER_K = 12.0;
    public static final double HEAT_PER_NEWTON = 27.0;
    public static final double MIN_BAR = 2.0;
    /** Pressao de empuxo total; acima dela a caldeira so guarda calor para o voo. */
    public static final double RATED_BAR = 6.0;
    public static final double VALVE_BAR = 12.0;
    /** Temperatura em que a valvula abre (K). */
    public static final double VALVE_K = kelvinAt(VALVE_BAR);

    /** Pressao absoluta de saturacao (bar) a esta temperatura. */
    public static double bar(double kelvin) {
        double c = kelvin - 273.15;
        double mmHg = c < 100.0 ? Math.pow(10.0, 8.07131 - 1730.63 / (233.426 + c)) : Math.pow(10.0, 8.14019 - 1810.94 / (244.485 + c));
        return mmHg / 750.06;
    }

    /** Temperatura de saturacao (K) a esta pressao (bar), acima de 1 bar. */
    public static double kelvinAt(double bar) {
        double mmHg = bar * 750.06;
        return 1810.94 / (8.14019 - Math.log10(mmHg)) - 244.485 + 273.15;
    }

    /** Fracao do empuxo maximo que a pressao permite: nada abaixo de 2 bar, tudo a partir de 6 bar. */
    public static double pressureFactor(double bar) {
        return bar < MIN_BAR ? 0.0 : Math.clamp((bar - 1.5) / (RATED_BAR - 1.5), 0.0, 1.0);
    }

    /** Empuxo que a caldeira pode dar agora (N). */
    public static double available(PropulsionState s, double maxThrust) {
        return s.water() <= 0.0 ? 0.0 : maxThrust * pressureFactor(bar(s.boilerK()));
    }

    /** Capacidade termica da caldeira com a agua dentro (J/K). */
    static double capacity(double water) {
        return METAL_J_PER_K + water * WATER_J_PER_KG_K;
    }

    /**
     * Um passo.
     *
     * @param thrust empuxo pedido (N), ja limitado por {@link #available}
     * @param burner a fornalha esta acesa (tem calor de combustivel)
     */
    public static PropulsionState step(PropulsionState s, double thrust, boolean burner, double dt) {
        // corte por falta de agua: a fornalha apaga com a caldeira seca
        double heatIn = burner && s.burnJ() > 0.0 && s.water() > 0.0 ? Math.min(BURNER_W, s.burnJ() * BURNER_EFFICIENCY / dt) : 0.0;
        double burn = s.burnJ() - heatIn * dt / BURNER_EFFICIENCY;
        double out = thrust > 0.0 && s.water() > 0.0 ? thrust * HEAT_PER_NEWTON : 0.0;
        double loss = LOSS_W_PER_K * (s.boilerK() - PropulsionState.AMBIENT);
        double water = s.water() - out * dt / LATENT;
        double heat = (heatIn - out - loss) * dt;
        double k = s.boilerK() + (water > 0.0 ? heat / capacity(water) : heat / METAL_J_PER_K);
        if (k > VALVE_K && water > 0.0) { // a valvula de seguranca solta o excesso como vapor
            double extra = (k - VALVE_K) * capacity(water);
            water -= extra / LATENT;
            k = VALVE_K;
        }
        k = Math.min(k, VALVE_K);
        return new PropulsionState(Math.max(0.0, water), Math.max(PropulsionState.AMBIENT - 30.0, k), Math.max(0.0, burn), s.tankKg(), s.tankLhv(), s.engineK(), s.spool());
    }
}
