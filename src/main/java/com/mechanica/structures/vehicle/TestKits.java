package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.Airfoil;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.ControlSurface;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.FlightControls;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.aero.WingStrip;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.buoyancy.Aerostat;
import com.mechanica.physics.buoyancy.Atmosphere;
import com.mechanica.physics.buoyancy.EnvelopeFinder;
import com.mechanica.physics.buoyancy.EnvelopeSpec;
import com.mechanica.physics.buoyancy.GasCell;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.physics.propulsion.Propeller;
import com.mechanica.physics.propulsion.PropellerSpec;
import com.mechanica.physics.propulsion.RotorMount;
import com.mechanica.physics.propulsion.WheelTraction;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Pecas invisiveis do tamanho certo para uma estrutura, para testar a pilotagem antes de existirem os blocos de motor,
 * asa e roda. So para teste: nao pesam, nao gastam energia e nao sao salvas.
 */
public final class TestKits {
    /** Acima disso o envelope de teste ficaria grande demais. */
    public static final double MAX_MASS_KG = 20_000.0;
    private static final double G = Constants.STANDARD_GRAVITY;
    private static final double AIR = AirState.SEA_LEVEL_DENSITY;
    private static final FluidProperties HELIUM = new FluidProperties(FluidPhase.GAS, 0, 0.0040026, 1.96e-5, 5193, 80, 3000);

    private TestKits() {}

    public static VehicleParts of(VehicleKind kind, MassProperties mass, GridBox bounds, FlightAxes axes) {
        if (mass.massKg() > MAX_MASS_KG) {
            throw new IllegalArgumentException("Pesada demais para o kit: " + mass.massKg());
        }
        return switch (kind) {
            case AIRPLANE -> airplane(mass, bounds, axes);
            case AIRSHIP -> airship(mass, bounds, axes);
            case HELICOPTER -> helicopter(mass, bounds, axes);
            case GROUND -> new VehicleParts(List.of(), List.of(), null, null, null, wheels(mass, bounds, axes),
                    List.of(DriveLine.direct(20.0 * mass.massKg(), List.of(0, 1, 2, 3))), Set.of(), 20.0 * mass.massKg());
            case INERT, BOAT, SUBMARINE, CRAFT -> VehicleParts.NONE;
        };
    }

    /** Ponto em relacao ao centro de massa: frente, direita, cima. */
    private static Vector3d at(MassProperties mass, FlightAxes axes, double front, double right, double up) {
        return new Vector3d(mass.center()).fma(front, axes.forward()).fma(right, axes.right()).fma(up, axes.up());
    }

    /** Quanto a estrutura se estende do centro de massa numa direcao. */
    private static double reach(MassProperties mass, GridBox b, Vector3dc dir) {
        double best = 0.0;
        for (int i = 0; i < 8; i++) {
            Vector3d corner = new Vector3d((i & 1) == 0 ? b.min().x() : b.max().x() + 1, (i & 2) == 0 ? b.min().y() : b.max().y() + 1,
                    (i & 4) == 0 ? b.min().z() : b.max().z() + 1);
            best = Math.max(best, corner.sub(mass.center()).dot(dir));
        }
        return best;
    }

    /** Motor que da o empuxo pedido, com carga no disco de {@code pascals} e passo relativo ao diametro. */
    private static Engine engine(Vector3dc position, Vector3dc axis, boolean leftHanded, double thrust, double pascals, double pitch,
                                 FlightAxes axes) {
        double d = Math.sqrt(4.0 * thrust / (Math.PI * pascals));
        Propeller p = new Propeller(new PropellerSpec(d, pitch * d, 3, 0.05 * d, 2.0e-4 * thrust * d * d, 6000));
        double sample = 1000.0; // empuxo parado cresce com P^(2/3)
        double watts = sample * Math.pow(thrust / p.staticThrust(sample, AIR), 1.5);
        return new Engine(new RotorMount(p, position, axis, leftHanded), watts, axes);
    }

    private static VehicleParts helicopter(MassProperties m, GridBox b, FlightAxes axes) {
        double top = reach(m, b, axes.up());
        double thrust = 0.8 * m.massKg() * G; // dois rotores em sentidos opostos: 1,6 vez o peso
        return new VehicleParts(List.of(engine(at(m, axes, 0, 0, top + 1.5), axes.up(), false, thrust, 250, 0.6, axes),
                engine(at(m, axes, 0, 0, top + 2.5), axes.up(), true, thrust, 250, 0.6, axes)), List.of(), null, null, null, List.of(), List.of(), Set.of(), 0.0);
    }

