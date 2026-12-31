package com.mechanica.structures.vehicle;

/**
 * Rotor montado no cubo, pa por pa. O tamanho sai das pas: o disco vai da ponta de uma a ponta da outra, e cada pa a mais
 * aguenta mais potencia.
 *
 * @param blades de 2 a 6
 * @param reversed gira ao contrario: dois rotores, um de cada jeito, anulam a torcao um do outro
 */
public record RotorSpec(int blades, Blade blade, boolean reversed) implements PartSpec, Rotor {
    public static final int MIN_BLADES = 2;
    public static final int MAX_BLADES = 6;
    /** O cubo ocupa o bloco do meio (m). */
    private static final double HUB = 1.0;
    private static final double HUB_KG = 25.0;

    /** Tipos de pa. */
    public enum Blade {
        /** Madeira: curta, para rotor de cauda e helicoptero pequeno. */
        WOOD(2, 0.06, 12.0, 45_000.0),
        /** Aco: o rotor de um helicoptero comum. */
        STEEL(4, 0.055, 55.0, 120_000.0),
        /** Composto: longa e leve para o tamanho, para helicoptero grande. */
        COMPOSITE(6, 0.05, 70.0, 220_000.0),
        /** Gigante: doze blocos, de helicoptero de carga pesada, para os motores fortes. Seis fazem um rotor de 25 m e 9 MW. */
        GIANT(12, 0.035, 600.0, 1_500_000.0);

        private final int length;
        private final double chordRatio;
        private final double massKg;
        private final double maxWatts;

        Blade(int length, double chordRatio, double massKg, double maxWatts) {
            this.length = length;
            this.chordRatio = chordRatio;
            this.massKg = massKg;
            this.maxWatts = maxWatts;
        }

        /** Do cubo a ponta (blocos). */
        public int length() {
            return length;
        }

        /** Largura da pa em relacao ao disco. */
        public double chordRatio() {
            return chordRatio;
        }

        public double massKg() {
            return massKg;
        }
    }

    public RotorSpec {
        if (blades < MIN_BLADES || blades > MAX_BLADES || blade == null) {
            throw new IllegalArgumentException("Rotor invalido: " + blades + " pas de " + blade);
        }
    }

    @Override
    public double diameterMeters() {
        return HUB + 2.0 * blade.length;
    }

    @Override
    public double maxWatts() {
        return blades * blade.maxWatts;
    }

    @Override
    public double massKg() {
        return HUB_KG + blades * blade.massKg;
    }

    @Override
    public boolean marine() {
        return false;
    }

    @Override
    public boolean single() {
        return true;
    }
}
