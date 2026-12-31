package com.mechanica.exoarmor.mechanics;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Os atuadores da armadura: quanto de potencia cada articulacao precisa, com que torque e rotacao, de onde vem a energia
 * (volante mecanico primeiro, bateria depois), quanto esquenta e quanto gasta o mecanismo.
 *
 * <p>Potencia mecanica sempre por P = T × 2π × RPM / 60. A potencia de andar com carga sai do custo de transporte: carregar
 * {@code m} kg a {@code v} m/s pede cerca de {@code m g v × 0,15} W nas pernas (o custo mecanico de andar e de 0,1 a 0,2 do
 * peso por metro). Os bracos pedem 60 W enquanto quebram ou batem, a potencia de uma ferramenta manual pesada.
 */
public final class ExoActuators {
    private ExoActuators() {}

    public static final double COST_OF_TRANSPORT = 0.15;
    public static final double ARM_WATTS = 60.0;
    /** Rendimento do motor eletrico com o redutor. */
    public static final double MOTOR_EFFICIENCY = 0.80;
    /** Rendimento da embreagem e engrenagens quando a forca vem do volante. */
    public static final double GEAR_EFFICIENCY = 0.90;
    /** Desgaste do mecanismo por joule entregue: ~0,6% por hora correndo com carga. */
    public static final double WEAR_PER_JOULE = 1.0e-8;
    /** Massa termica dos motores de uma peca (J/K) e o que ela troca com o ar (W/K). */
    public static final double HEAT_CAPACITY = 400.0;
    public static final double COOLING = 2.0;
    /** Acima de 80 C o controle corta potencia; a 100 C para. */
    public static final double DERATE_START = 353.15;
    public static final double DERATE_STOP = 373.15;
    /** Abaixo disso de velocidade (m/s) as pernas so ficam paradas. */
    public static final double STILL = 0.2;

    public static double omega(double rpm) {
        return rpm * 2.0 * Math.PI / 60.0;
    }

    /** P = T × 2π × RPM / 60. */
    public static double power(double torque, double rpm) {
        return torque * omega(rpm);
    }

    /** O que cada articulacao precisa neste instante. */
    public record Need(ExoJoint joint, double watts, double rpm, double torque) {}

    /**
     * @param speed velocidade de andar (m/s)
     * @param carriedKg o peso que o jogador sente (armadura e bateria)
     * @param working quebrando ou batendo
     */
    public static List<Need> needs(double speed, double carriedKg, boolean working, Set<ExoPiece> present) {
        List<Need> out = new ArrayList<>();
        double legs = speed > STILL ? carriedKg * 9.81 * speed * COST_OF_TRANSPORT : 0.0;
        for (ExoJoint j : ExoJoint.values()) {
            if (!present.contains(j.piece())) {
                continue;
            }
            double watts = j.leg() ? legs * j.share() : working ? ARM_WATTS * j.share() : 0.0;
            if (watts <= 0.0) {
                continue;
            }
            double rpm = j.leg() ? j.rpm() * speed : j.rpm();
            out.add(new Need(j, watts, rpm, watts / omega(rpm)));
        }
        return out;
    }

    /** Fracao que o controle deixa passar pela temperatura dos motores. */
    public static double derate(double kelvin) {
        return Math.clamp((DERATE_STOP - kelvin) / (DERATE_STOP - DERATE_START), 0.0, 1.0);
    }

    /** Rendimento com o desgaste: pistao gasto perde ate 40% do rendimento. */
    public static double wornEfficiency(double base, ExoCondition c) {
        return base * (0.6 + 0.4 * c.mechanism());
    }

    /**
     * Primeira metade do passo: o que da para entregar (torque nominal, temperatura, mecanismo travado), quanto o volante cobre
     * e quantos watts eletricos faltam.
     */
    public static Request request(List<Need> needs, Map<ExoPiece, ExoCondition> worn, Map<ExoPiece, Double> kelvin, double flywheelJoules, double dt) {
        return request(needs, worn, kelvin, flywheelJoules, dt, com.mechanica.exoarmor.modules.ExoLoadout.BASIC);
    }