    private static VehicleParts airship(MassProperties m, GridBox b, FlightAxes axes) {
        double perM3 = AIR * (1.0 - HELIUM.molarMass() / Atmosphere.AIR_MOLAR_MASS);
        int width = Math.max(3, (int) Math.ceil(Math.cbrt(1.1 * m.massKg() / perM3 / 2.0)));
        int bottom = b.max().y() + 2;
        int cx = (int) Math.round(m.center().x() - 0.5 * width);
        int cz = (int) Math.round(m.center().z() - 0.5 * width);
        boolean alongX = Math.abs(axes.forward().x()) > 0.5;
        int sx = alongX ? 2 * width : width;
        int sz = alongX ? width : 2 * width;
        int x0 = alongX ? cx - width / 2 : cx;
        int z0 = alongX ? cz : cz - width / 2;
        Set<GridPos> shell = new HashSet<>();
        for (int x = -1; x <= sx; x++) {
            for (int y = -1; y <= width; y++) {
                for (int z = -1; z <= sz; z++) {
                    if (x < 0 || y < 0 || z < 0 || x == sx || y == width || z == sz) {
                        shell.add(new GridPos(x0 + x, bottom + y, z0 + z));
                    }
                }
            }
        }
        Atmosphere sea = Atmosphere.still(0.0, 1.0);
        GasCell gas = new GasCell(EnvelopeFinder.find(shell, Set.of(), Face.UP).get(0), EnvelopeSpec.CANVAS, HELIUM, 0.0, sea.kelvin());
        gas.fill(m.massKg() / (Atmosphere.AIR_MOLAR_MASS / HELIUM.molarMass() - 1.0), sea.kelvin(), sea); // equilibra o peso
        double middle = bottom + 0.5 * width - m.center().y();
        double side = 0.5 * width + 2.0;
        double weight = m.massKg() * G;
        List<Engine> engines = List.of(engine(at(m, axes, 0, -side, middle), axes.forward(), false, 0.15 * weight, 300, 0.6, axes),
                engine(at(m, axes, 0, side, middle), axes.forward(), true, 0.15 * weight, 300, 0.6, axes),
                engine(at(m, axes, 0, 0, 0), axes.up(), false, 0.15 * weight, 300, 0.6, axes));
        return new VehicleParts(engines, List.of(), null, new Aerostat(m, List.of(gas)), new BodyDrag(shell), List.of(), List.of(), Set.of(), 0.0);
    }

    private static VehicleParts airplane(MassProperties m, GridBox b, FlightAxes axes) {
        double weight = m.massKg() * G;
        double area = weight / (0.5 * AIR * 20.0 * 20.0 * 0.6); // sustenta o peso a 20 m/s
        double span = Math.sqrt(8.0 * area);
        double chord = area / span;
        Airfoil wing = Airfoil.cambered(8.0);
        List<LiftingSurface> fixed = new ArrayList<>();
        List<ControlSurface> moving = new ArrayList<>();
        for (double side : new double[] {-0.375, -0.125, 0.125, 0.375}) {
            LiftingSurface s = new LiftingSurface(at(m, axes, -0.1 * chord, side * span, 0), axes.forward(), axes.up(), area / 4.0, wing);
            if (Math.abs(side) > 0.25) {
                moving.add(new ControlSurface(new WingStrip(s, chord, span / 4.0), 0.25, 0.35, 2.0, 1.0e6));
            } else {
                fixed.add(s);
            }
        }
        double tail = Math.max(3.5 * chord, reach(m, b, new Vector3d(axes.forward()).negate()));
        double tailChord = Math.sqrt(0.2 * area / 4.0);
        moving.add(new ControlSurface(new WingStrip(new LiftingSurface(at(m, axes, -tail, 0, 0), axes.forward(), axes.up(), 0.2 * area,
                Airfoil.flat(4.0)), tailChord, 4.0 * tailChord), 0.4, 0.4, 2.0, 1.0e6));
        moving.add(new ControlSurface(new WingStrip(new LiftingSurface(at(m, axes, -tail, 0, 0.5 * tailChord), axes.forward(), axes.right(),
                0.12 * area, Airfoil.flat(2.0)), tailChord, 2.0 * tailChord), 0.4, 0.4, 2.0, 1.0e6));
        double nose = reach(m, b, axes.forward()) + 1.0;
        return new VehicleParts(List.of(engine(at(m, axes, nose, 0, 0), axes.forward(), false, 0.25 * weight, 300, 1.0, axes),
                engine(at(m, axes, nose + 0.5, 0, 0), axes.forward(), true, 0.25 * weight, 300, 1.0, axes)), fixed,
                new FlightControls(moving, null), null, null, wheels(m, b, axes), List.of(), Set.of(), 0.0);
    }

    /** Quatro rodas nos cantos, afastadas o bastante para nao tombar. */
    private static List<Wheel> wheels(MassProperties m, GridBox b, FlightAxes axes) {
        double front = Math.max(1.5, reach(m, b, axes.forward()) - 0.5);
        double back = Math.max(1.5, reach(m, b, new Vector3d(axes.forward()).negate()) - 0.5);
        double height = reach(m, b, axes.down());
        double wide = Math.max(Math.max(1.5, 1.2 * height), Math.min(reach(m, b, axes.right()), reach(m, b, axes.right().negate())));
        double half = Math.min(front, back); // mesmo peso nas quatro
        List<Wheel> out = new ArrayList<>();
        for (double f : new double[] {half, -half}) {
            for (double r : new double[] {wide, -wide}) {
                // comeca dentro do bloco de baixo, para achar o chao mesmo encostado nele
                out.add(new Wheel(at(m, axes, f, r, -height + 0.5), new WheelTraction(0.4, 0.02), 0.9, f > 0.0 ? 1.0 : 0.0, Suspension.NORMAL, false, Tire.PLAIN_SMALL, null));
            }
        }
        return out;
    }
}
