package com.mechanica.industrial.processing;

import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.materials.PhysicalProperties;

/** Energia e resistencia de um processo, a partir das propriedades do material. */
public final class ProcessMath {
    /**
     * Fracao da energia real cobrada. Um bloco tem 1 m³: moer toneladas de pedra levaria horas com um motor pequeno. Unico
     * ajuste de gameplay do ritmo, e preserva a proporcao entre materiais e processos.
     */
    public static final double ENERGY_SCALE = 0.01;

    private static final double JOULES_PER_KWH = 3.6e6;
    private static final double KG_PER_TONNE = 1000.0;
    private static final double MICRONS_PER_MM = 1000.0;
    private static final double PASCALS = 1.0e6;
    /** Resistencia a compressao de rocha, em relacao a de tracao. */
    private static final double BRITTLE_COMPRESSION = 10.0;
    /** Resistencia ao corte, em relacao a de tracao. */
    private static final double SHEAR = 0.6;
    /** Parte do volume que as laminas cortam. */
    private static final double CUT_FRACTION = 0.3;
    /** Energia por kg para misturar e para peneirar (J/kg). */
    private static final double STIR_ENERGY = 1000.0;
    private static final double SIFT_ENERGY = 500.0;

    private ProcessMath() {}

    /** Propriedades que interessam ao processo. */
    record Resistance(double density, double hardness, double tensileMegapascals) {
        static Resistance of(ProcessDefinition d, PhysicalProperties material) {
            return material != null ? new Resistance(material.density(), material.hardness(), material.tensileStrength())
                    : new Resistance(d.custom().density(), d.custom().hardness(), d.custom().tensileMegapascals());
        }
    }

    /**
     * Indice de trabalho de Bond (kWh/t), aproximado pela dureza: ~15 para granito e ~5 para carvao, a ordem de grandeza das
     * tabelas.
     */
    static double bondIndex(double hardness) {
        return 2.0 + 2.2 * hardness;
    }

    /** Lei de Bond: energia por kg para reduzir de um tamanho a outro. */
    static double comminution(double hardness, double feedMm, double productMm) {
        double perTonne = 10.0 * bondIndex(hardness) * (1.0 / Math.sqrt(productMm * MICRONS_PER_MM) - 1.0 / Math.sqrt(feedMm * MICRONS_PER_MM));
        return perTonne * JOULES_PER_KWH / KG_PER_TONNE;
    }

    /**
     * Trabalho por lote. A resistencia informada junta tensao e dureza: vale mais que a capacidade da maquina se qualquer uma
     * das duas passar do limite dela.
     *
     * @param id identifica o processo
     * @param material nulo para usar as propriedades do proprio processo
     */
    public static MachineWork.Job job(String id, ProcessKind kind, ProcessDefinition d, PhysicalProperties material) {
        Resistance r = Resistance.of(d, material);
        double mass = r.density * d.volume();
        double tensile = r.tensileMegapascals * PASCALS;
        double stress = switch (kind.method()) {
            case CRUSH -> BRITTLE_COMPRESSION * tensile;
            case SHEAR -> SHEAR * tensile;
            case FORM -> tensile;
            case STIR, SIFT -> 0.0;
        };
        double joules = switch (kind.method()) {
            case CRUSH -> mass * comminution(r.hardness, d.feedMillimeters(), d.productMillimeters());
            case SHEAR -> stress * CUT_FRACTION * d.volume();
            case FORM -> stress * d.strain() * d.volume();
            case STIR -> mass * STIR_ENERGY;
            case SIFT -> mass * SIFT_ENERGY;
        };
        double demand = Math.max(stress / (kind.maxMegapascals() * PASCALS), r.hardness / kind.maxHardness());
        boolean gentle = stress == 0.0; // misturar e peneirar nao quebram nada
        return new MachineWork.Job(id, Math.max(1.0, joules * ENERGY_SCALE), mass, gentle ? 0.0 : demand * kind.spec().strengthPascals());
    }
}