    /** Como acima, com os modulos e componentes instalados (torque, rendimento). */
    public static Request request(List<Need> needs, Map<ExoPiece, ExoCondition> worn, Map<ExoPiece, Double> kelvin, double flywheelJoules, double dt,
            com.mechanica.exoarmor.modules.ExoLoadout loadout) {
        Map<ExoJoint, Double> can = new EnumMap<>(ExoJoint.class);
        double total = 0.0;
        double electricWanted = 0.0;
        for (Need n : needs) {
            ExoCondition c = worn.get(n.joint().piece());
            if (c == null || c.seized()) {
                continue;
            }
            double cap = power(Math.min(n.torque(), n.joint().ratedTorque() * loadout.torque(n.joint())), n.rpm()) * derate(kelvin.getOrDefault(n.joint().piece(), 300.0));
            double w = Math.min(n.watts(), cap);
            can.put(n.joint(), w);
            total += w;
        }
        double fromFly = Math.min(total, Math.max(0.0, flywheelJoules) * GEAR_EFFICIENCY / dt);
        double rest = total - fromFly;
        for (Map.Entry<ExoJoint, Double> e : can.entrySet()) {
            double part = total > 0.0 ? e.getValue() / total * rest : 0.0;
            electricWanted += part / wornEfficiency(loadout.motorEfficiency(e.getKey().piece()), worn.get(e.getKey().piece()));
        }
        return new Request(needs, can, total, fromFly, electricWanted, loadout);
    }

    /**
     * @param can o que cada articulacao pode entregar
     * @param fromFly potencia mecanica que o volante cobre (W)
     * @param electricWanted watts eletricos para o resto
     */
    public record Request(List<Need> needs, Map<ExoJoint, Double> can, double total, double fromFly, double electricWanted,
            com.mechanica.exoarmor.modules.ExoLoadout loadout) {}

    /**
     * Segunda metade: com os watts eletricos que a bateria liberou, entrega, esquenta e gasta.
     *
     * @param ambientKelvin temperatura do ar
     */
    public static Step finish(Request r, double electricGranted, Map<ExoPiece, ExoCondition> worn, Map<ExoPiece, Double> kelvin, double dt, double ambientKelvin) {
        double electricShare = r.electricWanted() > 0.0 ? Math.min(1.0, electricGranted / r.electricWanted()) : 0.0;
        double rest = r.total() - r.fromFly();
        Map<ExoPiece, Double> heat = new EnumMap<>(ExoPiece.class);
        Map<ExoPiece, Double> work = new EnumMap<>(ExoPiece.class);
        double legsNeed = 0.0;
        double legsGot = 0.0;
        double armsNeed = 0.0;
        double armsGot = 0.0;
        for (Need n : r.needs()) {
            double can = r.can().getOrDefault(n.joint(), 0.0);
            double share = r.total() > 0.0 ? can / r.total() : 0.0;
            double fly = r.fromFly() * share;
            double elec = rest * share * electricShare;
            double got = fly + elec;
            ExoPiece p = n.joint().piece();
            ExoCondition c = worn.get(p);
            if (c != null && got > 0.0) {
                double motorEff = wornEfficiency(r.loadout().motorEfficiency(p), c);
                heat.merge(p, fly * (1.0 / GEAR_EFFICIENCY - 1.0) + elec * (1.0 / motorEff - 1.0), Double::sum);
                work.merge(p, got * dt, Double::sum);
            }
            if (n.joint().leg()) {
                legsNeed += n.watts();
                legsGot += got;
            } else {
                armsNeed += n.watts();
                armsGot += got;
            }
        }
        Map<ExoPiece, Double> temps = new EnumMap<>(ExoPiece.class);
        Map<ExoPiece, ExoCondition> after = new EnumMap<>(worn);
        for (ExoPiece p : worn.keySet()) {
            double t = kelvin.getOrDefault(p, ambientKelvin);
            double h = heat.getOrDefault(p, 0.0);
            t += (h - (COOLING + r.loadout().extraCooling()) * (t - ambientKelvin)) * dt / HEAT_CAPACITY;
            temps.put(p, t);
            double joules = work.getOrDefault(p, 0.0);
            if (joules > 0.0) {
                after.put(p, worn.get(p).withMechanism(worn.get(p).mechanism() - joules * WEAR_PER_JOULE * r.loadout().wear(p)));
            }
        }
        Need peak = r.needs().stream().max(java.util.Comparator.comparingDouble(Need::torque)).orElse(null);
        return new Step(legsNeed > 0.0 ? legsGot / legsNeed : 1.0, armsNeed > 0.0 ? armsGot / armsNeed : 0.0,
                r.fromFly() * dt / GEAR_EFFICIENCY, Math.min(electricGranted, r.electricWanted()), legsGot + armsGot, temps, after, peak);
    }

    /**
     * @param legs parte do esforco das pernas que os motores fizeram (0 a 1); 1 parado
     * @param arms parte do esforco dos bracos que os atuadores fizeram (0 a 1)
     * @param flywheelUsed energia tirada do volante (J)
     * @param electricUsed watts eletricos usados
     * @param mechanicalWatts potencia mecanica entregue
     * @param peak a articulacao mais carregada, para o visor
     */
    public record Step(double legs, double arms, double flywheelUsed, double electricUsed, double mechanicalWatts, Map<ExoPiece, Double> kelvin,
                       Map<ExoPiece, ExoCondition> worn, Need peak) {}
}
