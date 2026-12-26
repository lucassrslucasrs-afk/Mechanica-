package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.ControlSurface;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.FlightControls;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

/**
 * O que o aviao faz sozinho com o manche solto. Com motor, voa reto. Com pouco motor, desce, e o motor da so o que falta para ele nao
 * estolar; sem motor, abaixa o nariz e plana. Perto do chao arredonda a descida, para tocar a pista devagar.
 */
final class Glide {
    /** Abaixo desta aceleracao ele plana. */
    static final double LOW_THROTTLE = 0.35;
    /** Velocidade segura em relacao a do estol. */
    private static final double SAFE = 1.3;
    /** Descida com o acelerador no zero e o motor ligado (m/s). */
    private static final double APPROACH = 3.5;
    /** Motor para cada m/s que falta para a velocidade segura, e a altura em que ele corta de vez (m). */
    private static final double POWER_PER_SPEED = 0.35;
    /** Com o motor ligado, so baixa mais o nariz se ele nao der conta e faltar mais que isto (m/s). */
    private static final double PATIENCE = 3.0;
    private static final double CUT_HEIGHT = 0.7;
    /** Descida para cada m/s que falta, e a maior. */
    private static final double SINK_PER_SPEED = 1.5;
    private static final double MAX_SINK = 8.0;
    /** Altura em que comeca a arredondar (m), descida permitida por metro de altura, e no toque (m/s). */
    private static final double FLARE_HEIGHT = 18.0;
    private static final double FLARE_RATE = 0.25;
    private static final double TOUCHDOWN = 0.8;
    private static final double TURN_MARGIN = 1.1;
    private static final double MIN_BANK = Math.toRadians(15);
    private static final double MAX_BANK = Math.toRadians(50);
    /** Ate onde procura o chao (m). */
    static final double LOOK_DOWN = 40.0;

    private Glide() {}

    /** Velocidade em que as asas deixam de segurar o peso (m/s); infinita sem asa. */
    static double stallSpeed(VehicleParts parts, RigidBody body, FlightAxes axes, double density) {
        double hold = 0.0;
        List<LiftingSurface> flat = new ArrayList<>(parts.wings());
        List<LiftingSurface> tails = parts.wings().stream().filter(s -> s.airfoil().zeroLiftAngleRad() == 0.0).toList();
        FlightControls controls = parts.controls();
        for (int i = 0; controls != null && i < controls.surfaces().size(); i++) {
            if (controls.role(i, body, axes) != FlightControls.Role.ELEVATOR) {
                ControlSurface s = controls.surfaces().get(i);
                flat.add(s.at(controls.lowered()));
            }
        }
        for (LiftingSurface s : flat) {
            if (s.up().dot(axes.up()) > 0.5 && !tails.contains(s)) {
                hold += s.areaM2() * s.airfoil().liftSlope() * s.airfoil().stallAngleRad();
            }
        }
        return hold == 0.0 || density == 0.0 ? Double.POSITIVE_INFINITY : Math.sqrt(2.0 * body.massKg() * Constants.STANDARD_GRAVITY / (density * hold));
    }

    /** Quantas vezes mais firme ele controla a descida, e mais ainda perto do chao. */
    static double firmness(double throttle, double height) {
        return throttle >= LOW_THROTTLE ? 1.0 : height < FLARE_HEIGHT ? 4.0 : 2.0;
    }

    /** Quanto o motor da sozinho, de 0 a 1, para manter a velocidade segura numa descida. */
    static double idle(double throttle, double speed, double stall, double height) {
        return throttle >= LOW_THROTTLE || height < CUT_HEIGHT || !Double.isFinite(stall) ? 0.0 : Math.clamp(POWER_PER_SPEED * (SAFE * stall + 1.0 - speed), 0.0, 1.0);
    }

    /** Subida que o aviao procura (m/s); negativa desce. @param powered motor ligado e com carvao @param height do chao ate as rodas (m) */
    static double climb(boolean powered, double throttle, double speed, double stall, double height) {
        if (throttle >= LOW_THROTTLE || !Double.isFinite(stall)) {
            return 0.0;
        }
        double sink = Math.clamp(APPROACH * (1.0 - throttle / LOW_THROTTLE) + SINK_PER_SPEED * Math.max(0.0, SAFE * stall - speed - (powered ? PATIENCE : 0.0)), 0.0, MAX_SINK);
        return -(height < FLARE_HEIGHT ? Math.min(sink, Math.max(TOUCHDOWN, FLARE_RATE * height)) : sink);
    }

    /** Maior inclinacao numa curva (rad): devagar, uma curva fechada pede mais sustentacao do que a asa da. */
    static double bank(double speed, double stall) {
        double spare = Math.min(1.0, Math.pow(TURN_MARGIN * stall / Math.max(speed, 1.0), 2));
        return Double.isFinite(stall) ? Math.clamp(Math.acos(spare), MIN_BANK, MAX_BANK) : MAX_BANK;
    }

    /** Do ponto ate o chao (m), ate {@link #LOOK_DOWN}. */
    static double height(TerrainView terrain, Vector3d from) {
        int x = (int) Math.floor(from.x);
        int z = (int) Math.floor(from.z);
        for (int y = (int) Math.floor(from.y); y > from.y - LOOK_DOWN; y--) {
            GridPos p = new GridPos(x, y, z);
            if (terrain.isLoaded(p) && (!terrain.shape(p).boxes().isEmpty() || terrain.waterTop(p) > 0.0)) {
                return Math.max(0.0, from.y - y - 1.0);
            }
        }
        return LOOK_DOWN;
    }
}
