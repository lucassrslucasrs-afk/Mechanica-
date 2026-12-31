package com.mechanica.exoarmor.energy;

import com.mechanica.electrical.storage.Battery;
import com.mechanica.electrical.storage.BatterySpec;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryStep;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.electrical.storage.PortMode;
import java.util.Set;

/**
 * Um passo da parte eletrica: decide quem liga, tira da bateria o consumo e devolve o que os geradores recuperaram. A
 * bateria e a mesma do mod ({@link Battery}), com as perdas, limites de potencia e desgaste dela.
 */
public final class ExoElectrics {
    private ExoElectrics() {}

    /** Temperatura que a bateria encontra nas costas (K): perto do corpo, ~25 C. */
    public static final double BACK_KELVIN = 298.15;

    /** Baterias que cabem no peitoral: a industrial e a de cristal pesam centenas de quilos. */
    public static boolean fits(BatteryTier tier) {
        return tier == BatteryTier.BASIC || tier == BatteryTier.ADVANCED;
    }

    /**
     * @param regenJoules energia que os geradores mandaram neste passo
     * @return o novo estado da bateria, o plano e quanto da recuperacao entrou
     */
    public static Step step(BatteryTier tier, BatteryState battery, Set<ExoLoad> wanted, ExoProfile profile, double regenJoules, double dt) {
        return step(tier, battery, wanted, profile, regenJoules, dt, 0.0);
    }

    /**
     * Como acima, com os motores dos atuadores: eles ficam com o que sobra depois da eletronica, ate a parte que o perfil deixa,
     * e nada abaixo da reserva.
     *
     * @param actuatorWanted watts eletricos que os atuadores pedem
     */
    public static Step step(BatteryTier tier, BatteryState battery, Set<ExoLoad> wanted, ExoProfile profile, double regenJoules, double dt, double actuatorWanted) {
        return step(tier, battery, wanted, profile, regenJoules, dt, actuatorWanted, Extras.NONE);
    }

    /**
     * O que os modulos e componentes mudam na conta: consumo de cada carga, parte a mais para os motores e o consumo dos
     * modulos (pago depois da eletronica e dos motores, e so acima da reserva).
     */
    public record Extras(java.util.function.ToDoubleFunction<ExoLoad> watts, double actuatorBonus, double moduleWatts) {
        public static final Extras NONE = new Extras(ExoLoad::watts, 0.0, 0.0);
    }

    public static Step step(BatteryTier tier, BatteryState battery, Set<ExoLoad> wanted, ExoProfile profile, double regenJoules, double dt, double actuatorWanted, Extras extras) {
        BatterySpec spec = tier.spec();
        double charge = Battery.stateOfCharge(spec, battery);
        double energyCap = battery.storedJoules() * spec.dischargeEfficiency() / dt;
        double regenWatts = Math.max(0.0, regenJoules) / dt;
        double available = Math.min(Battery.maxDischargePower(spec, battery), energyCap) + regenWatts; // o que chega dos geradores ja serve
        ExoPower.Plan plan = ExoPower.plan(wanted, profile, available, charge, extras.watts());
        double actuators = 0.0;
        if (plan.on().contains(ExoLoad.PROCESSOR) && charge >= profile.reserve()) { // sem processador, sem controle dos motores
            actuators = Math.min(Math.max(0.0, actuatorWanted) * Math.min(1.0, profile.actuators() + extras.actuatorBonus()), Math.max(0.0, available - plan.watts()));
        }
        double modules = 0.0;
        if (plan.on().contains(ExoLoad.PROCESSOR) && charge >= profile.reserve()) {
            modules = Math.min(Math.max(0.0, extras.moduleWatts()), Math.max(0.0, available - plan.watts() - actuators));
        }
        double net = plan.watts() + actuators + modules - regenWatts; // + descarga, - carga
        BatteryState after = battery;
        double regenIn = 0.0;
        if (net != 0.0) {
            BatteryStep s = Battery.step(spec, battery, net, PortMode.BIDIRECTIONAL, dt, BACK_KELVIN, 0.0);
            after = s.newState();
            regenIn = net < 0.0 ? -s.acceptedPowerWatts() * dt : 0.0;
        } else {
            after = Battery.step(spec, battery, 0.0, PortMode.BIDIRECTIONAL, dt, BACK_KELVIN, 0.0).newState();
        }
        if (net <= 0.0 && plan.watts() + actuators + modules > 0.0) {
            regenIn += (plan.watts() + actuators + modules) * dt; // a parte da recuperacao que alimentou as cargas direto
        }
        return new Step(after, plan, Math.min(regenIn, Math.max(0.0, regenJoules)), Battery.stateOfCharge(spec, after), actuators, modules);
    }

    /**
     * @param actuatorWatts watts que os motores dos atuadores receberam
     * @param moduleWatts watts que os modulos receberam
     */
    public record Step(BatteryState battery, ExoPower.Plan plan, double regenUsedJoules, double charge, double actuatorWatts, double moduleWatts) {}
}
