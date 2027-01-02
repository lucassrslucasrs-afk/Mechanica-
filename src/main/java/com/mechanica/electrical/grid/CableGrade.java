package com.mechanica.electrical.grid;

/**
 * Tipos de cabo. O que muda e a resistencia por bloco, a corrente que aguenta para sempre e quanto calor derrete o cabo. Os
 * numeros sao os do cabo de cobre do jogo (um pouco pior que o real, para a distancia pesar) escalados pela secao e pelo metal.
 */
public enum CableGrade {
    /** Cabo elétrico comum: cobre com capa. */
    COPPER(0.003, 150.0, 175_000.0, false, false),
    /** Fio de cobre fino, sem capa grossa: barato, pouca corrente, esquenta rapido. */
    THIN(0.009, 40.0, 16_000.0, false, false),
    /** Blindado: o mesmo cobre com capa de chumbo e aco. Vai debaixo d'agua e enterrado, aguenta explosao e fogo. */
    ARMORED(0.003, 150.0, 175_000.0, true, false),
    /** Alta tensao: aluminio com alma de aco, grosso e sem capa. Pouca perda, muita corrente; encostar da choque. */
    HIGH_VOLTAGE(0.0012, 400.0, 1_400_000.0, false, true),
    /** Cabo aereo entre postes, por metro: aluminio nu, longe do chao. */
    AERIAL(0.0015, 250.0, 600_000.0, false, true);

    private final double ohmsPerBlock;
    private final double amperes;
    private final double melt;
    private final boolean armored;
    private final boolean bare;

    CableGrade(double ohmsPerBlock, double amperes, double melt, boolean armored, boolean bare) {
        this.ohmsPerBlock = ohmsPerBlock;
        this.amperes = amperes;
        this.melt = melt;
        this.armored = armored;
        this.bare = bare;
    }

    /** Ida e volta, por bloco (ohm). */
    public double ohmsPerBlock() {
        return ohmsPerBlock;
    }

    /** Corrente que aguenta para sempre (A). */
    public double amperes() {
        return amperes;
    }

    /** Aquecimento que derrete (A²·s acima do limite). */
    public double melt() {
        return melt;
    }

    public boolean armored() {
        return armored;
    }

    /** Condutor exposto: da choque em quem encosta com corrente passando. */
    public boolean bare() {
        return bare;
    }

    /**
     * Dano de choque por meio segundo encostado (meio coracao = 1), pela tensao: abaixo de 50 V nao sente.
     *
     * @param volts tensao do cabo
     */
    public static float shock(double volts) {
        return volts < 50.0 ? 0.0F : (float) Math.min(12.0, 1.0 + volts / 60.0);
    }
}
