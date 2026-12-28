package com.mechanica.structures.vehicle;

import com.mechanica.physics.collision.Terrain;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Modelos de roda e pneu. Os tres primeiros sao a roda simples, que vem com o cubo, muda de tamanho com um clique e nao se gasta; os
 * outros sao itens que se encaixam nela. A ordem nao muda: ela esta guardada nos blocos.
 */
public enum Tire {
    PLAIN_SMALL(Family.PLAIN, 1, 0.31, 25, 0.020, 9000, 200, 0, 0.0, 1.4, 1.4, 1.4, 0.9, 0.9),
    PLAIN_MEDIUM(Family.PLAIN, 2, 0.44, 70, 0.016, 14_000, 200, 0, 0.0, 1.4, 1.4, 1.4, 0.95, 0.95),
    PLAIN_LARGE(Family.PLAIN, 3, 0.56, 160, 0.013, 40_000, 200, 0, 0.0, 1.4, 1.4, 1.4, 1.0, 1.0),

    /** Aro de aco: rola facil e nao se gasta quase nada, mas escorrega. */
    METAL(Family.INDUSTRIAL, 1, 0.25, 70, 0.006, 8000, 60, 800, 0.0, 0.8, 1.1, 1.0, 0.6, 0.5),
    SOLID_RUBBER(Family.INDUSTRIAL, 1, 0.31, 50, 0.015, 7000, 50, 400, 0.005, 1.5, 1.55, 1.35, 0.75, 0.75),
    REINFORCED(Family.INDUSTRIAL, 2, 0.5, 180, 0.014, 16_000, 70, 500, 0.01, 1.5, 1.8, 1.45, 0.85, 0.85),
    FORKLIFT(Family.INDUSTRIAL, 1, 0.44, 60, 0.016, 9000, 35, 360, 0.005, 1.75, 1.45, 1.1, 0.55, 0.55),

    ROAD(Family.ROAD, 1, 0.31, 20, 0.012, 1500, 160, 120, 0.03, 1.6, 1.35, 1.4, 0.7, 0.7),
    SPORT(Family.ROAD, 1, 0.44, 18, 0.014, 1100, 210, 50, 0.02, 2.0, 1.4, 1.3, 0.55, 0.6),
    HIGH_SPEED(Family.ROAD, 1, 0.31, 16, 0.008, 1000, 320, 90, 0.01, 1.6, 1.2, 1.1, 0.5, 0.5),
    OFF_ROAD(Family.ROAD, 2, 0.56, 60, 0.018, 3000, 130, 120, 0.06, 1.35, 1.5, 1.7, 1.4, 1.25),

    FARM_NARROW(Family.FARM, 2, 0.31, 90, 0.022, 3500, 50, 160, 0.04, 1.2, 1.25, 1.6, 1.55, 0.95),
    FARM_WIDE(Family.FARM, 2, 0.81, 140, 0.024, 5000, 50, 160, 0.05, 1.2, 1.25, 1.6, 1.5, 1.45),
    DEEP_TREAD(Family.FARM, 3, 0.69, 260, 0.030, 9000, 40, 140, 0.05, 1.1, 1.3, 1.75, 1.85, 1.3),
    HEAVY_FARM(Family.FARM, 3, 0.94, 340, 0.026, 16_000, 45, 220, 0.05, 1.25, 1.35, 1.65, 1.65, 1.4),

    QUARRY(Family.MINING, 3, 0.94, 450, 0.016, 45_000, 65, 300, 0.04, 1.4, 1.6, 1.5, 1.1, 1.15),
    ARMORED(Family.MINING, 3, 0.94, 600, 0.018, 60_000, 55, 600, 0.02, 1.4, 1.8, 1.5, 1.05, 1.1),
    EXTREME(Family.MINING, 4, 1.25, 1200, 0.020, 110_000, 45, 500, 0.03, 1.4, 1.65, 1.5, 1.1, 1.2),

