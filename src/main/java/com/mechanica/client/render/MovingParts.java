package com.mechanica.client.render;

import static com.mechanica.api.network.Axis.X;
import static com.mechanica.api.network.Axis.Y;
import static com.mechanica.api.network.Axis.Z;
import static com.mechanica.client.render.Motion.hammer;
import static com.mechanica.client.render.Motion.scroll;
import static com.mechanica.client.render.Motion.slide;
import static com.mechanica.client.render.Motion.spin;
import static com.mechanica.client.render.Motion.swing;
import static com.mechanica.client.render.MovingPart.Drive.OUTPUT;
import static com.mechanica.client.render.MovingPart.Drive.SHAFT;
import static com.mechanica.client.render.MovingPart.Drive.WORK;
import static com.mechanica.client.render.MovingPart.part;

import com.mechanica.mechanical.grid.Cog;
import com.mechanica.structures.vehicle.Tire;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Quais pecas cada bloco tem e como se mexem. Os modelos saem de {@code tools/art}. */
final class MovingParts {
    /**
     * Um eixo de verdade da mais de dez voltas por segundo: na tela pareceria parado ou girando ao contrario. Todas as pecas
     * giram cinco vezes mais devagar que na simulacao, na mesma proporcao entre si.
     */
    static final double SLOW = 0.2;
    /** As rodas de agua giram devagar: a caixa de engrenagens no cubo acelera o eixo. */
    private static final double WATER = 0.3 * SLOW;
    /** Cursos por volta da maquina. */
    static final double STROKE = SLOW * 0.35;
    /** Pixels por metro. */
    private static final double TRUE_SPEED = 16.0;
    /** Radianos por metro de esteira. */
    private static final double ROLL = 5.0;

    private static final MovingPart AXLE = part("shaft", SHAFT, spin(Y, 8, 8, 8, SLOW));
    private static final MovingPart HYDRAULIC = part("hydraulic_axle", SHAFT, spin(Z, 8, 8, 8, SLOW));
    private static final MovingPart STUB = part("stub", SHAFT, spin(Z, 8, 8, 8, SLOW));
    private static final List<MovingPart> BELT = List.of(
            part("belt_slat", WORK, scroll(Z, -TRUE_SPEED)).repeated(4),
            part("belt_roller_front", WORK, spin(X, 8, 2.5, 2, -ROLL)),
            part("belt_roller_back", WORK, spin(X, 8, 2.5, 14, -ROLL)));

