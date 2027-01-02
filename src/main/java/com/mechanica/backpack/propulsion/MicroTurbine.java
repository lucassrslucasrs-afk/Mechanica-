package com.mechanica.backpack.propulsion;

/**
 * A micro turbina a combustivel liquido. Consumo especifico de 0,08 kg por newton-hora com combustivel de 43 MJ/kg (o pairar
 * com 130 kg gasta um galao de 3 kg em ~1 min e meio); combustivel mais fraco gasta mais. Ela nao responde na hora: a rotacao
 * segue o pedido com constante de tempo de 0,8 s. A cada newton ela esquenta; passando de 700 K a protecao limita a 60% ate
 * esfriar abaixo de 600 K.
 */
public final class MicroTurbine {
    private MicroTurbine() {}

    public static final double TSFC = 0.08 / 3600.0;
    public static final double REFERENCE_LHV = 43.0e6;
    public static final double TANK_KG = 3.0;
    public static final double SPOOL_TAU = 0.8;
    /** Aquece 40 K/s a toda e troca 8% da diferenca com o ar por segundo: parada a toda, passaria de 790 K. */
    public static final double HEAT_K_PER_S = 40.0;
    public static final double COOLING = 0.08;
    public static final double LIMIT_K = 700.0;
    public static final double RESUME_K = 600.0;
    public static final double LIMITED = 0.6;

    /** Teto da rotacao agora: com a turbina quente, 60%. */
    public static double ceiling(PropulsionState s, boolean limited) {
        return limited ? LIMITED : 1.0;
    }

    /** A protecao termica continua ligada? Liga acima de 700 K, desliga abaixo de 600 K. */
    public static boolean limited(PropulsionState s, boolean was) {
        return was ? s.engineK() > RESUME_K : s.engineK() > LIMIT_K;
    }

    /** Combustivel gasto para um empuxo por um tempo (kg). */
    public static double fuel(double thrust, double lhv, double dt) {
        return thrust * TSFC * (REFERENCE_LHV / lhv) * dt;
    }

    /** Empuxo que sai agora (N) com a rotacao atual. */
    public static double thrust(PropulsionState s, double maxThrust) {
        return s.tankKg() <= 0.0 ? 0.0 : maxThrust * s.spool();
    }

    /**
     * Um passo: a rotacao vai atras do pedido (ate o teto), o empuxo sai da rotacao, gasta combustivel e esquenta.
     *
     * @param want fracao pedida (0 a 1)
     * @return estado novo; o empuxo do passo e {@link #thrust} do estado novo
     */
    public static PropulsionState step(PropulsionState s, double want, double maxThrust, boolean limited, double dt) {
        double target = s.tankKg() <= 0.0 ? 0.0 : Math.min(Math.clamp(want, 0.0, 1.0), ceiling(s, limited));
        double spool = target + (s.spool() - target) * Math.exp(-dt / SPOOL_TAU);
        double thrust = s.tankKg() <= 0.0 ? 0.0 : maxThrust * spool;
        double tank = Math.max(0.0, s.tankKg() - fuel(thrust, s.tankLhv(), dt));
        double k = s.engineK() + (HEAT_K_PER_S * spool * spool - COOLING * (s.engineK() - PropulsionState.AMBIENT)) * dt;
        return new PropulsionState(s.water(), s.boilerK(), s.burnJ(), tank, s.tankLhv(), k, tank <= 0.0 ? 0.0 : spool);
    }
}