    // esteiras: as medidas valem para cada roda delas, e o diametro e a altura da volta
    LIGHT_RUBBER_TRACK(Family.TRACK, 1, 0.38, 40, 0.022, 3000, 60, 250, 0.02, 1.5, 1.2, 1.5, 1.5, 1.4),
    REINFORCED_RUBBER_TRACK(Family.TRACK, 2, 0.5, 90, 0.026, 8000, 50, 350, 0.02, 1.5, 1.35, 1.6, 1.6, 1.5),
    STEEL_TRACK(Family.TRACK, 2, 0.5, 160, 0.032, 14_000, 45, 600, 0.0, 1.0, 1.45, 1.7, 1.7, 1.55),
    HEAVY_STEEL_TRACK(Family.TRACK, 2, 0.62, 280, 0.038, 28_000, 35, 900, 0.0, 1.0, 1.55, 1.75, 1.7, 1.5),
    MINING_TRACK(Family.TRACK, 2, 0.75, 420, 0.042, 50_000, 25, 1500, 0.0, 1.0, 1.8, 1.7, 1.65, 1.5),
    WIDE_TRACK(Family.TRACK, 2, 0.94, 260, 0.040, 16_000, 30, 500, 0.0, 1.0, 1.35, 1.75, 2.0, 2.0),
    NARROW_TRACK(Family.TRACK, 1, 0.25, 60, 0.020, 6000, 70, 500, 0.0, 1.1, 1.35, 1.55, 1.25, 1.1),
    MODULAR_TRACK(Family.TRACK, 2, 0.62, 220, 0.034, 20_000, 40, 800, 0.0, 1.35, 1.5, 1.65, 1.65, 1.5),
    HIGH_GRIP_TRACK(Family.TRACK, 2, 0.62, 240, 0.045, 16_000, 30, 250, 0.0, 0.9, 1.9, 2.0, 1.95, 1.7);

    /** Grupos: os de trabalho pesado aguentam pedra. */
    public enum Family {
        PLAIN,
        INDUSTRIAL,
        ROAD,
        FARM,
        MINING,
        TRACK
    }

    /** So os pneus, sem as esteiras. */
    public static final List<Tire> TIRES = Arrays.stream(values()).filter(t -> t.family != Family.TRACK).toList();
    public static final List<Tire> TRACKS = Arrays.stream(values()).filter(t -> t.family == Family.TRACK).toList();
    /** Pneu careca: a partir daqui o painel avisa. */
    public static final double WORN = 0.8;
    private static final double KMH = 1.0 / 3.6;
    private static final double KM = 1000.0;
    private static final double TON = 1000.0;
    /** Aderencia que sobra gasto de todo. */
    private static final double BALD = 0.5;
    /** Peso por area de contato (kg/m2) em que o pneu ja afunda como um estreito; e os limites disso. */
    private static final double SOFT_PRESSURE = 4000.0;
    private static final double LEAST_SINK = 0.15;
    private static final double MOST_SINK = 1.6;
    /** Quanto a resistencia cresce para cada vez a mais de peso, e com o quadrado da velocidade acima da recomendada. */
    private static final double OVERLOAD_DRAG = 2.0;
    private static final double SPEED_DRAG = 0.05;
    private static final double GRAVITY = 9.80665;
    /** Pedra gasta os pneus de trabalho pesado como uma estrada. */
    private static final double TOUGH = 1.0;
    /** Escorregar um metro gasta como rolar tantos. */
    private static final double SKID = 25.0;

    private final Family family;
    private final int diameter;
    private final double width;
    private final double massKg;
    private final double rolling;
    private final double capacityKg;
    private final double topSpeed;
    private final double lifeMeters;
    private final double squash;
    private final double[] grip;

