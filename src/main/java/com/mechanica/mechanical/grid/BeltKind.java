package com.mechanica.mechanical.grid;

/** O que liga dois blocos distantes: duas polias, ou dois cardas. */
public enum BeltKind {
    /** Correia de couro: alcanca longe, mas patina um pouco. */
    BELT(8, 0.95),
    /** Corrente: curta e quase sem perda. */
    CHAIN(4, 0.98),
    /** Barras de carda: ver {@link DriveBar}. */
    BAR(5, 0.99),
    REINFORCED_BAR(10, 0.985),
    HEAVY_BAR(15, 0.98);

    private static final double PLANE_TOLERANCE = 1.0e-9;

    /** O que impede uma ligacao. */
    public enum Problem {
        NONE,
        /** As polias nao giram no mesmo plano. */
        NOT_ALIGNED,
        TOO_FAR
    }

    private final int reach;
    private final double efficiency;

    BeltKind(int reach, double efficiency) {
        this.reach = reach;
        this.efficiency = efficiency;
    }

    /** Verdadeiro para uma barra rigida entre cardas; falso para o que envolve polias. */
    public boolean bar() {
        return this != BELT && this != CHAIN;
    }

    /** Distancia maxima entre os centros (blocos). */
    public int reach() {
        return reach;
    }

    public double efficiency() {
        return efficiency;
    }

    /**
     * @param alongAxis distancia na direcao dos eixos
     * @param across distancia no plano das polias
     */
    public Problem check(boolean sameAxis, double alongAxis, double across) {
        if (!sameAxis || Math.abs(alongAxis) > PLANE_TOLERANCE || across < 1.0) {
            return Problem.NOT_ALIGNED;
        }
        return across > reach ? Problem.TOO_FAR : Problem.NONE;
    }

    /** Itens gastos: uma correia inteira, ou um elo de corrente por bloco. */
    public int cost(double across) {
        return this == CHAIN ? (int) Math.ceil(across) : 1;
    }
}
