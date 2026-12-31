package com.mechanica.exoarmor.energy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Distribuicao de energia: quem liga, na ordem do perfil, ate onde a bateria aguenta. */
public final class ExoPower {
    private ExoPower() {}

    /**
     * @param wanted cargas que poderiam ligar (peca vestida e inteira, interruptor ligado)
     * @param maxWatts o que a bateria entrega agora (limite de descarga, energia que resta)
     * @param charge carga da bateria, de 0 a 1
     */
    public static Plan plan(Set<ExoLoad> wanted, ExoProfile profile, double maxWatts, double charge) {
        return plan(wanted, profile, maxWatts, charge, ExoLoad::watts);
    }

    /** Como acima, com o consumo de cada carga dado (componentes melhores gastam menos). */
    public static Plan plan(Set<ExoLoad> wanted, ExoProfile profile, double maxWatts, double charge, java.util.function.ToDoubleFunction<ExoLoad> watts) {
        Set<ExoLoad> on = EnumSet.noneOf(ExoLoad.class);
        List<ExoLoad> shed = new ArrayList<>();
        if (!wanted.contains(ExoLoad.PROCESSOR) || maxWatts < watts.applyAsDouble(ExoLoad.PROCESSOR)) {
            wanted.forEach(shed::add);
            return new Plan(on, shed, 0.0);
        }
        on.add(ExoLoad.PROCESSOR);
        double used = watts.applyAsDouble(ExoLoad.PROCESSOR);
        boolean low = charge < profile.reserve();
        for (ExoLoad load : profile.order()) {
            if (!wanted.contains(load)) {
                continue;
            }
            if ((low && !load.essential()) || used + watts.applyAsDouble(load) > maxWatts) {
                shed.add(load);
            } else {
                on.add(load);
                used += watts.applyAsDouble(load);
            }
        }
        for (ExoLoad load : wanted) { // o que o perfil nao aceita fica desligado
            if (!on.contains(load) && !shed.contains(load)) {
                shed.add(load);
            }
        }
        return new Plan(on, shed, used);
    }

    /** @param shed o que ficou desligado por falta de energia, reserva ou perfil */
    public record Plan(Set<ExoLoad> on, List<ExoLoad> shed, double watts) {
        public int mask() {
            int m = 0;
            for (ExoLoad l : on) {
                m |= l.bit();
            }
            return m;
        }
    }

    public static boolean on(int mask, ExoLoad load) {
        return (mask & load.bit()) != 0;
    }
}
