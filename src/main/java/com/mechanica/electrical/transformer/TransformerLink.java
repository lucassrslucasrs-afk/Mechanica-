package com.mechanica.electrical.transformer;

import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.physics.electrical.SourceModel;

/**
 * Liga um no PRIMARIO a um no SECUNDARIO de uma {@link ElectricalNetwork} por um transformador. Os dois nos devem
 * ser terminais DEDICADOS do transformador (o primario recebe uma carga de potencia constante e o secundario uma
 * fonte), em agrupamentos eletricos diferentes.
 *
 * <p>Modelo (relaxacao): a fonte do secundario tem EMF {@code n·V_primario}; a potencia que ela entrega,
 * {@code P_s}, exige do primario {@code P_p = P_nucleo + P_s + c·P_s²}. O fluxo e unidirecional (primario ->
 * secundario). Acima de {@code tripFactor x nominal} o transformador desliga e o secundario fica sem fonte.
 */
public final class TransformerLink {
    /** Resistencia serie minima do secundario (as perdas reais ficam no modelo de perdas do transformador). */
    static final double SECONDARY_RESISTANCE = 1.0e-6;
    private static final double MIN_PRIMARY_VOLTS = 1.0e-3;
    private static final double DAMPING = 0.5;

    private final ElectricalNetwork network;
    private final int primary;
    private final int secondary;
    private final TransformerSpec spec;
    private boolean tripped;
    private double primaryPower;
    private double secondaryPower;
    private TransformerStatus status = TransformerStatus.DEENERGIZED;

    public TransformerLink(ElectricalNetwork network, int primaryNode, int secondaryNode, TransformerSpec spec) {
        if (network == null || spec == null) {
            throw new IllegalArgumentException("network e spec sao obrigatorios");
        }
        if (primaryNode == secondaryNode) {
            throw new IllegalArgumentException("Primario e secundario devem ser nos diferentes");
        }
        this.network = network;
        this.primary = primaryNode;
        this.secondary = secondaryNode;
        this.spec = spec;
    }

    public TransformerSpec spec() {
        return spec;
    }

    public TransformerStatus status() {
        return status;
    }

    /** Potencia consumida do primario (W): inclui perdas. */
    public double primaryPowerWatts() {
        return primaryPower;
    }

    /** Potencia entregue pelo secundario (W). */
    public double secondaryPowerWatts() {
        return secondaryPower;
    }

    public double lossWatts() {
        return primaryPower - secondaryPower;
    }

    /** Rearma um transformador desligado por sobrecarga. */
    public void reset() {
        tripped = false;
    }

    /**
     * Uma iteracao de relaxacao. Retorna a variacao da potencia do primario (W) para teste de convergencia.
     */
    public double step() {
        network.solve();
        double vp = network.state(primary).voltageVolts();
        boolean energized = !tripped && vp > MIN_PRIMARY_VOLTS;
        network.setSource(secondary, energized ? new SourceModel(spec.turnsRatio() * vp, SECONDARY_RESISTANCE) : null);
        network.solve();
        double ps = energized ? Math.max(0.0, network.state(secondary).sourcePowerWatts()) : 0.0;
        if (energized && ps > spec.tripPowerWatts()) {
            tripped = true;
            energized = false;
            ps = 0.0;
            network.setSource(secondary, null);
        }
        double target = energized ? spec.inputPower(ps) : 0.0;
        double next = tripped || !energized ? target : (1.0 - DAMPING) * primaryPower + DAMPING * target;
        double delta = Math.abs(next - primaryPower);
        primaryPower = next;
        secondaryPower = ps;
        network.setLoad(primary, next > 0.0 ? ElectricalLoad.constantPower(next) : null);
        network.solve();
        if (tripped) {
            status = TransformerStatus.TRIPPED;
        } else if (!energized) {
            status = TransformerStatus.DEENERGIZED;
        } else {
            status = ps > spec.ratedPowerWatts() ? TransformerStatus.OVERLOAD : TransformerStatus.OK;
        }
        return delta;
    }
}
