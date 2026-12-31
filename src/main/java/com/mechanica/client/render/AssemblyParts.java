package com.mechanica.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.joml.Vector3f;

/**
 * Pecas moveis dos motores montados e como cada uma anda. Os modelos saem de {@code tools/art/industrial.py}.
 *
 * <p>Tudo anda pelo mesmo giro do controlador, na proporcao {@link MovingParts#SLOW}: o virabrequim da uma volta enquanto
 * cada pistao sobe e desce uma vez, e os balancins abrem na metade disso, como num motor de quatro tempos.
 */
final class AssemblyParts {
    /** Giro do eixo do mundo no ponto nominal dos motores montados (rad/s), para o regulador de bolas abrir. */
    static final double RATED_OMEGA = 25.13;
    private static final double SLOW = MovingParts.SLOW;
    private static final Vector3f X = new Vector3f(1, 0, 0);
    private static final Vector3f Y = new Vector3f(0, 1, 0);
    private static final Vector3f Z = new Vector3f(0, 0, 1);

    /** Como a peca e virada na {@link PoseStack}: pela face do bloco, pelo eixo do motor ou nao virada. */
    enum Orient { FACE, AXIS, WORLD }

    enum Kind { SPIN, SLIDE, STILL }

    /** Fase: nenhuma, alternada bloco a bloco ao longo do eixo, ou a do pistao (alternada e com a bancada). */
    enum Phase { NONE, ALONG, PISTON }

    /** O que manda no movimento: o eixo do controlador, o trabalho dele, ou o proprio bloco (saidas extras). */
    enum Drive { SHAFT, WORK, OWN }

    /**
     * @param cx centro do giro (dezesseis avos)
     * @param amplitude curso do deslizamento (dezesseis avos)
     * @param shift fase somada (rad)
     * @param lift quanto sobe com o giro, no regulador de bolas (dezesseis avos)
     * @param pulse quanto pulsa, nos nucleos (fracao do tamanho)
     */
    record Piece(String model, Orient orient, Kind kind, Vector3f axis, double cx, double cy, double cz, double ratio, double amplitude, Phase phase, double shift, Drive drive,
            double lift, double pulse) {
        Piece withShift(double radians) {
            return new Piece(model, orient, kind, axis, cx, cy, cz, ratio, amplitude, phase, radians, drive, lift, pulse);
        }

        Piece driven(Drive by) {
            return new Piece(model, orient, kind, axis, cx, cy, cz, ratio, amplitude, phase, shift, by, lift, pulse);
        }

        Piece lifting(double pixels) {
            return new Piece(model, orient, kind, axis, cx, cy, cz, ratio, amplitude, phase, shift, drive, pixels, pulse);
        }

        Piece pulsing(double fraction) {
            return new Piece(model, orient, kind, axis, cx, cy, cz, ratio, amplitude, phase, shift, drive, lift, fraction);
        }
    }

    private static Piece spin(String model, Orient orient, Vector3f axis, double cx, double cy, double cz, double ratio, Phase phase) {
        return new Piece(model, orient, Kind.SPIN, axis, cx, cy, cz, ratio, 0.0, phase, 0.0, Drive.SHAFT, 0.0, 0.0);
    }

    private static Piece slide(String model, Vector3f axis, double ratio, double pixels, Phase phase) {
        return new Piece(model, Orient.FACE, Kind.SLIDE, axis, 0, 0, 0, ratio, pixels, phase, 0.0, Drive.SHAFT, 0.0, 0.0);
    }

    private static Piece still(String model, Orient orient) {
        return new Piece(model, orient, Kind.STILL, Z, 0, 0, 0, 0.0, 0.0, Phase.NONE, 0.0, Drive.SHAFT, 0.0, 0.0);
    }

    static final Piece ENGINE_CRANK = spin("ind_crank", Orient.AXIS, Z, 8, 8, 8, SLOW, Phase.ALONG);
    /** Disco de pas centrado no rotor: passa para os blocos de pas em volta. */
    static final Piece BLADE_DISC = spin("ind_blade_disc", Orient.AXIS, Z, 8, 8, 8, 1.5 * SLOW, Phase.NONE);
    private static final Piece FAN = spin("ind_fan", Orient.FACE, Z, 8, 8, 3, 2.0 * SLOW, Phase.NONE);

