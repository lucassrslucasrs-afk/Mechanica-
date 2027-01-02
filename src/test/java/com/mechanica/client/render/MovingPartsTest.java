package com.mechanica.client.render;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.SuspensionKind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MovingPartsTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mechanica");
    /** Desenhada pela mesa de moldagem, fora da tabela. */
    private static final String CAST_METAL = "cast_metal";
    /** Esticadas entre a roda e o suporte dela. */
    private static final Set<String> SUSPENSION = Set.of("wheel_knuckle", "gear_strut", "wheel_spring_normal", "wheel_spring_soft", "wheel_spring_firm");
    /** Suspensoes por pecas: bolsa, amortecedor, molas e o braco de cada arquitetura. */
    private static final Set<String> RIGS = Stream.of(Stream.concat(Stream.of("air_bag", "damper_rod"), Stream.of(com.mechanica.structures.vehicle.Brake.values()).map(com.mechanica.structures.vehicle.Brake::id)), Stream.of(Spring.values()).map(Spring::id),
            Stream.of(SuspensionKind.values()).map(k -> "arm_" + k.name().toLowerCase(java.util.Locale.ROOT))).flatMap(s -> s).collect(java.util.stream.Collectors.toSet());
    /** Esteiras: rodas, bracos e um elo por tipo. */
    private static final Set<String> TRACKS = Stream.concat(Stream.of("track_spring", "track_arm", "track_sprocket_wheel", "track_idler_wheel", "track_tensioner_wheel", "track_roller_wheel", "track_carrier_wheel", "articulated_joint_front", "arm_joint_front", "turntable_front", "hydraulic_cylinder_front", "hydraulic_cylinder_rod", "hydraulic_strut"),
            com.mechanica.structures.vehicle.Tire.TRACKS.stream().map(t -> "link_" + t.id())).collect(java.util.stream.Collectors.toSet());
    /** Desenhadas pelo pistao, que precisa saber onde a estrutura esta. */
    private static final Set<String> PISTON = Set.of("screw_head", "screw_rod", "cable_pulse", "cable_ring", "cable_stub", "bar_yoke", "bar_tube");

    @Test
    void everyPartHasAModelAndEveryModelIsUsed() throws IOException {
        Set<String> drawn = new TreeSet<>(MovingParts.models());
        drawn.add(CAST_METAL);
        drawn.addAll(PISTON);
        drawn.addAll(SUSPENSION);
        drawn.addAll(RIGS);
        drawn.addAll(TRACKS);
        for (com.mechanica.structures.vehicle.RotorSpec.Blade b : com.mechanica.structures.vehicle.RotorSpec.Blade.values()) {
            drawn.add("rotor_blade_" + b.name().toLowerCase(java.util.Locale.ROOT)); // uma por pa encaixada no cubo
        }
        drawn.addAll(RenewableParts.MODELS);
        Set<String> made = new TreeSet<>();
        try (Stream<Path> files = Files.list(ASSETS.resolve("models/block/part"))) {
            files.forEach(p -> made.add(p.getFileName().toString().replace(".json", "")));
        }
        made.removeIf(n -> n.startsWith("ind_")); // pecas dos motores montados: AssemblyParts, desenhadas a partir do controlador
        assertEquals(made, drawn);
        MovingParts.blocks().forEach(b -> assertTrue(Files.exists(ASSETS.resolve("blockstates/" + b.replaceFirst("^cardan_.*", "cardan").replace("_upright", "").replaceFirst("^vehicle_wheel_.*", "vehicle_wheel").replaceFirst("engine_block_.*", "engine_block").replaceFirst("motor_housing_.*", "motor_housing") + ".json")), b));
    }

    /** Tudo parte da pose de repouso, senao uma maquina parada apareceria no meio do movimento. */
    @Test
    void restIsTheModelPose() {
        for (String block : MovingParts.blocks()) {
            for (MovingPart p : MovingParts.of(block)) {
                p.motions().forEach(m -> assertEquals(0.0, m.at(0.0, 0.0), 1.0e-12, block + " " + p.model()));
            }
        }
    }

    /** O trabalho para com a maquina: so o que e do eixo segue o eixo. */
    @Test
    void toolsFollowTheWork() {
        Set<String> onShaft = Set.of("stub", "shaft", "crank_arm", "joint_yoke", "water_wheel", "large_water_wheel", "clutch_in", "manual_in", "automatic_in", "multi_in", "industrial_in", "reduction_in", "multiplier_in", "coupling_disc", "diff_line", "split_side", "split_top", "speed_in", "heavy_gear_in", "screw_blades", "ship_screw_blades", "flywheel", "piston", "cogwheel", "large_cogwheel", "pulley_wheel",
                "reverser_in", "reverser_idler", "cardan_north", "pump_axle_x", "pump_axle_y", "dynamo_rotor",
                "motor_fan", "engine_axle", "engine_crank", "engine_piston_front", "engine_piston_back", "engine_turbo", "motor_copper_rotor", "motor_magnet_rotor", "industrial_motor_copper_rotor", "industrial_motor_magnet_rotor", "v_rockers_front", "v_rockers_back", "industrial_rockers_a", "industrial_rockers_b", "propeller_front", "propeller_back", "wheel_tire", "wheel_tire_medium", "wheel_tire_large", "jet_fan_blades", "turbofan_blades", "thruster_ring", "large_thruster_ring", "gyro_rotor", "gyro_ring", "compressor_wheel", "hydraulic_axle");
        for (String block : MovingParts.blocks()) {
            for (MovingPart p : MovingParts.of(block)) {
                assertEquals(onShaft.contains(p.model()), p.drive() == MovingPart.Drive.SHAFT, p.model());
            }
        }
    }

    @Test
    void motionsStayInsideTheirRange() {
        Motion hammer = Motion.hammer(Axis.Y, 1.0, -4.0);
        Motion belt = Motion.scroll(Axis.Z, -16.0);
        boolean struck = false;
        for (double a = 0.0; a < 50.0; a += 0.01) {
            double h = hammer.at(a, 0.0);
            assertTrue(h <= 0.0 && h >= -4.0);
            struck |= h == -4.0;
            double z = belt.at(a, 12.0);
            assertTrue(z >= 0.0 && z < 16.0);
        }
        assertTrue(struck);
        assertEquals(4.0, belt.at(0.5, 12.0), 1.0e-9); // meio metro = meio bloco
    }

    /** Rolos em par giram para dentro. */
    @Test
    void crusherRollsPullInward() {
        MovingPart left = MovingParts.of("crusher").get(1);
        MovingPart right = MovingParts.of("crusher").get(2);
        assertTrue(left.motions().get(0).at(1.0, 0.0) < 0.0);
        assertTrue(right.motions().get(0).at(1.0, 0.0) > 0.0);
    }

    @Test
    void hotMetalGlowsAndCoolsToGray() {
        HeatColor cold = HeatColor.of(300.0);
        HeatColor hot = HeatColor.of(1500.0);
        assertEquals(cold, HeatColor.of(HeatColor.GLOW_KELVIN));
        assertTrue(hot.red() > hot.green() && hot.green() > hot.blue());
        assertEquals(HeatColor.of(5000.0), HeatColor.of(1700.0));
    }

    /** O barulho sai uma vez por martelada, no instante em que ela chega embaixo. */
    @Test
    void eachHammerBlowIsHeardOnce() {
        Motion ram = Motion.hammer(Axis.Y, 1.0, -4.0);
        int blows = 0;
        double step = 0.05;
        for (int i = 0; i * step < 10.0 * 2.0 * Math.PI; i++) {
            if (Motion.struck(i * step, (i + 1) * step, 1.0)) {
                blows++;
                assertEquals(-4.0, ram.at((i + 1) * step, 0.0), 1.0e-9);
            }
        }
        assertEquals(10, blows);
        assertFalse(Motion.struck(3.0, 3.0, 1.0));
    }
}
