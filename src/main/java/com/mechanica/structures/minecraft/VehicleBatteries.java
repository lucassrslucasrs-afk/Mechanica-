package com.mechanica.structures.minecraft;

import com.mechanica.electrical.minecraft.MountedBattery;
import com.mechanica.electrical.motor.MotorGovernor;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** A parte eletrica de um veiculo montado: motores, baterias e o que passa de um para o outro. */
final class VehicleBatteries {
    /** Num veiculo o controlador trabalha em alta tensao: um cabo passa quatro vezes mais. */
    private static final double TRACTION_VOLTS = 480.0;
    /** Parte da energia da freada que volta para o motor; o resto vira calor nos freios. */
    private static final double RECOVERY = 0.5;

    private final AssembledStructure<BlockSnapshot> structure;
    private final Map<GridPos, EngineSize> motors;
    /** Motores que um motor a carvao gira. */
    private final Map<GridPos, EngineSize> generators;
    /** Forca que o eixo de um deles recebe agora (W). */
    private final ToDoubleFunction<GridPos> shaft;
    private final Map<GridPos, MountedBattery> batteries = new LinkedHashMap<>();
    private final List<VehicleWiring.Circuit> circuits;
    /** Gasto medio dos ultimos segundos (W). */
    private double rate;

    /**
     * @param motors eletricos que movem o veiculo
     * @param generators eletricos que so geram
     * @param shaft forca disponivel no eixo de um gerador (W)
     */
    VehicleBatteries(AssembledStructure<BlockSnapshot> structure, Map<GridPos, EngineSize> motors, Map<GridPos, EngineSize> generators, ToDoubleFunction<GridPos> shaft) {
        this.generators = generators;
        this.shaft = shaft;
        this.structure = structure;
        this.motors = motors;
        structure.parts().forEach((pos, p) -> {
            MountedBattery b = MountedBattery.of(p.block().state(), p.block().data());
            if (b != null) {
                batteries.put(pos, b);
            }
        });
        this.circuits = motors.isEmpty() && generators.isEmpty() ? List.of() : VehicleWiring.trace(structure, batteries::containsKey, p -> motors.containsKey(p) || generators.containsKey(p));
    }

    boolean hasMotors() {
        return !motors.isEmpty();
    }

    /** Potencia no eixo que um circuito consegue dar agora (W). */
    private double available(VehicleWiring.Circuit c, double seconds) {
        double shaft = 0.0;
        double wanted = 0.0; // o que os motores puxariam para isso
        for (Map.Entry<GridPos, Integer> e : c.motors().entrySet()) {
            EngineSize motor = motors.get(e.getKey());
            if (motor == null) {
                continue;
            }
            double most = Math.min(motor.watts(), wire(e.getValue()) * motor.efficiency());
            shaft += most;
            wanted += most / motor.efficiency() + motor.fuelWatts(0.0);
        }
        double given = made(c) + c.batteries().stream().mapToDouble(p -> batteries.get(p).mostOut(seconds)).sum();
        return shaft == 0.0 ? 0.0 : shaft * Math.min(1.0, given / wanted);
    }

    /** O que passa por estes cabos (W). */
    private static double wire(int cables) {
        return MotorGovernor.AMPERES_PER_CABLE * cables * TRACTION_VOLTS;
    }

    /** O que os geradores de um circuito conseguem dar agora (W). */
    private double made(VehicleWiring.Circuit c) {
        return c.motors().keySet().stream().filter(generators::containsKey).mapToDouble(p -> made(c, p)).sum();
    }

    private double made(VehicleWiring.Circuit c, GridPos p) {
        EngineSize g = generators.get(p);
        return Math.min(Math.min(g.watts(), shaft.applyAsDouble(p)) * g.efficiency(), wire(c.motors().get(p)));
    }

    double availableWatts(double seconds) {
        return circuits.stream().mapToDouble(c -> available(c, seconds)).sum();
    }