    private static final Map<String, List<Piece>> BY_BLOCK = Map.ofEntries(
            Map.entry("engine_crankshaft", List.of(ENGINE_CRANK)),
            Map.entry("engine_cylinder", List.of(slide("ind_piston", Z, SLOW, 2.6, Phase.PISTON))),
            Map.entry("engine_spark_head", List.of(slide("ind_rocker_a", Z, SLOW / 2.0, .6, Phase.PISTON), slide("ind_rocker_b", Z, SLOW / 2.0, .6, Phase.PISTON).withShift(Math.PI))),
            Map.entry("engine_diesel_head", List.of(slide("ind_rocker_a", Z, SLOW / 2.0, .6, Phase.PISTON), slide("ind_rocker_b", Z, SLOW / 2.0, .6, Phase.PISTON).withShift(Math.PI))),
            Map.entry("engine_cooler", List.of(FAN)),
            Map.entry("motor_rotor", List.of(spin("ind_rotor", Orient.AXIS, Z, 8, 8, 8, SLOW, Phase.NONE))),
            Map.entry("motor_bearing", List.of(still("ind_bearing_house", Orient.AXIS), spin("ind_bearing_race", Orient.AXIS, Z, 8, 8, 8, SLOW, Phase.NONE))),
            Map.entry("motor_exciter", List.of(spin("ind_slip_rings", Orient.AXIS, Z, 8, 8, 8, SLOW, Phase.NONE))),
            Map.entry("motor_fan", List.of(FAN)),
            Map.entry("motor_output", List.of(spin("ind_output", Orient.AXIS, Z, 8, 8, 8, SLOW, Phase.NONE).driven(Drive.OWN))),
            Map.entry("turbine_rotor", List.of(spin("ind_turbine_shaft", Orient.AXIS, Z, 8, 8, 8, 1.5 * SLOW, Phase.NONE))),
            Map.entry("turbine_piston", List.of(slide("ind_piston_rod", Z, SLOW, 3.0, Phase.PISTON))),
            Map.entry("turbine_distributor", List.of(slide("ind_valve_rod", Z, SLOW, 1.0, Phase.PISTON).withShift(Math.PI / 2.0))),
            Map.entry("turbine_regulator", List.of(spin("ind_governor", Orient.WORLD, Y, 8, 8, 8, 2.0 * SLOW, Phase.NONE).lifting(2.4))),
            Map.entry("turbine_cooling", List.of(FAN)),
            Map.entry("core_flux_core", List.of(spin("ind_flux_crystal", Orient.WORLD, Y, 8, 8, 8, 0.5, Phase.NONE).driven(Drive.WORK).pulsing(.06))),
            Map.entry("core_aether_core", List.of(spin("ind_aether_orb", Orient.WORLD, Y, 8, 8, 8, 0.3, Phase.NONE).driven(Drive.WORK).pulsing(.08))),
            Map.entry("core_stabilizer", List.of(spin("ind_stab_ring_a", Orient.FACE, Z, 8, 8, 8, 1.0, Phase.NONE).driven(Drive.WORK),
                    spin("ind_stab_ring_b", Orient.FACE, X, 8, 8, 8, -1.4, Phase.NONE).driven(Drive.WORK))),
            Map.entry("core_cooling", List.of(FAN.driven(Drive.WORK))),
            Map.entry("core_converter", List.of(spin("ind_converter_drum", Orient.FACE, Z, 8, 8, 8, 0.6, Phase.NONE).driven(Drive.WORK))));

    private AssemblyParts() {}

    static List<Piece> of(String block) {
        return BY_BLOCK.getOrDefault(block, List.of());
    }

    /** Todos os modelos, para o jogo carregar. */
    static List<String> models() {
        return Stream.concat(BY_BLOCK.values().stream().flatMap(List::stream).map(Piece::model), Stream.of(ENGINE_CRANK.model(), BLADE_DISC.model(), "ind_flange")).distinct().toList();
    }
}
