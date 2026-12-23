package com.mechanica.electrical.generator;

import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;

/**
 * Gerador do jogo: um {@link DcGenerator} que da a tensao da rede na rotacao dos motores do mod, com um rele que o desliga
 * quando a rede tem mais tensao que ele, para nao virar motor.
 */
public final class Dynamo {
    private static final double RATED_OMEGA = Rotation.rpmToRadPerSecond(260.0);
    public static final DcGenerator MACHINE = new DcGenerator(1.05 * MainsVoltage.NOMINAL / RATED_OMEGA, 0.03, 4.0, 0.1, 140.0, 400.0);
    /** Abaixo disto (V) nao ha excitacao. */
    private static final double MIN_EMF = 20.0;
    /** Folga para o rele fechar (V). */
    private static final double MARGIN = 1.0;
    /** Mudanca de tensao que vale refazer a conta da rede. */
    private static final double STEP = 0.002;
    private static final double MIN_OMEGA = 1.0;

    private SourceModel source;

    /** Fonte com que o gerador esta ligado; nula se o rele esta aberto. */
    public SourceModel source() {
        return source;
    }

    /**
     * @param volts tensao da rede no gerador
     * @param amperes corrente que ele entrega; negativa se recebe
     */
    public void update(double omega, double volts, double amperes) {
        double emf = MACHINE.emf(omega);
        if (emf < MIN_EMF || source != null && amperes < 0.0 || source == null && emf < volts + MARGIN) {
            source = null;
        } else if (source == null || Math.abs(emf - source.emfVolts()) > STEP * emf) {
            source = new SourceModel(emf, MACHINE.armatureResistanceOhms());
        }
    }

    /** O que o eixo sente. O esforco eletrico entra como proporcional a rotacao: e o que ele e, e deixa a conta estavel. */
    public LoadProfile load(double omega, double amperes) {
        double electric = source == null ? 0.0 : MACHINE.emfConstant() * Math.max(0.0, amperes) / Math.max(MIN_OMEGA, Math.abs(omega));
        return new LoadProfile(MACHINE.coulombFrictionNm(), MACHINE.viscousFrictionNmSPerRad() + electric, 0.0);
    }
}
