package com.mechanica.industrial.machining;

import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.materials.PhysicalProperties;
import java.util.Optional;

/**
 * Regras da usinagem. Precisao custa tempo: se a peca pede mais do que a maquina da a toda velocidade, ela avanca mais
 * devagar, ate um limite. Maquina gasta e ferramenta gasta erram mais.
 */
public final class MachiningMath {
    /** Diferenca minima de dureza para a ferramenta cortar em vez de se destruir (Mohs). */
    public static final double HARDNESS_MARGIN = 1.0;
    /** Avanco mais lento, em relacao ao normal. */
    public static final double MIN_FEED = 0.2;
    /** Energia de corte por volume, em relacao a resistencia a tracao: ~2,6 J/mm³ para aco. */
    private static final double SPECIFIC_ENERGY = 4.0;
    /** Material mole quase nao gasta a ferramenta; quase tao duro quanto ela, gasta muito. */
    private static final double WEAR_EXPONENT = 4.0;
    private static final double PASCALS = 1.0e6;
    private static final double CUBIC_METERS = 1.0e-6;
    /** Quanto o desgaste total multiplica o erro: maquina no fim da vida erra 3 vezes mais, ferramenta 2 vezes. */
    private static final double MACHINE_WEAR_ERROR = 2.0;
    private static final double TOOL_WEAR_ERROR = 1.0;

    private MachiningMath() {}

    /**
     * Condicao da ferramenta montada.
     *
     * @param tool nulo = sem ferramenta
     * @param wear de 0 (nova) a 1
     */
    public record Mounted(CuttingTool tool, double wear) {
        public static final Mounted NONE = new Mounted(null, 0.0);

        public Mounted {
            if (!(wear >= 0.0 && wear <= 1.0)) {
                throw new IllegalArgumentException("Desgaste de ferramenta fora de [0, 1]: " + wear);
            }
        }
    }

    /** Erro (mm) a toda velocidade. */
    public static double toleranceAtFullFeed(MachineTool machine, Mounted mounted, double machineWear) {
        double error = machine.toleranceMillimeters() * (1.0 + MACHINE_WEAR_ERROR * machineWear);
        return machine.cuts() ? error * mounted.tool().finish() * (1.0 + TOOL_WEAR_ERROR * mounted.wear()) : error;
    }

    /** Avanco que respeita a tolerancia, de 0 a 1; pode sair abaixo de {@link #MIN_FEED}, que nao e possivel. */
    static double feed(MachineTool machine, MachiningDefinition d, Mounted mounted, double machineWear) {
        return Math.min(1.0, d.toleranceMillimeters() / toleranceAtFullFeed(machine, mounted, machineWear));
    }

    /** Por que nao da para fazer agora, ou vazio. */
    public static Optional<MachineIssue> refusal(MachineTool machine, MachiningDefinition d, PhysicalProperties material, Mounted mounted,
                                                 double machineWear) {
        if (machine.cuts()) {
            if (mounted.tool() == null) {
                return Optional.of(MachineIssue.of(MachineIssue.Kind.NO_TOOL));
            }
            if (mounted.tool().hardness() < material.hardness() + HARDNESS_MARGIN) {
                return Optional.of(MachineIssue.of(MachineIssue.Kind.TOOL_TOO_SOFT));
            }
        }
        return feed(machine, d, mounted, machineWear) < MIN_FEED ? Optional.of(MachineIssue.of(MachineIssue.Kind.TOO_IMPRECISE)) : Optional.empty();
    }

    /**
     * Lote. Avanco lento gasta mais energia pelo mesmo corte: cavaco fino rende menos.
     *
     * @param material nulo na montadora
     */
    public static MachineWork.Job job(String id, MachineTool machine, MachiningDefinition d, PhysicalProperties material, Mounted mounted,
                                      double machineWear) {
        double joules = machine.cuts() ? SPECIFIC_ENERGY * material.tensileStrength() * PASCALS * d.removedCubicCentimeters() * CUBIC_METERS : d.joules();
        boolean possible = refusal(machine, d, material, mounted, machineWear).isEmpty();
        return new MachineWork.Job(id, Math.max(1.0, joules / (possible ? feed(machine, d, mounted, machineWear) : 1.0)), 0.0, 0.0);
    }

    /** Desgaste da ferramenta num lote, em pontos de durabilidade (1 = 1 cm³ de um material tao duro quanto ela). */
    public static double toolDamage(MachineTool machine, MachiningDefinition d, PhysicalProperties material, CuttingTool tool) {
        if (!machine.cuts()) {
            return 0.0;
        }
        return d.removedCubicCentimeters() * Math.pow(material.hardness() / tool.hardness(), WEAR_EXPONENT);
    }
}
