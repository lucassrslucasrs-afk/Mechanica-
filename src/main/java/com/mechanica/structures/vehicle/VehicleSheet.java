package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.aero.StabilityAnalysis;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.collision.Terrain;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.physics.Constants;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Vector3d;

/**
 * Ficha de um veiculo parado, para a oficina. O que nao se aplica a ele vale NaN.
 *
 * @param watts potencia de todos os motores
 * @param neededWatts para subir uma rampa de 10% a 36 km/h com o peso de agora
 * @param rpm rotacao do eixo do motor na potencia toda
 * @param wheelTorque nas rodas, na marcha mais forte (N m)
 * @param topSpeed no plano, em estrada (m/s)
 * @param spareKg carga que ainda cabe antes de o pneu, a mola ou o chassi mais apertado chegar ao limite; negativa se ja passou
 * @param driven rodas que um motor gira
 * @param roadGrip aderencia media dos pneus na estrada, e na terra
 * @param frame peso sobre o chassi em relacao ao que ele aguenta
 * @param wear desgaste da peca mais gasta, de 0 a 1
 * @param problems tudo que o jogo avisaria ao montar
 * @param airframe o desenho das asas e o que ele faz no ar; nulo se nao for aviao
 */
public record VehicleSheet(VehicleKind kind, double massKg, double watts, double neededWatts, double rpm, double wheelTorque, double topSpeed, double spareKg, int driven, int wheels,
                           double roadGrip, double soilGrip, double frame, double wear, List<VehicleBuilder.Advice> problems,
                           Airframe airframe) {
    private static final double RAMP = 0.1;
    private static final double RAMP_SPEED = 10.0;
    private static final double STEP = 0.25;
    private static final double FASTEST = 150.0;
    /** Parte da frente e de tras de um corpo no vento: ver {@link BodyDrag}. */
    private static final double AIR = 1.1;

    /** Velocidade em que a estabilidade e medida (m/s). */
    private static final double CRUISE = 25.0;

    public VehicleSheet {
        problems = List.copyOf(problems);
    }

    /**
     * Asas de um aviao, medidas no desenho montado.
     *
     * @param spanMeters de uma ponta a outra da asa principal
     * @param areaM2 area da asa principal
     * @param aspect envergadura² / area: alta planeia melhor, baixa vira mais rapido
     * @param sweepDeg recuo das pontas; negativo avanca
     * @param dihedralDeg pontas para cima; negativo para baixo (anedro)
     * @param stallSpeed abaixo disto a asa nao segura o peso (m/s)
     * @param marginMeters quanto o centro de sustentacao fica atras do de massa; negativo nao se sustenta
     * @param pitch, yaw, roll +1 o ar endireita sozinho, 0 neutro, -1 piora
     * @param maxTakeoffKg o peso que as asas aguentam
     * @param payloadKg o que ainda cabe ate esse peso; negativo se ja passou
     */
    public record Airframe(double spanMeters, double areaM2, double aspect, double sweepDeg, double dihedralDeg, double stallSpeed, double marginMeters,
                           int pitch, int yaw, int roll, double maxTakeoffKg, double payloadKg) {
        public static final int SIZE = 12;

        public double[] values() {
            return new double[] {spanMeters, areaM2, aspect, sweepDeg, dihedralDeg, stallSpeed, marginMeters, pitch, yaw, roll, maxTakeoffKg, payloadKg};
        }

        public static Airframe of(double[] v) {
            return new Airframe(v[0], v[1], v[2], v[3], v[4], v[5], v[6], (int) v[7], (int) v[8], (int) v[9], v[10], v[11]);
        }
    }

    /** Asa principal: a que tem perfil curvo e esta deitada ou quase. */
    private static boolean main(LiftingSurface s, FlightAxes axes) {
        return s.airfoil().zeroLiftAngleRad() != 0.0 && Math.abs(s.up().dot(axes.up())) > 0.5;
    }

    /** As medidas das asas e a estabilidade em cruzeiro; nulo se nao for aviao ou nao tiver asa curva. */
    public static Airframe airframe(Vehicle vehicle, MassProperties mass, BodyDrag drag) {
        FlightAxes axes = vehicle.axes();
        List<LiftingSurface> wings = vehicle.parts().wings().stream().filter(w -> main(w, axes)).toList();
        if (vehicle.kind() != VehicleKind.AIRPLANE || wings.isEmpty()) {
            return null;
        }
        double middle = mass.center().dot(axes.right());
        double area = 0.0;
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        double dihedral = 0.0;
        // reta dos minimos quadrados: posicao para a frente contra a distancia ao meio, pesada pela area
        double sw = 0.0;
        double sx = 0.0;
        double sy = 0.0;
        double sxx = 0.0;
        double sxy = 0.0;
        for (LiftingSurface w : wings) {
            double side = w.position().dot(axes.right()) - middle;
            low = Math.min(low, side);
            high = Math.max(high, side);
            area += w.areaM2();
            dihedral += w.areaM2() * Math.asin(Math.clamp(-w.up().dot(axes.right()) * Math.signum(side), -1.0, 1.0));
            double x = Math.abs(side);
            double y = w.position().dot(axes.forward());
            sw += w.areaM2();
            sx += w.areaM2() * x;
            sy += w.areaM2() * y;
            sxx += w.areaM2() * x * x;
            sxy += w.areaM2() * x * y;
        }
        double spread = sw * sxx - sx * sx;
        double sweep = spread > 1.0e-9 ? Math.atan(-(sw * sxy - sx * sy) / spread) : 0.0;
        double span = Vehicle.span(wings, axes);
        List<LiftingSurface> all = new ArrayList<>(vehicle.parts().wings());
        if (vehicle.parts().controls() != null) {
            vehicle.parts().controls().surfaces().forEach(c -> all.add(c.strip().surface()));
        }
        RigidBody still = new RigidBody(mass, BodyState.atRest(new Vector3d()));
        StabilityAnalysis st = StabilityAnalysis.of(still, drag, all, axes.forward(), axes.up(), CRUISE, AirState.SEA_LEVEL_DENSITY);
        double weight = mass.massKg() * Constants.STANDARD_GRAVITY;
        int roll = st.rollStable(weight, span) ? 1 : st.rollStiffness() < -0.05 * weight * span ? -1 : 0;
        return new Airframe(span, area, span * span / area, Math.toDegrees(sweep), Math.toDegrees(dihedral / area), Glide.stallSpeed(vehicle.parts(), still, axes, AirState.SEA_LEVEL_DENSITY),
                st.marginMeters(), st.pitchStable() ? 1 : -1, st.yawStable() ? 1 : -1, roll, vehicle.maxTakeoffKg(), vehicle.maxTakeoffKg() - mass.massKg());
    }

    /**
     * @param vehicle com o chassi e o desgaste ja informados
     * @param problems avisos de {@link VehicleBuilder#problems}
     */
    public static VehicleSheet of(Vehicle vehicle, MassProperties mass, BodyDrag drag, List<VehicleBuilder.Advice> problems) {
        VehicleParts parts = vehicle.parts();
        double watts = parts.installedWatts();
        boolean ground = vehicle.kind() == VehicleKind.GROUND && !parts.wheels().isEmpty();
        double rpm = parts.lines().isEmpty() && parts.engines().isEmpty() && parts.screws().isEmpty() ? Double.NaN : DriveBuilder.RATED_OMEGA * 60.0 / (2.0 * Math.PI);
        double wear = vehicle.worstWear();
        if (!ground) {
            return new VehicleSheet(vehicle.kind(), mass.massKg(), watts, Double.NaN, rpm, Double.NaN, Double.NaN, Double.NaN, 0, parts.wheels().size(), Double.NaN, Double.NaN, Double.NaN, wear, problems,
                    airframe(vehicle, mass, drag));
        }
        double weight = mass.massKg() * Constants.STANDARD_GRAVITY;
        double[] rest = WheelLoads.of(parts.wheels(), mass, vehicle.axes());
        double road = 0.0;
        double soil = 0.0;
        for (int i = 0; i < rest.length; i++) {
            Tire tire = parts.wheels().get(i).tire();
            double part = 1.0 / rest.length;
            road += part * tire.grip(Terrain.ROAD);
            soil += part * tire.grip(Terrain.DIRT);
        }
        Set<Integer> driven = new HashSet<>();
        double torque = 0.0;
        for (DriveLine l : parts.lines()) {
            if (!l.jammed()) {
                driven.addAll(l.wheels());
                torque += l.maxForce() * l.wheels().stream().mapToDouble(i -> parts.wheels().get(i).tire().radius()).average().orElse(0.0);
            }
        }
        double worst = Math.max(vehicle.tireLoad(mass), vehicle.frame().ratio());
        double springs = vehicle.springLoad(mass);
        worst = Double.isNaN(springs) ? worst : Math.max(worst, springs);
        double hill = (rolling(parts, rest, RAMP_SPEED) + RAMP * weight) * RAMP_SPEED;
        return new VehicleSheet(vehicle.kind(), mass.massKg(), watts, hill, rpm, torque, topSpeed(parts, rest, area(drag, vehicle.axes())), mass.massKg() * (1.0 / Math.max(1.0e-3, worst) - 1.0), driven.size(),
                parts.wheels().size(), road, soil, vehicle.frame().ratio(), wear, problems, null);
    }

    /** Resistencia das rodas em estrada (N). */
    private static double rolling(VehicleParts parts, double[] rest, double speed) {
        double sum = 0.0;
        for (int i = 0; i < rest.length; i++) {
            double load = Math.max(0.0, rest[i]) * Constants.STANDARD_GRAVITY;
            sum += load * parts.wheels().get(i).tire().rolling(Terrain.ROAD, load, speed);
        }
        return sum;
    }

    private static double area(BodyDrag drag, FlightAxes axes) {
        for (Face f : Face.values()) {
            GridPos way = new GridPos(0, 0, 0).relative(f);
            if (axes.forward().dot(new Vector3d(way.x(), way.y(), way.z())) > 0.5) {
                return drag.referenceArea(f);
            }
        }
        return 0.0;
    }

    /** A maior velocidade em que alguma marcha ainda vence o chao e o ar. */
    private static double topSpeed(VehicleParts parts, double[] rest, double area) {
        double best = 0.0;
        for (double v = STEP; v <= FASTEST; v += STEP) {
            double against = rolling(parts, rest, v) + 0.5 * AirState.SEA_LEVEL_DENSITY * AIR * area * v * v;
            for (DriveSet.State gear : parts.drive().gears()) {
                double speed = v;
                if (gear.lines().stream().mapToDouble(l -> l.force(1.0, speed, 1.0)).sum() >= against) {
                    best = v;
                }
            }
        }
        return best;
    }
}