    /**
     * @param width m
     * @param rolling parte do peso que o segura em chao firme
     * @param capacityKg peso que aguenta
     * @param topSpeedKmh velocidade recomendada
     * @param lifeKm quanto dura numa estrada, carregado ate o limite; 0 = nao se gasta
     * @param squash quanto amassa sob o peso normal (m): amacia a viagem
     * @param grip aderencia em cada {@link Terrain}
     */
    Tire(Family family, int diameter, double width, double massKg, double rolling, double capacityKg, double topSpeedKmh, double lifeKm, double squash, double... grip) {
        this.family = family;
        this.diameter = diameter;
        this.width = width;
        this.massKg = massKg;
        this.rolling = rolling;
        this.capacityKg = capacityKg;
        this.topSpeed = topSpeedKmh * KMH;
        this.lifeMeters = lifeKm * KM;
        this.squash = squash;
        this.grip = grip;
    }

    public static Tire plain(WheelSize size) {
        return values()[size.ordinal()];
    }

    /** A roda simples, sem pneu encaixado. */
    public boolean isPlain() {
        return family == Family.PLAIN;
    }

    /** E uma esteira, e nao um pneu. */
    public boolean track() {
        return family == Family.TRACK;
    }

    public Family family() {
        return family;
    }

    /** Nome nos arquivos. */
    public String id() {
        return name().toLowerCase(Locale.ROOT) + (track() ? "" : "_tire");
    }

    /** Blocos. */
    public int diameter() {
        return diameter;
    }

    /** m. */
    public double radius() {
        return 0.5 * diameter;
    }

    public double width() {
        return width;
    }

    public double massKg() {
        return massKg;
    }

    public double capacityKg() {
        return capacityKg;
    }

    /** Velocidade recomendada (m/s). */
    public double topSpeed() {
        return topSpeed;
    }

    double squash() {
        return squash;
    }

    /** Resistencia ao rolamento em chao firme, sem sobrecarga. */
    double rolling() {
        return rolling;
    }

    /** Aderencia do pneu novo neste terreno, antes do atrito do bloco. */
    public double grip(Terrain terrain) {
        return grip[terrain.ordinal()];
    }

    /** A maior aderencia que ele consegue. */
    double bestGrip() {
        double best = 0.0;
        for (double g : grip) {
            best = Math.max(best, g);
        }
        return best;
    }

    /** Aderencia com este desgaste e este peso em cima. @param wear de 0 a 1 @param loadNewtons peso */
    double grip(Terrain terrain, double wear, double loadNewtons) {
        double heavy = Math.max(1.0, loadNewtons / GRAVITY / capacityKg);
        return grip(terrain) * (1.0 - (1.0 - BALD) * wear * wear) / Math.pow(heavy, 0.25);
    }

    /** Parte do peso que segura a roda: cresce em chao mole, com peso demais e depressa demais. */
    double rolling(Terrain terrain, double loadNewtons, double speed) {
        double kg = loadNewtons / GRAVITY;
        double sink = terrain.sinking() == 0.0 ? 0.0 : terrain.sinking() * Math.clamp(kg / (width * diameter) / SOFT_PRESSURE, LEAST_SINK, MOST_SINK);
        double over = Math.max(0.0, kg / capacityKg - 1.0);
        double fast = Math.max(0.0, Math.pow(speed / topSpeed, 2) - 1.0);
        return Math.min(0.5, rolling * (1.0 + OVERLOAD_DRAG * over) + sink + SPEED_DRAG * fast);
    }

    /** Desgaste por segundo. @param speed m/s @param skid quanto a borracha escorrega no chao (m/s) */
    double wear(Terrain terrain, double loadNewtons, double speed, double skid) {
        if (lifeMeters == 0.0) {
            return 0.0;
        }
        double load = loadNewtons / GRAVITY / capacityKg;
        double fast = Math.max(1.0, Math.pow(speed / topSpeed, 2));
        boolean tough = family == Family.INDUSTRIAL || family == Family.MINING || family == Family.TRACK;
        double rough = tough ? Math.min(TOUGH, terrain.abrasion()) : terrain.abrasion();
        return rough * (0.4 + 0.6 * load * load) * (fast * speed + SKID * skid * Math.min(1.0, load)) / lifeMeters;
    }

    /** Para textos: t. */
    public double capacityTons() {
        return capacityKg / TON;
    }
}
