package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.Thruster;
import com.mechanica.api.network.Face;
import com.mechanica.automation.minecraft.ShaftActuatorBlock;
import com.mechanica.industrial.minecraft.ShaftParts;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.PartMotions;
import com.mechanica.structures.vehicle.DriveLine;
import com.mechanica.structures.vehicle.DriveSet;
import com.mechanica.structures.vehicle.Engine;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.vehicle.HydraulicSpec;
import com.mechanica.structures.vehicle.Jet;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.Screw;
import com.mechanica.structures.vehicle.Vehicle;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.Wheel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Pecas que se mexem num veiculo, numeradas do mesmo jeito no servidor e no cliente: primeiro as que giram ou inclinam, depois as que
 * acompanham o volante, as saidas das embreagens e caixas de marchas, as molas das rodas (m), as articulacoes e, por ultimo, quanto os motores trabalham.
 */
final class VehicleMotions {
    private static final double GYRO_SPIN = 12.0;
    private static final double COMPRESSOR_SPIN = 30.0;
    private static final double PUMP_SPIN = 20.0;

    private final SortedMap<GridPos, VehicleBlock> blocks;
    private final List<GridPos> moving = new ArrayList<>();
    private final List<GridPos> turning = new ArrayList<>();
    /** Lado de saida das embreagens e caixas de marchas, que gira diferente da entrada. */
    private final SortedMap<GridPos, Face> outputs = new TreeMap<>();
    private final List<GridPos> springs = new ArrayList<>();
    private final List<GridPos> joints = new ArrayList<>();

    VehicleMotions(AssembledStructure<BlockSnapshot> structure, SortedMap<GridPos, VehicleBlock> blocks) {
        this.blocks = blocks;
        structure.parts().forEach((pos, part) -> {
            VehicleBlock b = blocks.get(pos);
            BlockState state = part.block().state();
            boolean actuator = state.getBlock() instanceof ShaftActuatorBlock;
            if (actuator) {
                outputs.put(pos, DriveBlocks.output(state));
            }
            if (b == null ? actuator || ShaftParts.is(state) : b.kind().moves() || b.spec() instanceof HydraulicSpec h && h.part().turns()) {
                moving.add(pos);
            }
            if (b != null && b.kind().steers()) {
                turning.add(pos);
            }
            if (b != null && b.kind() == VehicleBlock.Kind.WHEEL) {
                springs.add(pos);
            }
            if (b != null && b.kind() == VehicleBlock.Kind.JOINT) {
                joints.add(pos);
            }
        });
    }

    boolean isEmpty() {
        return moving.isEmpty() && turning.isEmpty() && joints.isEmpty();
    }

    int size() {
        return effort() + 1;
    }

    /** Numero de quanto os motores trabalham, de 0 a 1. */
    int effort() {
        return firstSpring() + springs.size() + joints.size();
    }

    private int firstSpring() {
        return moving.size() + turning.size() + outputs.size();
    }

    /** Numero de cada peca que gira ou inclina. */
    Map<GridPos, Integer> spins() {
        return numbers(moving, 0);
    }

    /** Numero do angulo do volante de cada roda e painel, do giro da saida de cada embreagem e caixa de marchas, ou de quanto uma articulacao dobrou. */
    Map<GridPos, Integer> turns() {
        Map<GridPos, Integer> out = numbers(turning, moving.size());
        out.putAll(numbers(outputs.keySet(), moving.size() + turning.size()));
        out.putAll(numbers(joints, firstSpring() + springs.size()));
        return out;
    }

    /** Numero de quanto cada roda desceu ou subiu na suspensao. */
    Map<GridPos, Integer> springs() {
        return numbers(springs, firstSpring());
    }

    private static Map<GridPos, Integer> numbers(Collection<GridPos> parts, int first) {
        Map<GridPos, Integer> out = new HashMap<>();
        parts.forEach(p -> out.put(p, first + out.size()));
        return out;
    }

    PartMotions client() {
        boolean[] spins = new boolean[size()];
        for (int i = 0; i < moving.size(); i++) {
            VehicleBlock b = blocks.get(moving.get(i));
            spins[i] = b == null || b.kind() != VehicleBlock.Kind.CONTROL_SURFACE && b.kind() != VehicleBlock.Kind.RUDDER;
        }
        Arrays.fill(spins, moving.size() + turning.size(), firstSpring(), true);
        return new PartMotions(spins);
    }