    /** Quanto o virabrequim levanta cada pistao, conforme o modelo dele. */
    private static final double THROW = 1.1;
    private static final List<MovingPart> CRANK = List.of(part("engine_axle", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("engine_crank", SHAFT, spin(Z, 8, 8, 8, SLOW)));
    private static final List<MovingPart> CYLINDERS = List.of(CRANK.get(0), CRANK.get(1), part("engine_piston_front", SHAFT, slide(Y, SLOW, THROW)),
            part("engine_piston_back", SHAFT, slide(Y, SLOW, -THROW)));

    /** Balancins em cima dos cilindros: duas metades que se revezam. */
    private static final double ROCK = 0.5;
    private static final List<MovingPart> V_BLOCK = List.of(CRANK.get(0), CRANK.get(1), part("v_rockers_front", SHAFT, slide(Y, SLOW, ROCK)), part("v_rockers_back", SHAFT, slide(Y, SLOW, -ROCK)));
    private static final MovingPart ROTOR = part("engine_turbo", SHAFT, spin(X, 8, 13.4, 13, 3.0 * SLOW));
    private static final List<MovingPart> TURBO = List.of(CRANK.get(0), CRANK.get(1), ROTOR);
    private static final List<MovingPart> INDUSTRIAL = List.of(CRANK.get(0), CRANK.get(1), ROTOR, part("industrial_rockers_a", SHAFT, slide(Y, SLOW, ROCK)),
            part("industrial_rockers_b", SHAFT, slide(Y, SLOW, -ROCK)));

    private static final List<MovingPart> JET = List.of(part("jet_fan_blades", SHAFT, spin(Z, 8, 8, 8, SLOW)));
    private static final List<MovingPart> TURBOFAN = List.of(part("turbofan_blades", SHAFT, spin(Z, 8, 8, 8, SLOW)));

    /** A linha do motor de ponta a ponta, e a coroa com as pontas das rodas. */
    private static final List<MovingPart> DIFFERENTIAL = List.of(part("diff_line", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("diff_axle", OUTPUT, spin(X, 8, 8, 8, SLOW)));
    /** Entradas pelos lados e por cima, e a saida de ponta a ponta. */
    private static final List<MovingPart> SPLITTER = List.of(part("split_side", SHAFT, spin(X, 8, 8, 8, SLOW)), part("split_top", SHAFT, spin(Y, 8, 8, 8, SLOW)), part("split_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)));

    private static final Map<String, List<MovingPart>> BY_BLOCK = Map.ofEntries(
            Map.entry("shaft", List.of(AXLE)),
            Map.entry("hand_crank", List.of(STUB, part("crank_arm", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("water_wheel", List.of(AXLE, part("water_wheel", SHAFT, spin(Y, 8, 8, 8, WATER)))),
            Map.entry("large_water_wheel", List.of(AXLE, part("large_water_wheel", SHAFT, spin(Y, 8, 8, 8, 0.6 * WATER)).spread(5.0F / 3.0F))),
            Map.entry("cogwheel", List.of(AXLE, part("cogwheel", SHAFT, spin(Y, 8, 8, 8, SLOW)).meshing(Cog.Size.SMALL))),
            Map.entry("large_cogwheel", List.of(AXLE, part("large_cogwheel", SHAFT, spin(Y, 8, 8, 8, SLOW)).meshing(Cog.Size.LARGE))),
            Map.entry("pulley", List.of(AXLE, part("pulley_wheel", SHAFT, spin(Y, 8, 8, 8, SLOW)))),
            Map.entry("hydraulic_pump", List.of(HYDRAULIC)),
            Map.entry("hydraulic_motor", List.of(HYDRAULIC)),
            Map.entry("drive_joint", List.of(STUB, part("joint_yoke", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("reverser", List.of(part("reverser_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("reverser_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)),
                    part("reverser_idler", SHAFT, spin(X, 8, 8, 8, SLOW)))),
            Map.entry("reduction_box", List.of(part("reduction_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("reduction_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("multiplier_box", List.of(part("multiplier_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("multiplier_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("shaft_coupling", List.of(part("coupling_disc", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("open_differential", DIFFERENTIAL),
            Map.entry("lockable_differential", DIFFERENTIAL),
            Map.entry("track_differential", DIFFERENTIAL),
            Map.entry("industrial_differential", DIFFERENTIAL),
            Map.entry("torque_distributor", SPLITTER),
            Map.entry("transfer_case", SPLITTER),
            Map.entry("manual_gearbox", List.of(part("manual_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("manual_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("automatic_gearbox", List.of(part("automatic_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("automatic_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("multi_gearbox", List.of(part("multi_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("multi_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("industrial_transmission", List.of(part("industrial_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("industrial_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("cardan_side", List.of(part("cardan_north", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("cardan_east", OUTPUT, spin(X, 8, 8, 8, SLOW)))),
            Map.entry("cardan_up", List.of(part("cardan_north", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("cardan_up", OUTPUT, spin(Y, 8, 8, 8, SLOW)))),
            Map.entry("steam_turbine", List.of(STUB, part("turbine_rotor", WORK, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("fluid_pump", List.of(part("pump_axle_x", SHAFT, spin(X, 8, 8, 8, SLOW)), part("pump_axle_y", SHAFT, spin(Y, 8, 8, 8, SLOW)))),
            Map.entry("generator", List.of(STUB, part("dynamo_rotor", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("electric_motor", List.of(STUB, part("motor_fan", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("motor_housing_copper", List.of(STUB, part("motor_copper_rotor", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("motor_housing_magnet", List.of(STUB, part("motor_magnet_rotor", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("industrial_motor_housing_copper", List.of(STUB, part("industrial_motor_copper_rotor", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("industrial_motor_housing_magnet", List.of(STUB, part("industrial_motor_magnet_rotor", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("propeller", List.of(part("propeller_front", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("propeller_back", SHAFT, spin(Z, 8, 8, 8, -SLOW)))),
            Map.entry("swivel_bearing", List.of(STUB, part("swivel_plate", OUTPUT, spin(Z, 8, 8, 8, 1.0)))),
            Map.entry("screw_piston", List.of(STUB)),
            Map.entry("vehicle_engine", List.of(part("engine_axle", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("compact_engine", List.of(part("engine_axle", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("heavy_engine", List.of(part("engine_axle", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("marine_engine", List.of(part("engine_axle", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("engine_block_1", CRANK),
            Map.entry("engine_block_2", List.of(CRANK.get(0), CRANK.get(1), part("engine_piston_front", SHAFT, slide(Y, SLOW, THROW)))),
            Map.entry("engine_block_3", CYLINDERS),
            Map.entry("engine_block_4", CYLINDERS),
            Map.entry("engine_block_5", CYLINDERS),
            Map.entry("v_engine_block_1", CRANK),
            Map.entry("v_engine_block_2", CRANK),
            Map.entry("v_engine_block_3", CRANK),
            Map.entry("v_engine_block_4", CRANK),
            Map.entry("v_engine_block_5", CRANK),
            Map.entry("v_engine_block_6", V_BLOCK),
            Map.entry("industrial_engine_block_1", CRANK),
            Map.entry("industrial_engine_block_2", CRANK),
            Map.entry("industrial_engine_block_3", CRANK),
            Map.entry("industrial_engine_block_4", CRANK),
            Map.entry("industrial_engine_block_5", CRANK),
            Map.entry("industrial_engine_block_6", TURBO),
            Map.entry("industrial_engine_block_7", INDUSTRIAL),
            Map.entry("cockpit", List.of(part("steering_wheel", WORK, spin(Z, 8, 6, 3.2, 1.0)))),
            Map.entry("vehicle_wheel", List.of(part("wheel_tire", SHAFT, spin(Z, 8, 7, 8, 1.0)))),
            Map.entry("jet_engine_block_1", JET),
            Map.entry("jet_engine_block_2", JET),
            Map.entry("jet_engine_block_3", JET),
            Map.entry("jet_engine_block_4", JET),
            Map.entry("jet_engine_block_5", JET),
            Map.entry("jet_engine_block_6", JET),
            Map.entry("turbofan_engine_block_1", TURBOFAN),
            Map.entry("turbofan_engine_block_2", TURBOFAN),
            Map.entry("turbofan_engine_block_3", TURBOFAN),
            Map.entry("turbofan_engine_block_4", TURBOFAN),
            Map.entry("turbofan_engine_block_5", TURBOFAN),
            Map.entry("turbofan_engine_block_6", TURBOFAN),
            Map.entry("plasma_thruster", List.of(part("thruster_ring", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("large_plasma_thruster", List.of(part("large_thruster_ring", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("air_compressor", List.of(part("compressor_wheel", SHAFT, spin(X, 8, 8, 8, SLOW)))),
            Map.entry("gyroscope", List.of(part("gyro_rotor", SHAFT, spin(Y, 8, 8, 8, SLOW)), part("gyro_ring", SHAFT, spin(X, 8, 8, 8, 0.3 * SLOW)))),
            Map.entry("landing_gear", List.of(part("wheel_tire", SHAFT, spin(Z, 8, 7, 8, 1.0)))),
            Map.entry("vehicle_wheel_medium", List.of(part("wheel_tire_medium", SHAFT, spin(Z, 8, 7, 8, 1.0)))),
            Map.entry("vehicle_wheel_large", List.of(part("wheel_tire_large", SHAFT, spin(Z, 8, 7, 8, 1.0)))),
            Map.entry("stern_tube", List.of(AXLE)),
            Map.entry("boat_screw", List.of(part("screw_blades", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("ship_screw", List.of(part("ship_screw_blades", SHAFT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("boat_rudder", List.of(part("rudder_blade", WORK, spin(Y, 8, 8, 8, 1.0)))),
            Map.entry("control_surface", List.of(part("flap", WORK, spin(X, 8, 8, 9, 1.0)))),
            Map.entry("control_surface_upright", List.of(part("flap_upright", WORK, spin(Y, 8, 8, 9, -1.0)))),
            Map.entry("clutch", List.of(part("clutch_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("clutch_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("heavy_gearbox", List.of(part("heavy_gear_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("heavy_gear_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("speed_controller", List.of(part("speed_in", SHAFT, spin(Z, 8, 8, 8, SLOW)), part("speed_out", OUTPUT, spin(Z, 8, 8, 8, SLOW)))),
            Map.entry("fuel_engine", List.of(STUB, part("flywheel", SHAFT, spin(X, 8, 8, 8, SLOW)), part("piston", SHAFT, slide(Z, 2 * SLOW, 1.2)))),
            Map.entry("engine_core", List.of(STUB)),
            Map.entry("processor_core", List.of(STUB, part("core_gear_big", WORK, spin(Z, 6.2, 7, 2, SLOW)),
                    part("core_gear_small", WORK, spin(Z, 11.6, 10.2, 2, -1.6 * SLOW)))),
            Map.entry("turbine_module", List.of(part("turbine_rotor", WORK, spin(Z, 8, 8, 8, SLOW)).onEverySide())),
            Map.entry("drive_module", List.of(part("drive_gear", WORK, spin(Z, 8, 8, 8, SLOW)).onEverySide())),
            Map.entry("press", List.of(STUB, part("press_ram", WORK, hammer(Y, STROKE, -4.0)))),
            Map.entry("crusher", List.of(STUB, part("crusher_left", WORK, spin(Z, 5.1, 9, 8, -SLOW)), part("crusher_right", WORK, spin(Z, 10.9, 9, 8, SLOW)))),
            Map.entry("shredder", List.of(STUB, part("shredder_left", WORK, spin(Z, 5, 9, 8, -SLOW)), part("shredder_right", WORK, spin(Z, 11, 9, 8, SLOW)))),
            Map.entry("grinder", List.of(STUB, part("millstone", WORK, spin(Y, 8, 8, 8, SLOW)))),
            Map.entry("mixer", List.of(STUB, part("whisk", WORK, spin(Y, 8, 8, 8, SLOW)))),
            Map.entry("separator", List.of(STUB, part("sieve", WORK, slide(X, 2 * SLOW, 0.8)))),
            Map.entry("compactor", List.of(STUB, part("ram_left", WORK, hammer(X, STROKE, 2.2)), part("ram_right", WORK, hammer(X, STROKE, -2.2)))),
            Map.entry("saw", List.of(STUB, part("saw_blade", WORK, spin(X, 8, 9.5, 7.6, -SLOW)))),
            Map.entry("lathe", List.of(STUB, part("lathe_work", WORK, spin(X, 8, 9, 8, SLOW)), part("lathe_tool", WORK, slide(X, STROKE, 1.3)))),
            Map.entry("drill", List.of(STUB, part("drill_bit", WORK, hammer(Y, 0.5 * STROKE, -1.0), spin(Y, 8, 8, 6, SLOW)))),
            Map.entry("mill", List.of(STUB, part("mill_table", WORK, slide(X, STROKE, 1.5)), part("mill_cutter", WORK, spin(Y, 8, 8, 7, SLOW)))),
            Map.entry("assembler", List.of(STUB, part("arm_left", WORK, swing(Y, 2.5, 8, 10.5, STROKE, 0.45)),
                    part("arm_right", WORK, swing(Y, 13.5, 8, 10.5, STROKE, 0.45)))),
            Map.entry("conveyor", BELT),
            Map.entry("sorter", BELT),
            Map.entry("splitter", List.of(BELT.get(0), BELT.get(1), BELT.get(2), part("splitter_vane", WORK, swing(Y, 8, 8, 8, 2.0, 0.5)))),
            Map.entry("item_elevator", List.of(part("lift_bucket", WORK, scroll(Y, TRUE_SPEED)).repeated(2))),
            Map.entry("item_loader", List.of(part("loader_piston", WORK, slide(Z, SLOW, 2.0)))),
            Map.entry("dispatcher", List.of(part("loader_piston", WORK, slide(Z, SLOW, 2.0)), part("dispatch_dial", WORK, spin(Y, 8, 8, 11.4, SLOW)))));

    private MovingParts() {}

    /** Pneus encaixados na roda, pelo nome do item. */
    private static final Map<String, List<MovingPart>> TIRES = Tire.TIRES.stream().filter(t -> !t.isPlain())
            .collect(Collectors.toUnmodifiableMap(Tire::id, t -> List.of(part("wheel_" + t.id(), SHAFT, spin(Z, 8, 7, 8, 1.0)))));

    static List<MovingPart> of(String block) {
        return TIRES.getOrDefault(block, BY_BLOCK.getOrDefault(block, List.of()));
    }

    static Set<String> blocks() {
        return BY_BLOCK.keySet();
    }

    static Set<String> models() {
        return Stream.concat(BY_BLOCK.values().stream(), TIRES.values().stream()).flatMap(List::stream).map(MovingPart::model).collect(Collectors.toUnmodifiableSet());
    }
}