    /**
     * Um tick com os motores ligados.
     *
     * @param shaftWatts o que eles fizeram
     * @param brakingWatts energia que os freios estao tirando do veiculo
     * @return forca que cada gerador tirou do eixo dele (W)
     */
    Map<GridPos, Double> run(double shaftWatts, double brakingWatts, double ambientKelvin, double seconds) {
        double total = availableWatts(seconds);
        Map<GridPos, Double> asked = new HashMap<>();
        double drawn = 0.0;
        Map<GridPos, Double> taken = new HashMap<>();
        for (VehicleWiring.Circuit c : circuits) {
            double installed = c.motors().keySet().stream().filter(motors::containsKey).mapToDouble(p -> motors.get(p).watts()).sum();
            double load = total > 0.0 && installed > 0.0 ? shaftWatts * available(c, seconds) / total / installed : 0.0;
            double back = Math.min(installed, brakingWatts / circuits.size()) * RECOVERY;
            double watts = 0.0;
            for (GridPos p : c.motors().keySet()) {
                EngineSize motor = motors.get(p);
                watts += motor == null ? 0.0 : motor.fuelWatts(load) - back * motor.watts() / installed * motor.efficiency();
            }
            // os geradores fazem o que os motores gastam e o que cabe nas baterias
            double most = made(c);
            double making = Math.clamp(watts + c.batteries().stream().mapToDouble(p -> batteries.get(p).mostIn()).sum(), 0.0, most);
            for (GridPos p : c.motors().keySet()) {
                if (generators.containsKey(p) && most > 0.0) {
                    taken.merge(p, making * made(c, p) / most / generators.get(p).efficiency(), Double::sum);
                }
            }
            watts -= making;
            boolean gives = watts > 0.0;
            double room = c.batteries().stream().mapToDouble(p -> most(batteries.get(p), gives, seconds)).sum();
            for (GridPos p : c.batteries()) {
                asked.merge(p, room > 0.0 ? watts * most(batteries.get(p), gives, seconds) / room : 0.0, Double::sum);
            }
            drawn += watts;
        }
        batteries.forEach((pos, b) -> b.step(asked.getOrDefault(pos, 0.0), ambientKelvin, seconds));
        rate = rate == 0.0 ? drawn : rate + (drawn - rate) * Math.min(1.0, VehicleStores.SMOOTHING * seconds);
        return taken;
    }

    private static double most(MountedBattery b, boolean out, double seconds) {
        return out ? b.mostOut(seconds) : b.mostIn();
    }

    /** Motores desligados. */
    void rest(double ambientKelvin, double seconds) {
        rate = 0.0;
        batteries.values().forEach(b -> b.step(0.0, ambientKelvin, seconds));
    }

    /** Carga das baterias ligadas aos motores, de 0 a 1; NaN se nenhuma esta. */
    double charge() {
        double stored = 0.0;
        double room = 0.0;
        for (VehicleWiring.Circuit c : circuits) {
            for (GridPos p : c.batteries()) {
                stored += batteries.get(p).storedJoules();
                room += batteries.get(p).capacityJoules();
            }
        }
        return room > 0.0 ? stored / room : hasMotors() && circuits.stream().allMatch(c -> made(c) == 0.0) ? 0.0 : Double.NaN;
    }

    /** Quanto a carga dura neste ritmo (min); NaN parado ou recuperando. */
    double minutes() {
        double stored = circuits.stream().flatMap(c -> c.batteries().stream()).mapToDouble(p -> batteries.get(p).storedJoules()).sum();
        return rate > 0.0 && stored > 0.0 ? stored / rate / VehicleStores.MINUTE : Double.NaN;
    }

    /** Escreve nos blocos. @return as que mudaram de aparencia */
    List<GridPos> save() {
        List<GridPos> changed = new ArrayList<>();
        batteries.forEach((pos, b) -> {
            BlockSnapshot old = structure.parts().get(pos).block();
            CompoundTag data = old.data().copy();
            b.save(data);
            BlockState shown = b.show(old.state());
            if (shown != old.state()) {
                changed.add(pos);
            }
            structure.update(pos, new BlockSnapshot(shown, data));
        });
        return changed;
    }
}