    /** O que cada peca faz agora: ver {@link PartMotions}. O sentido e o do lado positivo do eixo da grade. @param generators giro do que so produz energia (rad/s) @param limbs nulo se ele nao se dobra */
    float[] read(VehicleBuilder.Built built, Vehicle vehicle, RigidBody body, Map<GridPos, Double> generators, Limbs limbs) {
        float[] out = new float[size()];
        if (built == null) {
            return out;
        }
        FlightAxes axes = vehicle.axes();
        double speed = vehicle.grounded() ? body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(axes.forward()) : 0.0;
        double side = along(axes.up().cross(axes.forward(), new Vector3d()));
        double[] flaps = built.parts().controls() == null ? null : built.parts().controls().deflections();
        Map<GridPos, Double> shafts = new HashMap<>();
        DriveSet.State drive = vehicle.drive();
        drive.coasting().forEach((pos, turn) -> shafts.put(pos, speed * turn));
        for (DriveLine line : drive.lines()) {
            line.turns().forEach((pos, turn) -> shafts.put(pos, speed * turn));
        }
        shafts.putAll(built.shafts());
        shafts.putAll(generators);
        for (Jet j : built.parts().jets()) {
            shafts.put(new GridPos((int) Math.floor(j.position().x()), (int) Math.floor(j.position().y()), (int) Math.floor(j.position().z())), j.omega() * along(j.axis()));
        }
        for (Thruster t : built.parts().thrusters()) {
            shafts.put(new GridPos((int) Math.floor(t.position().x()), (int) Math.floor(t.position().y()), (int) Math.floor(t.position().z())), ThrusterBlock.FULL_SPIN * t.level() * along(t.axis()));
        }
        int wheel = 0;
        for (int i = 0; i < moving.size(); i++) {
            GridPos pos = moving.get(i);
            VehicleBlock.Kind kind = blocks.containsKey(pos) ? blocks.get(pos).kind() : null;
            out[i] = (float) (kind == VehicleBlock.Kind.WHEEL ? (vehicle.grounded() ? vehicle.rolling(wheel++, speed) : 0.0) * side / blocks.get(pos).wheel().tire().radius() : kind == VehicleBlock.Kind.PROPELLER ? propeller(built, pos)
                    : kind == VehicleBlock.Kind.RUDDER ? vehicle.helm(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5) : kind == VehicleBlock.Kind.CONTROL_SURFACE ? flap(built, flaps, pos) : kind == VehicleBlock.Kind.GYRO ? vehicle.running() ? GYRO_SPIN : 0.0 : kind == VehicleBlock.Kind.COMPRESSOR ? vehicle.filling() ? COMPRESSOR_SPIN : 0.0 : kind == VehicleBlock.Kind.HYDRAULIC && !shafts.containsKey(pos) || kind == VehicleBlock.Kind.HYDRAULIC && ((HydraulicSpec) blocks.get(pos).spec()).part() == HydraulicPart.PUMP ? vehicle.running() && built.powered().contains(pos) ? PUMP_SPIN : 0.0 : shafts.getOrDefault(pos, 0.0));
        }
        int next = 0;
        for (int i = 0; i < turning.size(); i++) {
            boolean steered = blocks.get(turning.get(i)).kind() == VehicleBlock.Kind.WHEEL; // as rodas estao na mesma ordem nos dois lados
            out[moving.size() + i] = (float) (steered ? vehicle.steering(next++) : vehicle.steering());
        }
        int last = moving.size() + turning.size();
        for (Map.Entry<GridPos, Face> e : outputs.entrySet()) { // a saida acompanha o que esta encaixado nela
            out[last++] = shafts.getOrDefault(e.getKey().relative(e.getValue()), 0.0).floatValue();
        }
        for (int i = 0; i < springs.size(); i++) {
            out[last++] = (float) vehicle.sag(i);
        }
        for (int j = 0; limbs != null && j < limbs.joints().size(); j++) {
            for (GridPos p : limbs.joints().get(j).blocks()) {
                out[last + joints.indexOf(p)] = (float) (limbs.joints().get(j).sense() * limbs.angle(j));
            }
        }
        last += joints.size();
        out[last] = (float) vehicle.effort();
        return out;
    }

    /** Parada se nenhuma barra a liga ao painel. */
    private static double flap(VehicleBuilder.Built built, double[] flaps, GridPos pos) {
        Integer surface = built.surfaces().get(pos);
        return surface == null ? 0.0 : flaps[surface];
    }

    private static double propeller(VehicleBuilder.Built built, GridPos pos) {
        int n = built.propellers().indexOf(pos);
        if (n < 0) {
            return 0.0;
        }
        if (n >= built.parts().engines().size()) {
            Screw s = built.parts().screws().get(n - built.parts().engines().size());
            return s.omega() * along(s.axis());
        }
        Engine e = built.parts().engines().get(n);
        return e.omega() * along(e.mount().axis()) * (e.mount().leftHanded() ? -1.0 : 1.0);
    }

    private static double along(Vector3dc axis) {
        return axis.x() + axis.y() + axis.z();
    }
}
