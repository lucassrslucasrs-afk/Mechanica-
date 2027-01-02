package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.aero.PilotInput;
import com.mechanica.physics.aero.StabilityAnalysis;
import com.mechanica.physics.aero.StabilityAssist;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.ImplicitLoad;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.buoyancy.Atmosphere;
import com.mechanica.physics.buoyancy.WaterSurface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.AirState;
import java.util.stream.Stream;
import com.mechanica.mechanical.grid.Differential;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Nucleo de qualquer veiculo: le os comandos, controla motores e superficies e aplica as forcas ao corpo da estrutura.
 * O que muda de um tipo para outro sao as {@link VehicleParts}. Usar so na thread de simulacao do servidor.
 */
public final class Vehicle {
    private static final double SPOOL_SECONDS = 2.0;
    private static final double THROTTLE_PER_SECOND = 0.5;
    // controle de altitude
    private static final double CLIMB_SPEED = 4.0;
    private static final double ALTITUDE_GAIN = 0.6;
    private static final double CLIMB_GAIN = 1.5;
    private static final double MAX_VERTICAL_ACCELERATION = 3.0;
    // controle de atitude do helicoptero
    private static final double MAX_TILT = Math.toRadians(18);
    private static final double BRAKE_TILT_PER_SPEED = 0.06;
    private static final double ATTITUDE_STIFFNESS = 4.0;
    private static final double ATTITUDE_DAMPING = 4.0;
    /** Maior inclinacao do disco do rotor (rad). */
    private static final double MAX_CYCLIC = 0.2;
    /** Quanto disso pode ser gasto so para compensar o peso fora do centro. */
    private static final double TRIM_CYCLIC = 0.12;
    private static final double TURN_RATE = 0.6;
    private static final double TURN_GAIN = 1.5;
    /** Torcao que sobra sem nada segurar, em relacao ao maior torque, e a folga que o rotor de cauda precisa ter. */
    private static final double YAW_SLACK = 0.02;
    private static final double YAW_MARGIN = 1.3;
    // dirigivel
    private static final double MAX_AIRSHIP_PITCH = Math.toRadians(18);
    private static final double PITCH_LEAD_SECONDS = 1.0;
    // voo reto do aviao
    private static final double PITCH_PER_CLIMB = 0.05;
    private static final double TRIM_PER_CLIMB = 0.03;
    private static final double MAX_TRIM = 0.9;
    /** Altura em que ele se nivela: a que alcanca em tantos segundos subindo como ao soltar o manche; e com que pressa volta a ela. */
    private static final double LEVEL_LEAD = 1.5;
    private static final double LEVEL_GAIN = 0.3;
    private static final double LEVEL_SPEED = 2.0;
    /** O comando perde forca ao chegar perto destas inclinacoes: ninguem da uma cambalhota sem querer. */
    private static final double MAX_CLIMB_PITCH = Math.toRadians(30);
    /** Manche extra numa curva: a asa inclinada segura menos o peso. */
    private static final double TURN_PITCH = 0.8;
    private static final double ATTITUDE_LEAD_SECONDS = 0.5;
    // chao
    private static final double MAX_STEER = 0.5;
    /** Quanto o leme vira por segundo (rad). */
    private static final double HELM_RATE = 1.0;
    /** Velocidade em que o leme ja vira so a metade (m/s): depressa, a agua o empurra muito mais. */
    private static final double HELM_SPEED = 20.0;
    /** Acima disto (m/s) o barco freia com toda a re. */
    private static final double STOPPING_SPEED = 2.0;
    /** Velocidade em que o volante ja vira a metade (m/s). */
    private static final double STEER_SPEED = 10.0;
    /** Parte da forca de lado que faria capotar. */
    private static final double ROLLOVER_SHARE = 0.5;
    /** O mesmo para empinar ao acelerar ou frear. */
    private static final double TIPPING_SHARE = 0.9;
    /** Quanto disso sobra numa curva, em que ele ja inclina para o lado. */
    private static final double TURNING_SHARE = 0.6;
    /** Seno da inclinacao em que o volante comeca a ceder; no dobro dela sobra o minimo. */
    private static final double LEAN = 0.15;
    /** Estabilizador: seno da inclinacao em que comeca, quanto depois chega a forca toda, freio do giro (1/s) e cosseno em que desiste. */
    private static final double STEADY_FROM = 0.15;
    private static final double STEADY_RANGE = 0.25;
    private static final double STEADY_RATE = 8.0;
    private static final double STEADY_LIMIT = 0.5;
    private static final double MIN_STEER_LEFT = 0.1;
    /** Quantas vezes a mola segura o veiculo mais do que o peso o derruba. */
    private static final double UPRIGHTNESS = 2.5;
    /** Seno do angulo a partir do qual o veiculo sem rodas da frente no chao para de ser empurrado. */
    private static final double REARING = 0.2;
    /** Rodas mais perto do meio que isto (m) nao seguram o veiculo de lado. */
    private static final double MIN_TRACK = 0.3;
    /** Forca maxima de arrancada, em relacao ao peso. */
    private static final double MAX_DRIVE = 0.6;
    /** O mesmo sobre esteiras, que espalham a forca por todo o comprimento. */
    private static final double TRACK_DRIVE = 0.85;
    /** Curva das esteiras: giro com cada lado na sua velocidade e freando a de dentro (rad/s), em quanto tempo chega la (s) e a aderencia de lado que sobra. */
    private static final double CROSS_RATE = 0.9;
    private static final double BRAKE_RATE = 0.6;
    private static final double TURN_SECONDS = 0.15;
    private static final double PLOWING = 0.36;
    /** Parte da aderencia que a curva pode usar. */
    private static final double TURN_GRIP = 0.95;
    /** Mais devagar que isto (m/s) frear um lado nao vira nada. */
    private static final double ROLLING = 0.3;
    private static final double MOVING_SPEED = 0.3;
    /** Giro do motor parado, em relacao ao maximo. */
    private static final double IDLE_REVS = 0.15;
    /** Motor ligado sem fazer forca, na escala de {@link #effort}. */
    public static final double IDLE_EFFORT = 0.2;
    /** Mais devagar que isto (m/s), um carro sem forca nas rodas nao sai rolando sozinho. */
    private static final double PARKED_SPEED = 0.5;
    /** Mais devagar que isto (m/s) um submarino que desce ja parou de descer. */
    private static final double SETTLED_SPEED = 0.05;
    /** Abaixo disso (m/s) a asa nao trabalha e o aviso de estol nao faz sentido. */
    private static final double MIN_AIRSPEED = 5.0;

    private VehicleParts parts;
    /** Partes que se mexem em relacao a das rodas, ou nulo; as rodas como foram montadas, e a parte de cada uma. */
    private Limbs limbs;
    private List<Wheel> straight = List.of();
    private int[] limbOf;
    private boolean bends;
    private double extraWatts;
    private Hydraulics oil;
    private EnumSet<VehicleState.Warning> extraWarnings = EnumSet.noneOf(VehicleState.Warning.class);
    private final FlightAxes axes;
    private final VehicleKind kind;
    private final Ignition ignition = new Ignition();
    private boolean slowing;
    private double spool;
    private double throttle;
    private double holdAltitude = Double.NaN;
    private boolean grounded;
    private double steering;
    /** Do topo da suspensao ate o eixo de cada roda (m). */
    private final double[] axles;
    private final WheelState[] wheels;
    private final RidePairs pairs;
    /** Pressao das bolsas de ar, de 0 a 1; altura escolhida, de -1 a 1; e a de agora. */
    private double pressure;
    private int ride;
    private double raised;
    /** A maior aderencia entre os pneus. */
    private final double grippiest;
    private FrameLoad frame = FrameLoad.NONE;
    private boolean bent;
    /** Quanto falta para o chassi entortar: 1 = ja. */
    private double fatigue;
    private double trim;
    /** O que o desenho do aviao permite de ajuda, e a massa para a qual foi medido. */
    private StabilityAnalysis stability;
    /** Esforco na asa agora (1 = no limite) e o peso maximo dela. */
    private double airStress = Double.NaN;
    private double maxTakeoff = Double.NaN;
    /** Faixas de asa estragadas neste voo, que ainda nao foram para os blocos; e as estragadas desde a montagem. */
    private final List<Integer> newlyTorn = new java.util.ArrayList<>();
    private final java.util.Map<Integer, LiftingSurface> tornWings = new java.util.HashMap<>();
    /** Segundos que o aviso de pouso duro ainda fica no painel. */
    private double hardLanding;
    private boolean wasGrounded = true;
    /** Ja montado com asa estragada. */
    private boolean tornAtStart;
    /** Velocidade em que a estabilidade e medida (m/s). */
    private static final double CRUISE = 25.0;
    /** Tempo para o esforco mostrado alcancar o de verdade (s). */
    private static final double STRESS_SMOOTHING = 0.3;
    /** Carga de ruptura: alem do limite, a faixa que mais sustenta rasga (1,5 vezes o limite, como num aviao de verdade). */
    static final double ULTIMATE = 1.5;
    /** Descida no toque a partir da qual o pouso e duro, e a partir da qual e batida (m/s). */
    static final double HARD_TOUCH = 3.5;
    static final double CRASH_TOUCH = 8.0;
    /** Desgaste da suspensao e do pneu por m/s acima do pouso duro. */
    private static final double TOUCH_WEAR = 0.04;
    private static final double HARD_LANDING_SHOWN = 4.0;
    private double stabilityKg = Double.NaN;
    private Instruments instruments;
    private double effort;
    private boolean pushed;
    private double water = 1000.0;
    /** So avisa que falta forca se faltar mais que isto: um motor quente ja perde um tiquinho. */
    private static final double ENOUGH = 1.02;
    /** Reversor dos jatos: parte do empuxo, e ate que velocidade trabalha (m/s). */
    private static final double REVERSE = 0.4;
    private static final double REVERSE_SPEED = 8.0;
    /** Vezes a velocidade de estol a partir das quais os comandos cedem: depressa, a mesma superficie faz muito mais forca. */
    private static final double FULL_COMMAND = 2.0;
    /** Tempo do trem de pouso para se recolher (s). */
    private static final double FOLD_SECONDS = 2.5;
    /** Area que cada perna baixada opoe ao vento (m2), ja com o coeficiente. */
    private static final double LEG_DRAG = 0.35;
    /** Altura em que avisa que ele esta recolhido (m). */
    private static final double GEAR_WARNING = 15.0;
    private static final int FLAP_STAGES = 2;
    /** Chassi vergado: as rodas arrastam mais, ate este tanto. */
    private static final double RUB = 3.0;
    private static final double MOST_RUB = 5.0;
    /** Pancada mais forte que conta, em relacao ao peso. */
    private static final double HARDEST_KNOCK = 3.0;
    /** Andando com o dobro do que aguenta, um chassi comum entorta neste tempo (s); e quanto ele se recupera por segundo. */
    private static final double BENDS_IN = 8.0;
    private static final double RELIEF = 0.02;
    /** Quanto cada degrau da suspensao a ar levanta ou abaixa (m), e o tempo dele (s). */
    private static final double RIDE_STEP = 0.2;
    private static final double RIDE_SECONDS = 2.5;
    /** Ar: tempo para um compressor encher uma bolsa (s), quanto vaza por segundo, o que cada degrau gasta, quando torna a encher e quando ja nao segura. */
    private static final double FILL_SECONDS = 4.0;
    private static final double LEAK = 2.0e-4;
    private static final double RAISE_COST = 0.15;
    private static final double REFILL = 0.85;
    private static final double EMPTY = 0.05;
    /** Oleo: o que cada cilindro da suspensao toma enquanto sobe (L/s), e o tempo para ele chegar na pressao toda (s). */
    private static final double STRUT_LITERS = 1.0;
    private static final double STRUT_SECONDS = 2.0;
    private static final double COMPRESSOR_WATTS = 5000.0;
    /** Mais devagar que isto (m/s) a suspensao esta parada: nao gasta. */
    private static final double STILL = 0.02;
    private double springs = Double.NaN;
    private double brakeHeat = Double.NaN;
    /** Eixo em volta do qual o veiculo vira (m, na frente), distancia dele ate as rodas que viram e o meio entre os lados. */
    private final double pivot;
    private final double wheelbase;
    /** Distancia entre os eixos que da o raio da curva (m). */
    private final double bend;
    private final double middle;
    private boolean filling;
    private double struts;
    /** Volante com caixa de direcao; com as rodas de tracao livres para girar diferente; e com elas presas uma na outra. */
    private static final double BOX_STEER = 1.35;
    /** Direcao hidraulica com pressao e sem: sem ela o volante fica duro. */
    static final double OIL_STEER = 1.55;
    private static final double STIFF_STEER = 0.6;
    private static final double FREE_STEER = 1.1;
    private static final double LOCKED_STEER = 0.7;
    /** Mais devagar que isto (m/s) uma roda presa na outra nao raspa. */
    private static final double SCRUB_SPEED = 0.2;
    private boolean locked;
    private boolean parked;
    /** Giro do veiculo (rad/s); positivo = direita. */
    private double yaw;
    private static final double FLAP_RESERVE = 0.3;
    private final Gearbox gearbox;
    private final boolean retractable;
    private boolean gearUp;
    /** 0 = baixado, 1 = recolhido. */
    private double folded;
    private int flapStage;
    private FlightReading flight = FlightReading.NONE;
    private final Ballast ballast;
    /** Nulo se nao e uma nave. */
    private final Hover hover;
    private Ballast.Water around = Ballast.Water.NONE;

    public Vehicle(VehicleParts parts, FlightAxes axes) {
        this.parts = parts;
        this.axes = axes;
        this.kind = VehicleKind.of(parts);
        this.gearbox = new Gearbox(parts.drive());
        this.retractable = parts.wheels().stream().anyMatch(Wheel::folds);
        this.hover = kind == VehicleKind.CRAFT ? new Hover(parts.thrusters(), parts.gyros(), axes) : null;
        this.ballast = new Ballast(parts.ballast(), axes);
        this.axles = parts.wheels().stream().mapToDouble(w -> w.travelMeters() - w.sink()).toArray();
        this.wheels = new WheelState[axles.length];
        Arrays.setAll(wheels, i -> new WheelState());
        this.pairs = new RidePairs(parts.wheels(), axes);
        double[] along = parts.wheels().stream().mapToDouble(w -> new Vector3d(w.mount()).dot(axes.forward())).toArray();
        double[] across = parts.wheels().stream().mapToDouble(w -> new Vector3d(w.mount()).dot(axes.right())).toArray();
        double ends = (Arrays.stream(along).max().orElse(0.0) + Arrays.stream(along).min().orElse(0.0)) / 2.0;
        this.pivot = parts.wheels().stream().filter(w -> w.steer() == 0.0).mapToDouble(w -> new Vector3d(w.mount()).dot(axes.forward())).average().orElse(ends);
        this.middle = (Arrays.stream(across).max().orElse(0.0) + Arrays.stream(across).min().orElse(0.0)) / 2.0;
        this.wheelbase = Math.max(1.0, Arrays.stream(along).map(a -> Math.abs(a - pivot)).max().orElse(1.0));
        boolean rear = parts.wheels().stream().anyMatch(w -> w.steer() < 0.0);
        double length = Arrays.stream(along).max().orElse(0.0) - Arrays.stream(along).min().orElse(0.0);
        this.bend = Math.max(1.0, rear ? 0.5 * length : length); // com as quatro virando, a curva fecha o dobro
        this.grippiest = parts.wheels().stream().mapToDouble(w -> w.tire().bestGrip()).max().orElse(1.0);
    }

    public VehicleKind kind() {
        return kind;
    }

    public VehicleParts parts() {
        return parts;
    }

    /**
     * O veiculo se dobra.
     *
     * @param limbOf parte de cada roda
     * @param steers o volante o dobra no meio
     */
    public void setLimbs(Limbs now, int[] limbOf, boolean steers) {
        this.limbs = now;
        this.limbOf = limbOf.clone();
        this.straight = parts.wheels();
        this.bends = steers;
        pose();
    }

    /** Os circuitos de oleo a bordo, ou nulo. */
    public void setOil(Hydraulics now) {
        oil = now;
    }

    /** O volante o dobra no meio. */
    public boolean bends() {
        return bends;
    }

    /** Poe as rodas onde cada parte esta agora. */
    public void pose() {
        List<Wheel> now = new ArrayList<>();
        for (int i = 0; i < limbOf.length; i++) {
            Wheel w = straight.get(i);
            now.add(limbOf[i] == 0 ? w : w.moved(limbs.place(limbOf[i], w.mount(), new Vector3d()), limbs.turn(limbOf[i])));
        }
        parts = parts.withWheels(now);
    }

    /** O que os bracos gastaram e o que ha para avisar deles, para o proximo passo. */
    public void setArms(double watts, boolean overloaded, boolean blocked) {
        extraWatts = watts;
        extraWarnings.clear();
        if (overloaded) {
            extraWarnings.add(VehicleState.Warning.WEAK_ARM);
        }
        if (blocked) {
            extraWarnings.add(VehicleState.Warning.BLOCKED_ARM);
        }
    }

    /** Alguma roda encostou no chao no ultimo passo. */
    public boolean grounded() {
        return grounded;
    }

    /** Angulo das rodas da frente no ultimo passo (rad); positivo = direita. */
    public double steering() {
        return steering;
    }

    public FlightAxes axes() {
        return axes;
    }

    /** Quanto o leme deste lugar esta virado (rad); positivo leva a ponta de tras para a direita. */
    public double helm(double x, double y, double z) {
        return parts.rudders().stream().filter(r -> new Vector3d(x, y, z).distance(r.position()) < 0.1).mapToDouble(r -> r.side() * steering / MAX_STEER * Rudder.MAX_ANGLE).findFirst().orElse(0.0);
    }

    public boolean running() {
        return ignition.running();
    }

    /** O motor de arranque esta girando. */
    public boolean cranking() {
        return ignition.cranking();
    }

    /** O piloto virou a chave: da a partida, desiste dela ou desliga. */
    public void turnKey() {
        turnKey(parts.installedWatts());
    }

    /** @param crankWatts potencia dos motores que precisam de partida; os eletricos ligam na hora */
    public void turnKey(double crankWatts) {
        ignition.turnKey(crankWatts);
    }

    /** Verdadeiro se as rodas estao freando no ultimo passo, com o veiculo ligado. */
    public boolean braking() {
        return slowing;
    }

    /** Liga ou desliga na hora, sem partida. */
    public void setRunning(boolean on) {
        ignition.force(on);
    }

    /** kg por m3 da agua, na escala de peso dos blocos. */
    public void setWater(double density) {
        water = density;
    }

    /** O que a agua fez com o casco no passo anterior; so submarinos usam. */
    public void setAround(Ballast.Water now) {
        around = now;
    }

    /** Piloto automatico de uma nave. @param target para onde ir, ou nulo para desligar @return falso se nao e uma nave ligada */
    public boolean setCourse(Vector3dc target) {
        if (hover == null || target != null && !running()) {
            return false;
        }
        hover.setCourse(target);
        return true;
    }

    /** Destino do piloto automatico, ou nulo. */
    public Vector3dc course() {
        return hover == null ? null : hover.course();
    }

    /** Ponto mais alto do terreno no caminho (m no mundo). */
    public void setFloor(double height) {
        if (hover != null) {
            hover.setFloor(height);
        }
    }

    /** Alguem o empurra com a mao: um carro parado ou desligado solta o freio. */
    public void setPushed(boolean now) {
        pushed = now;
    }

    /** Quanto o peso dobra o chassi. @param crooked ha pecas dele ja tortas */
    public void setFrame(FrameLoad load, boolean crooked) {
        frame = load;
        bent = crooked;
        fatigue = 0.0;
    }

    public FrameLoad frame() {
        return frame;
    }

    /** O chassi nao aguentou: as pecas dele no pior corte entortam. */
    public boolean frameGivesWay() {
        return fatigue >= 1.0;
    }

    /** Desgaste do pneu de uma roda, de 0 a 1. */
    public double wear(int wheel) {
        return wheels[wheel].tire;
    }

    public double brakeWear(int wheel) {
        return wheels[wheel].brake;
    }

    public void setBrakeWear(int wheel, double wear) {
        wheels[wheel].brake = Math.clamp(wear, 0.0, 1.0);
    }

    public double springWear(int wheel) {
        return wheels[wheel].spring;
    }

    public double damperWear(int wheel) {
        return wheels[wheel].damper;
    }

    /** Desgaste de cada peca da roda, de 0 a 1. */
    public void setWear(int wheel, double tire, double spring, double damper) {
        wheels[wheel].tire = Math.clamp(tire, 0.0, 1.0);
        wheels[wheel].spring = Math.clamp(spring, 0.0, 1.0);
        wheels[wheel].damper = Math.clamp(damper, 0.0, 1.0);
    }

    /** Pressao das bolsas de ar, de 0 a 1. */
    public double pressure() {
        return pressure;
    }

    public void setPressure(double now) {
        pressure = Math.clamp(now, 0.0, 1.0);
    }

    /** Pressao presa nos cilindros da suspensao a oleo, de 0 a 1. */
    public double strutPressure() {
        return struts;
    }

    public void setStrutPressure(double now) {
        struts = Math.clamp(now, 0.0, 1.0);
    }

    private double pressure(Rig rig) {
        return rig != null && rig.oil() ? struts : pressure;
    }

    /** Suspensao a ar ou a oleo: normal, alta, baixa, e de novo. Falso se nao ha uma. */
    public boolean nextRide() {
        ride = !hasAir() && !hasStruts() ? 0 : ride == 1 ? -1 : ride + 1;
        return hasAir() || hasStruts();
    }

    private boolean hasStruts() {
        return parts.wheels().stream().anyMatch(w -> w.rig() != null && w.rig().oil());
    }

    private boolean hasAir() {
        return parts.wheels().stream().anyMatch(w -> w.rig() != null && w.rig().air());
    }

    /** O que falta na suspensao para levar este peso. */
    VehicleBuilder.Advice suspensionAdvice(MassProperties mass) {
        List<Rig> rigs = parts.wheels().stream().map(Wheel::rig).filter(Objects::nonNull).toList();
        if (rigs.stream().anyMatch(Rig::bare)) {
            return VehicleBuilder.Advice.NO_SPRING;
        }
        if (hasAir() && parts.compressors() == 0) {
            return VehicleBuilder.Advice.NO_COMPRESSOR;
        }
        if (pairs.lone()) {
            return VehicleBuilder.Advice.LONE_BOGIE;
        }
        return springLoad(WheelLoads.of(parts.wheels(), mass, axes), true) > 1.0 ? VehicleBuilder.Advice.WEAK_SPRINGS : VehicleBuilder.Advice.NONE;
    }

    /** Peso na mola mais apertada, em relacao ao que ela aguenta; NaN sem suspensao por pecas. */
    private double springLoad(double[] rest, boolean full) {
        double worst = Double.NaN;
        for (int i = 0; i < rest.length; i++) {
            Rig rig = parts.wheels().get(i).rig();
            if (rig != null && !rig.bare()) {
                double load = rest[i] / Math.max(1.0, rig.holds(wheels[i].spring, full ? 1.0 : pressure(rig)));
                worst = Double.isNaN(worst) ? load : Math.max(worst, load);
            }
        }
        return worst;
    }

    /** O mesmo parado, com ar e oleo na pressao toda. */
    double springLoad(MassProperties mass) {
        return springLoad(WheelLoads.of(parts.wheels(), mass, axes), true);
    }

    /** Desgaste da peca mais gasta das rodas, de 0 a 1. */
    double worstWear() {
        return Arrays.stream(wheels).mapToDouble(w -> Math.max(Math.max(w.tire, w.brake), Math.max(w.spring, w.damper))).max().orElse(0.0);
    }

    /** O pneu mais gasto; NaN se nenhum se gasta. */
    private double worstTire() {
        double worst = Double.NaN;
        for (int i = 0; i < wheels.length; i++) {
            if (!parts.wheels().get(i).tire().isPlain()) {
                worst = Double.isNaN(worst) ? wheels[i].tire : Math.max(worst, wheels[i].tire);
            }
        }
        return worst;
    }

    /** Peso sobre a roda mais apertada, parado, em relacao ao que o pneu dela aguenta. */
    double tireLoad(MassProperties mass) {
        double[] rest = WheelLoads.of(parts.wheels(), mass, axes);
        double worst = 0.0;
        for (int i = 0; i < rest.length; i++) {
            worst = Math.max(worst, rest[i] / parts.wheels().get(i).capacityKg());
        }
        return worst;
    }

    /** Quanto o eixo desta roda esta abaixo do lugar dele com o veiculo parado (m). */
    public double sag(int wheel) {
        Wheel w = parts.wheels().get(wheel);
        return axles[wheel] - (w.travelMeters() - w.sink() - (w.rig() == null ? 0.0 : w.rig().kind().drop())) - (w.folds() ? Wheel.LEG * folded : 0.0);
    }

    /** Recolhe ou baixa o trem de pouso. No chao ele nao se recolhe. Falso se nada mudou. */
    public boolean toggleGear() {
        boolean before = gearUp;
        gearUp = retractable && !gearUp && !grounded;
        return gearUp != before;
    }

    /** Flapes: recolhidos, metade, tudo, e de novo. */
    public void nextFlaps() {
        flapStage = kind == VehicleKind.AIRPLANE ? (flapStage + 1) % (FLAP_STAGES + 1) : 0;
    }

    /** @param way 1 sobe a marcha, -1 desce */
    public void shift(int way) {
        gearbox.shift(way);
    }

    /** Solta ou prende as embreagens. */
    public void toggleClutch() {
        gearbox.toggleClutch();
    }

    /** Prende ou solta os diferenciais que se bloqueiam. @return ha algum */
    public boolean toggleLock() {
        boolean any = parts.lines().stream().anyMatch(DriveLine::lockable);
        locked = any && !locked;
        return any;
    }

    public boolean locked() {
        return locked;
    }

    /** Puxa ou solta o freio de estacionamento. @return ha algum */
    public boolean togglePark() {
        setParked(!parked);
        return parts.wheels().stream().anyMatch(Wheel::parking);
    }

    public void setParked(boolean on) {
        parked = on && parts.wheels().stream().anyMatch(Wheel::parking);
    }

    public boolean parked() {
        return parked;
    }

    /** O que liga motores e rodas agora. */
    public DriveSet.State drive() {
        return gearbox.state();
    }

    /** Quanto os motores trabalham, para o som e a fumaca: 0 = parados, {@link #IDLE_EFFORT} = ligados sem fazer forca, 1 = potencia toda. */
    public double effort() {
        return effort;
    }

    /** Painel do ultimo passo; nulo antes do primeiro. */
    public Instruments instruments() {
        return instruments;
    }

    /** Estado do corpo em relacao a massa seca da estrutura, para salvar e enviar: o gas nao conta. */
    public BodyState structureState(RigidBody body) {
        return parts.aerostat() == null ? body.state() : parts.aerostat().stateToSave(body);
    }

    /**
     * Aplica peso, empuxo, asas, motores e rodas para o proximo passo. Substitui {@code applyGravity}; a resistencia do ar
     * dos blocos continua por conta de quem chama.
     *
     * @param pilot comandos, ou nulo sem piloto
     * @param supplyWatts potencia que a fonte de energia aguenta
     * @param seaLevel altura do nivel do mar no mundo
     */
    public void tick(RigidBody body, PilotKeys pilot, double supplyWatts, AirState air, double seaLevel, TerrainView terrain, double seconds) {
        if (!(supplyWatts >= 0.0) || !(seconds > 0.0) || !Double.isFinite(seconds) || !Double.isFinite(seaLevel)) {
            throw new IllegalArgumentException("Passo invalido");
        }
        ignition.tick(supplyWatts > 0.0 || parts.installedWatts() == 0.0, seconds);
        boolean running = running();
        if (!running()) {
            throttle = 0.0;
        }
        PilotKeys keys = pilot == null ? PilotKeys.NONE : pilot;
        // a da estrutura: o centro de massa do corpo muda com o gas
        double altitude = structureState(body).position().y - seaLevel;
        spool = Math.clamp(spool + (running() ? seconds : -seconds) / SPOOL_SECONDS, 0.0, 1.0);
        double lift = 0.0; // sustentada pelo gas (N)
        if (parts.aerostat() == null || air.density() == 0.0) {
            body.applyGravity(1.0);
        } else {
            Atmosphere outside = new Atmosphere(air.density(), Atmosphere.STANDARD_KELVIN);
            parts.aerostat().update(body, outside, null, new Vector3d(axes.up()), 1.0, seconds);
            lift = Constants.STANDARD_GRAVITY * parts.aerostat().cells().stream().mapToDouble(c -> c.liftKg(outside)).sum();
        }
        if (parts.extraDrag() != null) {
            parts.extraDrag().apply(body, air);
        }
        AttitudeReading now = AttitudeReading.of(body, axes);
        EnumSet<VehicleState.Warning> warnings = EnumSet.noneOf(VehicleState.Warning.class);
        if (pilot == null) {
            warnings.add(VehicleState.Warning.UNMANNED);
        }
        if (running()) {
            warnings.addAll(parts.faults());
        }
        if (ignition.failed()) {
            warnings.add(VehicleState.Warning.NO_FUEL);
        } else if (!running() && !cranking() && !keys.equals(PilotKeys.NONE) && parts.installedWatts() > 0.0) {
            warnings.add(VehicleState.Warning.ENGINE_OFF);
        }
        double dryWeight = Constants.STANDARD_GRAVITY * (parts.aerostat() == null ? body.massKg() : parts.aerostat().dryMass().massKg());
        if (retractable) {
            folded = Math.clamp(folded + (gearUp ? seconds : -seconds) / FOLD_SECONDS, 0.0, 1.0);
        }
        flight = kind == VehicleKind.AIRPLANE ? flight(body, air, terrain) : FlightReading.NONE;
        if (gearUp && flight.height() < GEAR_WARNING && body.velocity().y() < 0.0 && throttle < Glide.LOW_THROTTLE) {
            warnings.add(VehicleState.Warning.GEAR_UP);
        }
        warnings.addAll(extraWarnings);
        double watts = extraWatts + runEngines(body, keys, now, dryWeight - lift, supplyWatts, air, altitude, warnings, seconds);
        if (hover != null) {
            throttle = parts.thrusters().stream().mapToDouble(Thruster::level).average().orElse(0.0);
            if (!hover.step(body, keys, pilot != null, running() && spool == 1.0, now, Glide.height(terrain, new Vector3d(body.position())), Math.max(0.0, supplyWatts - watts), seconds)) {
                warnings.add(VehicleState.Warning.LOW_POWER);
            }
            if (running() && !hover.lifts(body.mass())) {
                warnings.add(VehicleState.Warning.OVERWEIGHT);
            }
            watts += hover.watts();
        } else {
            watts += boost(body, supplyWatts - watts, seconds);
        }
        watts += roll(body, keys, pilot != null, Math.max(0.0, supplyWatts - extraWatts), dryWeight, terrain, warnings, seconds);
        watts += sail(body, keys, pilot != null, supplyWatts - watts, terrain, warnings, seconds);
        watts += breathe(running() && supplyWatts > 0.0, seconds);
        if (oil != null) {
            watts += oil.end(seconds);
            oil.begin(running() && supplyWatts > 0.0);
            if (running() && oil.low()) {
                warnings.add(VehicleState.Warning.LOW_OIL);
            }
            if (oil.dirty()) {
                warnings.add(VehicleState.Warning.DIRTY_OIL);
            }
        }
        watts += kind == VehicleKind.SUBMARINE ? ballast.tick(body, keys.vertical(), running() && supplyWatts > 0.0, around, seconds) : 0.0;
        if (kind == VehicleKind.SUBMARINE && ballast.level() == 1.0 && !around.submerged() && Math.abs(body.velocity().y()) < SETTLED_SPEED) {
            warnings.add(VehicleState.Warning.TOO_LIGHT);
        }
        if (fly(body, keys, now, air, running() && supplyWatts > 0.0, warnings, seconds) && !grounded) {
            warnings.add(VehicleState.Warning.STALL);
        }
        if (hardLanding > 0.0) {
            hardLanding -= seconds;
            warnings.add(VehicleState.Warning.HARD_LANDING);
        }
        if (!tornWings.isEmpty() || tornAtStart) {
            warnings.add(VehicleState.Warning.TORN_WING);
        }
        // raiz: um decimo da potencia ja se ouve bem
        double share = parts.installedWatts() > 0.0 ? Math.min(1.0, Math.abs(watts) / parts.installedWatts()) : 0.0;
        effort = supplyWatts > 0.0 ? spool * (IDLE_EFFORT + (1.0 - IDLE_EFFORT) * Math.sqrt(share)) : 0.0;
        read(body, now, air, altitude, watts, warnings);
    }

    // ---------- motores ----------

    /** @param weight peso que os motores precisam segurar (N); negativo se o gas sobra */
    private double runEngines(RigidBody body, PilotKeys keys, AttitudeReading now, double weight, double supply, AirState air, double altitude,
                              EnumSet<VehicleState.Warning> warnings, double seconds) {
        List<Engine> engines = parts.engines();
        List<Jet> jets = parts.jets();
        double ahead = Math.max(0.0, keys.forward());
        if (engines.isEmpty() && jets.isEmpty() || air.density() == 0.0) {
            return 0.0;
        }
        double thrust = switch (kind) {
            case AIRPLANE -> throttle = Math.clamp(throttle + (running() ? keys.vertical() * THROTTLE_PER_SECOND * seconds : 0.0), 0.0, 1.0);
            case AIRSHIP -> throttle = keys.forward() * steadiness(now);
            default -> throttle = 0.0;
        };
        double blast = kind.drives() || kind == VehicleKind.CRAFT ? ahead : thrust;
        if (kind == VehicleKind.AIRPLANE && running() && !grounded) {
            blast = thrust = Math.max(thrust, Glide.idle(throttle, new Vector3d(body.velocity()).sub(air.wind()).length(), flight.stall(), flight.height()));
        }
        if (kind == VehicleKind.AIRPLANE && grounded && throttle == 0.0 && keys.vertical() < 0 && body.velocity().length() > REVERSE_SPEED) {
            blast = -REVERSE; // o reversor ajuda os freios na pista
        }
        double full = 0.0; // empuxo vertical maximo
        for (Engine e : engines) {
            full += e.duty() == Engine.Duty.LIFT ? e.fullThrust(air.density()) * e.mount().axis().dot(axes.up()) : 0.0;
        }
        double collective = 0.0;
        if (kind.holdsAltitude() && full > 0.0) {
            if (running() && weight > full) {
                warnings.add(VehicleState.Warning.OVERWEIGHT);
            }
            collective = collective(body, keys, now, weight, full, altitude);
        }
        double yaw = Double.NaN;
        if (kind.holdsAltitude()) {
            Vector3d down = axes.down();
            double inertia = body.mass().inertia().transform(down, new Vector3d()).dot(down);
            yaw = inertia * TURN_GAIN * (TURN_RATE * keys.side() - now.rates().z);
        }
        double[] demand = ThrustAllocator.allocate(engines, body.mass().center(), axes.down(), air.density(), thrust, collective, yaw);
        double wanted = 0.0;
        for (int i = 0; i < demand.length; i++) {
            demand[i] *= gearbox.cuts(i) ? 0.0 : spool;
            wanted += Math.pow(Math.abs(demand[i]), 1.5) * engines.get(i).maxWatts();
        }
        wanted += Math.abs(blast) * spool * jets.stream().mapToDouble(Jet::maxWatts).sum();
        double share = !running() ? 0.0 : wanted > supply ? supply / wanted : 1.0;
        if (running() && wanted > ENOUGH * supply) {
            warnings.add(VehicleState.Warning.LOW_POWER);
        }
        Vector3d tilt = kind == VehicleKind.HELICOPTER ? cyclicMoment(body, keys, now) : null;
        double watts = 0.0;
        for (int i = 0; i < demand.length; i++) {
            Engine e = engines.get(i);
            Vector3dc axis = tilt != null && e.duty() == Engine.Duty.LIFT ? cyclicAxis(body, e, tilt, full * collective) : e.mount().axis();
            e.step(body, demand[i], share, axis, air, seconds);
            watts += e.shaftWatts();
        }
        for (Jet j : jets) {
            j.step(body, blast * spool * share, running() && supply > 0.0, air, seconds);
            watts += running() ? j.watts() : 0.0;
        }
        return watts;
    }

    /** Propulsores virados para a frente num veiculo que nao e nave: seguem o acelerador. */
    private double boost(RigidBody body, double supply, double seconds) {
        double wanted = Math.max(0.0, throttle) * spool * parts.thrusters().stream().filter(t -> t.axis().dot(axes.forward()) > 0.5).mapToDouble(Thruster::maxWatts).sum();
        double share = wanted > supply ? Math.max(0.0, supply / wanted) : 1.0;
        double watts = 0.0;
        for (Thruster t : parts.thrusters()) {
            t.step(body, running() && t.axis().dot(axes.forward()) > 0.5 ? Math.max(0.0, throttle) * spool * share : 0.0, seconds);
            watts += t.watts();
        }
        return watts;
    }

    /** Helices abaixo do envelope o fazem empinar: alivia o empuxo antes de ele virar, de 1 (nivelado) a 0. */
    private static double steadiness(AttitudeReading now) {
        return Math.clamp(1.0 - Math.abs(now.pitch() + PITCH_LEAD_SECONDS * now.rates().x) / MAX_AIRSHIP_PITCH, 0.0, 1.0);
    }

    /** Fracao do empuxo vertical para subir, descer ou manter a altitude em que o piloto soltou o comando. */
    private double collective(RigidBody body, PilotKeys keys, AttitudeReading now, double weight, double full, double altitude) {
        if (keys.vertical() != 0 || Double.isNaN(holdAltitude) || !running()) {
            holdAltitude = altitude;
        }
        double climb = keys.vertical() != 0 ? CLIMB_SPEED * keys.vertical()
                : Math.clamp(ALTITUDE_GAIN * (holdAltitude - altitude), -CLIMB_SPEED, CLIMB_SPEED);
        double acceleration = Math.clamp(CLIMB_GAIN * (climb - body.velocity().y()), -MAX_VERTICAL_ACCELERATION, MAX_VERTICAL_ACCELERATION);
        double needed = (weight + body.massKg() * acceleration) / (full * Math.max(0.5, now.upright()));
        // rotor de helicoptero nao puxa para baixo; helice vertical de dirigivel pode
        return Math.clamp(needed, kind == VehicleKind.HELICOPTER ? 0.0 : -1.0, 1.0);
    }

    /** Torque (arfagem, rolagem) para chegar a inclinacao pedida; sem comando, inclina contra a velocidade e para. */
    private Vector3d cyclicMoment(RigidBody body, PilotKeys keys, AttitudeReading now) {
        Vector3d local = body.orientation().transformInverse(body.velocity(), new Vector3d());
        double pitch = keys.forward() != 0 ? -keys.forward() * MAX_TILT
                : Math.clamp(BRAKE_TILT_PER_SPEED * local.dot(axes.forward()), -MAX_TILT, MAX_TILT);
        double roll = Math.clamp(-BRAKE_TILT_PER_SPEED * local.dot(axes.right()), -MAX_TILT, MAX_TILT);
        Vector3d right = axes.right();
        Vector3d forward = new Vector3d(axes.forward());
        double pitchInertia = body.mass().inertia().transform(right, new Vector3d()).dot(right);
        double rollInertia = body.mass().inertia().transform(forward, new Vector3d()).dot(forward);
        return new Vector3d(pitchInertia * (ATTITUDE_STIFFNESS * (pitch - now.pitch()) - ATTITUDE_DAMPING * now.rates().x),
                rollInertia * (ATTITUDE_STIFFNESS * (roll - now.roll()) - ATTITUDE_DAMPING * now.rates().y), 0.0);
    }

    /** Inclina o disco: a forca lateral, acima do centro de massa, gira o corpo. */
    private Vector3dc cyclicAxis(RigidBody body, Engine e, Vector3d moment, double totalLift) {
        double height = new Vector3d(e.mount().position()).sub(body.mass().center()).dot(axes.up());
        if (height <= 0.0 || totalLift <= 0.0) {
            return e.mount().axis();
        }
        // up x forward = -right; up x right = forward
        double toFront = Math.clamp(-moment.x / (height * totalLift), -MAX_CYCLIC, MAX_CYCLIC);
        double toRight = Math.clamp(moment.y / (height * totalLift), -MAX_CYCLIC, MAX_CYCLIC);
        return new Vector3d(e.mount().axis()).fma(toFront, axes.forward()).fma(toRight, axes.right());
    }

    /**
     * Se algo segura a torcao dos rotores com eles em potencia plena: rotores contrarios que se anulam, ou um rotor de
     * cauda que empurra de lado com forca bastante, com folga para ainda virar.
     */
    boolean yawHeld(Vector3dc center, double density) {
        Vector3d down = axes.down();
        double twist = 0.0;
        double hold = 0.0;
        double scale = 0.0;
        for (Engine e : parts.engines()) {
            double t = e.fullTorque(center, density).dot(down);
            scale = Math.max(scale, Math.abs(t));
            if (e.duty() == Engine.Duty.LIFT) {
                twist += t;
            } else if (e.duty() == Engine.Duty.YAW) {
                hold += Math.abs(t);
            }
        }
        return Math.abs(twist) <= YAW_SLACK * scale || hold >= YAW_MARGIN * Math.abs(twist);
    }

    /** Se o rotor consegue manter o helicoptero nivelado e ainda sobra inclinacao do disco para pilotar. */
    boolean balanced(Vector3dc center, double density) {
        double total = 0.0;
        Vector3d lift = new Vector3d(); // onde a sustentacao age, em media
        for (Engine e : parts.engines()) {
            if (e.duty() == Engine.Duty.LIFT) {
                double f = e.fullThrust(density);
                lift.fma(f, e.mount().position());
                total += f;
            }
        }
        Vector3d arm = lift.div(total).sub(center);
        double height = arm.dot(axes.up());
        return Math.hypot(arm.dot(axes.forward()), arm.dot(axes.right())) <= TRIM_CYCLIC * Math.max(0.0, height);
    }

    // ---------- asas ----------

    private FlightReading flight(RigidBody body, AirState air, TerrainView terrain) {
        double drop = 0.0; // do centro de massa ate a parte de baixo das rodas
        for (Wheel w : parts.wheels()) {
            drop = Math.max(drop, w.travelMeters() + w.traction().radiusMeters() - new Vector3d(w.mount()).sub(body.mass().center()).dot(axes.up()));
        }
        double height = Math.max(0.0, Glide.height(terrain, new Vector3d(body.position())) - drop);
        return new FlightReading(Glide.stallSpeed(parts, body, axes, air.density()), height, (double) flapStage / FLAP_STAGES, retractable ? folded : Double.NaN);
    }

    /** O trem baixado pega vento, embaixo do aviao. */
    private void legDrag(RigidBody body, AirState air) {
        for (Wheel w : parts.wheels()) {
            if (w.folds() && folded < 1.0) {
                Vector3d at = body.toWorld(new Vector3d(w.mount()).fma(-w.travelMeters() * (1.0 - folded), axes.up()), new Vector3d());
                Vector3d v = body.velocityAt(at, new Vector3d()).sub(air.wind());
                body.applyForce(v.mul(-0.5 * air.density() * LEG_DRAG * (1.0 - folded) * v.length()), at);
            }
        }
    }

    /** @return verdadeiro se alguma asa estolou em velocidade de voo */
    private boolean fly(RigidBody body, PilotKeys keys, AttitudeReading now, AirState air, boolean powered, EnumSet<VehicleState.Warning> warningsNow, double seconds) {
        boolean stalled = false;
        double lift = 0.0;
        Vector3d up = body.orientation().transform(new Vector3d(axes.up()), new Vector3d());
        int strongest = -1;
        double most = 0.0;
        for (int i = 0; i < parts.wings().size(); i++) {
            LiftingSurface.Load l = wing(i).load(body, air);
            stalled |= l.stalled();
            lift += l.force().dot(up);
            if (!tornWings.containsKey(i) && l.force().dot(up) > most) {
                most = l.force().dot(up);
                strongest = i;
            }
        }
        if (kind == VehicleKind.AIRPLANE) {
            maxTakeoff = Double.isNaN(maxTakeoff) ? AirframeLoad.maxTakeoffKg(parts.wings(), axes) : maxTakeoff;
            double stress = AirframeLoad.stress(lift, maxTakeoff);
            // o painel mostra o esforco suavizado; o aviso vem do de agora
            airStress = Double.isNaN(airStress) ? stress : airStress + (stress - airStress) * Math.min(1.0, seconds / STRESS_SMOOTHING);
            if (stress > 1.0) {
                warningsNow.add(VehicleState.Warning.AIRFRAME_LIMIT);
            }
            if (stress > ULTIMATE && strongest >= 0) {
                tear(strongest); // a faixa que mais sustenta nao aguenta
            }
        }
        if (parts.controls() != null) {
            // nos demais tipos os lados viram, e nao inclinam
            PilotInput input = kind == VehicleKind.AIRPLANE ? new PilotInput(limited(-keys.forward(), now.pitch(), now.rates().x, MAX_CLIMB_PITCH),
                    limited(keys.side(), now.roll(), now.rates().y, Glide.bank(new Vector3d(body.velocity()).sub(air.wind()).length(), flight.stall())), 0) : new PilotInput(0, 0, keys.side());
            boolean airplane = kind == VehicleKind.AIRPLANE;
            PilotInput assisted = (airplane ? assist(body) : StabilityAssist.STANDARD).apply(input, body, axes);
            // aviao que o ar nao endireita em arfagem nao tem piloto automatico: segurar a altura e trabalho do jogador
            if (airplane && keys.forward() == 0 && !grounded && stability.pitchStable()) {
                // piloto soltou: ajusta o profundor aos poucos ate parar de subir ou descer
                double off = body.velocity().y() - Glide.climb(powered, throttle, new Vector3d(body.velocity()).sub(air.wind()).length(), flight.stall(), flight.height());
                if (throttle < Glide.LOW_THROTTLE) {
                    holdAltitude = Double.NaN;
                } else { // volta para a altura em que o piloto soltou o manche
                    double high = body.position().y();
                    holdAltitude = Double.isNaN(holdAltitude) ? high + LEVEL_LEAD * body.velocity().y() : holdAltitude;
                    off -= Math.clamp(LEVEL_GAIN * (holdAltitude - high), -LEVEL_SPEED, LEVEL_SPEED);
                }
                off *= Glide.firmness(throttle);
                trim = Math.clamp(trim - TRIM_PER_CLIMB * off * seconds, -MAX_TRIM, MAX_TRIM);
                assisted = new PilotInput(Math.clamp(assisted.pitch() + trim - PITCH_PER_CLIMB * off + TURN_PITCH * (1.0 / Math.max(0.5, Math.cos(now.roll())) - 1.0), -1.0, 1.0),
                        assisted.roll(), assisted.yaw());
            }
            if (kind == VehicleKind.AIRPLANE && (keys.forward() != 0 || grounded)) {
                holdAltitude = Double.NaN;
            }
            if (kind == VehicleKind.AIRPLANE && Double.isFinite(flight.stall())) {
                double ease = Math.min(1.0, Math.pow(FULL_COMMAND * flight.stall() / Math.max(1.0, new Vector3d(body.velocity()).sub(air.wind()).length()), 2));
                assisted = new PilotInput(ease * assisted.pitch(), ease * assisted.roll(), ease * assisted.yaw());
            }
            // flapes empurram o nariz para baixo: se o profundor ja esta no fim, eles cedem
            parts.controls().setFlaps((double) flapStage / FLAP_STAGES * Math.clamp((1.0 - assisted.pitch()) / FLAP_RESERVE, 0.0, 1.0));
            parts.controls().update(assisted, body, axes, air, seconds);
        }
        if (!parts.wings().isEmpty() || parts.controls() != null || retractable) {
            ImplicitLoad.apply(body, b -> airLoads(b, air), seconds);
        }
        return stalled && new Vector3d(body.velocity()).sub(air.wind()).length() > MIN_AIRSPEED;
    }

    /** A estabilidade do desenho, medida de novo quando a massa muda bastante (carga, combustivel). */
    public StabilityAnalysis stability(RigidBody body) {
        if (stability == null || Math.abs(body.massKg() - stabilityKg) > 0.05 * stabilityKg) {
            List<LiftingSurface> surfaces = new java.util.ArrayList<>(parts.wings());
            if (parts.controls() != null) {
                parts.controls().surfaces().forEach(c -> surfaces.add(c.strip().surface()));
            }
            RigidBody still = new RigidBody(body.mass(), com.mechanica.physics.body.BodyState.atRest(new Vector3d()));
            stability = StabilityAnalysis.of(still, null, surfaces, axes.forward(), axes.up(), CRUISE, com.mechanica.physics.propulsion.AirState.SEA_LEVEL_DENSITY);
            stabilityKg = body.massKg();
        }
        return stability;
    }

    /** A faixa de asa como ela esta agora: inteira, ou rasgada se quebrou neste voo. */
    private LiftingSurface wing(int i) {
        LiftingSurface torn = tornWings.get(i);
        return torn != null ? torn : parts.wings().get(i);
    }

    /** Rasga uma faixa de asa: ela passa a sustentar menos e a arrastar mais, ate a troca na oficina. */
    void tear(int strip) {
        if (strip < 0 || strip >= parts.wings().size() || tornWings.containsKey(strip)) {
            return;
        }
        LiftingSurface s = parts.wings().get(strip);
        tornWings.put(strip, s.withAirfoil(s.airfoil().torn(1.0)));
        newlyTorn.add(strip);
    }

    /** Montado com asa ja estragada: o painel avisa desde o comeco. */
    public void setTornAtStart(boolean torn) {
        tornAtStart = torn;
    }

    /** Faixas que rasgaram desde a ultima pergunta, para marcar os blocos delas; esvazia a lista. */
    public List<Integer> takeTorn() {
        List<Integer> out = List.copyOf(newlyTorn);
        newlyTorn.clear();
        return out;
    }

    /** Peso maximo de decolagem que as asas aguentam (kg); zero se nao for aviao. */
    public double maxTakeoffKg() {
        return kind == VehicleKind.AIRPLANE ? AirframeLoad.maxTakeoffKg(parts.wings(), axes) : 0.0;
    }

    /** Envergadura: de uma ponta a outra das asas deitadas (m). */
    public double span() {
        return span(parts.wings(), axes);
    }

    /**
     * Envergadura das superficies deitadas: a distancia entre as faixas das pontas, mais a largura de uma faixa (o menor
     * passo entre faixas vizinhas, que e onde a asa e continua).
     */
    public static double span(List<LiftingSurface> wings, FlightAxes axes) {
        double[] at = wings.stream().filter(s -> Math.abs(s.up().dot(axes.up())) > 0.5).mapToDouble(s -> s.position().dot(axes.right())).sorted().toArray();
        if (at.length == 0) {
            return 0.0;
        }
        double step = 1.0;
        double smallest = Double.POSITIVE_INFINITY;
        for (int i = 1; i < at.length; i++) {
            if (at[i] - at[i - 1] > 1.0e-6) {
                smallest = Math.min(smallest, at[i] - at[i - 1]);
            }
        }
        return at[at.length - 1] - at[0] + (Double.isFinite(smallest) ? smallest : step);
    }

    private StabilityAssist assist(RigidBody body) {
        return StabilityAssist.of(stability(body), body.massKg() * com.mechanica.physics.Constants.STANDARD_GRAVITY, Math.max(1.0, span()));
    }

    /** Comando inteiro com o veiculo nivelado, nenhum ao chegar na inclinacao maxima daquele lado. */
    private static double limited(double command, double angle, double rate, double max) {
        double toward = Math.signum(command) * (angle + ATTITUDE_LEAD_SECONDS * rate);
        return command * Math.clamp(1.0 - toward / max, 0.0, 1.0);
    }

    private void airLoads(RigidBody body, AirState air) {
        for (int i = 0; i < parts.wings().size(); i++) {
            wing(i).apply(body, air);
        }
        legDrag(body, air);
        if (parts.controls() != null) {
            parts.controls().apply(body, air);
        }
    }

    // ---------- barco ----------

    /** @return potencia usada (W) */
    private double sail(RigidBody body, PilotKeys keys, boolean manned, double supply, TerrainView terrain, EnumSet<VehicleState.Warning> warnings, double seconds) {
        List<Screw> screws = parts.screws();
        if (screws.isEmpty() && parts.rudders().isEmpty()) {
            return 0.0;
        }
        double ahead = body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(axes.forward());
        boolean stopping = kind == VehicleKind.BOAT && keys.vertical() > 0;
        double pedal = !manned || !running() ? 0.0 : (stopping ? Math.clamp(-ahead / STOPPING_SPEED, -1.0, 1.0) : keys.forward()) * spool;
        if (kind.floats()) {
            throttle = stopping ? 0.0 : pedal;
        }
        double wanted = Math.abs(pedal) * screws.stream().mapToDouble(Screw::maxWatts).sum();
        double share = wanted > 0.0 ? Math.clamp(supply / wanted, 0.0, 1.0) : 1.0;
        double watts = 0.0;
        for (int i = 0; i < screws.size(); i++) {
            screws.get(i).step(body, terrain, gearbox.cuts(parts.engines().size() + i) ? 0.0 : pedal, share, water, seconds);
            watts += screws.get(i).watts();
        }
        if (pedal != 0.0 && !screws.isEmpty() && screws.stream().noneMatch(Screw::wet) && !grounded) {
            warnings.add(VehicleState.Warning.DRY_SCREW);
        }
        if (parts.wheels().isEmpty()) {
            double target = MAX_STEER * keys.side() / (1.0 + Math.abs(ahead) / HELM_SPEED);
            steering += Math.clamp(target - steering, -HELM_RATE * seconds, HELM_RATE * seconds);
        }
        List<Rudder> wet = parts.rudders().stream().filter(r -> {
            Vector3d at = body.toWorld(r.position(), new Vector3d());
            return WaterSurface.share(terrain, at.x, at.y, at.z, 0.5) > 0.0;
        }).toList();
        if (!wet.isEmpty()) {
            double[] wash = wet.stream().mapToDouble(r -> screws.stream().mapToDouble(s -> r.wash(s, axes)).max().orElse(0.0)).toArray();
            double angle = steering / MAX_STEER * Rudder.MAX_ANGLE;
            ImplicitLoad.apply(body, b -> {
                for (int i = 0; i < wash.length; i++) {
                    wet.get(i).apply(b, axes, angle, wash[i], water);
                }
            }, seconds);
        }
        return watts;
    }

    /**
     * O toque no chao de quem voa: devagar, nada; pouso duro gasta molas, amortecedores e pneus das rodas que tocaram;
     * batida tambem rasga a faixa de asa mais baixa.
     */
    private void land(RigidBody body, Wheel.Touch[] touches) {
        double sink = -body.velocity().y();
        if (sink <= HARD_TOUCH) {
            return;
        }
        hardLanding = HARD_LANDING_SHOWN;
        double wear = TOUCH_WEAR * (sink - HARD_TOUCH);
        for (int i = 0; i < touches.length; i++) {
            if (touches[i] != null) {
                wheels[i].spring = Math.min(1.0, wheels[i].spring + wear);
                wheels[i].damper = Math.min(1.0, wheels[i].damper + wear);
                wheels[i].tire = Math.min(1.0, wheels[i].tire + wear);
            }
        }
        if (sink > CRASH_TOUCH) {
            int lowest = -1;
            double low = Double.POSITIVE_INFINITY;
            for (int i = 0; i < parts.wings().size(); i++) {
                double at = parts.wings().get(i).position().dot(axes.up());
                if (!tornWings.containsKey(i) && at < low) {
                    low = at;
                    lowest = i;
                }
            }
            tear(lowest);
        }
    }

    // ---------- rodas ----------

    private double roll(RigidBody body, PilotKeys keys, boolean manned, double supply, double weight, TerrainView terrain,
                        EnumSet<VehicleState.Warning> warnings, double seconds) {
        grounded = false;
        if (parts.wheels().isEmpty()) {
            return 0.0;
        }
        double speed = body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(axes.forward());
        boolean car = kind.drives();
        double pedal = car && manned && running() ? keys.forward() * spool : 0.0;
        if (car) {
            throttle = pedal;
            List<DriveLine> lines = gearbox.state().lines();
            if (kind == VehicleKind.GROUND && running() && parts.jets().isEmpty() && parts.thrusters().isEmpty() && lines.stream().noneMatch(l -> !l.jammed()) && !(lines.isEmpty() && gearbox.released())) {
                warnings.add(lines.isEmpty() ? VehicleState.Warning.NO_DRIVE : VehicleState.Warning.JAMMED);
            }
        }
        boolean opposing = pedal * speed < 0.0 && Math.abs(speed) > 1.0; // tras em movimento freia antes de dar re
        boolean braking = opposing || (car ? !pushed && (!manned || !running()) || keys.vertical() > 0 : hover != null || !manned || throttle == 0.0 && keys.vertical() < 0);
        slowing = braking && running();
        double pull = pedal;
        double cap = car && rearing(body, Math.signum(pedal)) ? 0.0 : Math.min(parts.tracks().isEmpty() ? MAX_DRIVE : TRACK_DRIVE, tipping(body, pedal) * (keys.side() == 0 ? 1.0 : TURNING_SHARE)) * weight;
        gearbox.update(braking || pedal == 0.0 ? null : s -> Math.min(cap, total(drive(s, pull, speed, supply, cap))), seconds);
        double[] push = braking || parked ? new double[parts.wheels().size()] : drive(gearbox.state(), pedal, speed, supply, cap);
        lastDrive = "supply=" + Math.round(supply) + " cap=" + Math.round(cap) + " pedal=" + pedal + " braking=" + braking + " parked=" + parked + " pushed=" + pushed
                + " passes=" + gearbox.passes() + " rearing=" + rearing(body, Math.signum(pedal)) + " tipping=" + tipping(body, pedal) + " weight=" + Math.round(weight)
                + " push=" + java.util.Arrays.toString(push) + " lines=" + gearbox.state().lines().stream().map(l -> "[" + Math.round(l.watts()) + "W " + Math.round(l.maxForce()) + "N "
                + l.maxSpeed() + "m/s jam=" + l.jammed() + " wheels=" + l.wheels() + "]").toList();
        for (int i = 0; i < push.length; i++) {
            push[i] *= gearbox.passes();
        }
        if (oil != null) {
            double fed = oil.drive(Arrays.stream(push).map(f -> Math.abs(f * speed)).sum());
            for (int i = 0; i < push.length; i++) {
                push[i] *= fed;
            }
        }
        double watts = 0.0;
        for (double f : push) {
            watts += Math.abs(f * speed);
        }
        spread(push);
        yaw = body.orientation().transformInverse(body.angularVelocity(), new Vector3d()).dot(axes.down());
        watts += turnTracks(body, manned && running() && !braking && !parked ? keys.side() : 0, pedal, speed, supply, push);
        double[] brakes = brakes(braking || car && !pushed && !gearbox.shifting() && pushless(push) && Math.abs(speed) < PARKED_SPEED);
        double firm = Math.abs(speed) < PARKED_SPEED ? 1.0 : Math.min(1.0, tipping(body, -speed) / grippiest);
        for (int i = 0; i < brakes.length; i++) {
            Wheel w = parts.wheels().get(i);
            boolean service = brakes[i] > 0.0;
            boolean hand = parked && (w.parking() || held(i));
            wheels[i].stop = !car || jams(i) ? Double.POSITIVE_INFINITY : (service ? Brake.newtons(w.brake(), w.tire(), wheels[i].heat, wheels[i].brake, running()) : 0.0)
                    + (hand ? Brake.newtons(Brake.PARKING, w.tire(), wheels[i].heat, 0.0, true) : 0.0);
            brakes[i] = (hand ? 1.0 : brakes[i]) * firm;
        }
        double limit = safeSteer(body, speed) * leaning(body, keys.side());
        steering = Math.clamp(MAX_STEER * turning() * keys.side() / (1.0 + Math.abs(speed) / STEER_SPEED), -limit, limit);
        scrub(speed);
        double even = body.massKg() / parts.wheels().size();
        double stable = stableSink(body);
        double[] rest = WheelLoads.of(parts.wheels(), body.mass(), axes);
        Wheel.Touch[] touches = new Wheel.Touch[push.length];
        for (int i = 0; i < touches.length; i++) {
            Wheel w = parts.wheels().get(i);
            touches[i] = w.folds() && folded > 0.0 ? null : w.touch(body, terrain, axes, follow(i));
            grounded |= touches[i] != null;
            if (limbs != null && limbOf[i] != 0) {
                Vector3d at = limbs.place(limbOf[i], straight.get(i).mount(), new Vector3d());
                body.orientation().transform(limbs.velocity(limbOf[i], at, wheels[i].carried));
            }
            axles[i] = touches[i] == null ? w.travelMeters() : axles[i];
            if (touches[i] == null) {
                wheels[i].hold = 0.0;
                wheels[i].braked = 0.0;
            }
        }
        if (grounded && !wasGrounded && !kind.drives()) {
            land(body, touches);
        }
        wasGrounded = grounded;
        pairs.settle(touches, wheels, body, axes);
        // amortecedor e pneu sao fortes demais para um passo direto em veiculos leves
        double rub = Math.min(MOST_RUB, 1.0 + RUB * Math.max(0.0, frame.ratio() - 1.0));
        for (int i = 0; i < wheels.length; i++) {
            Rig rig = parts.wheels().get(i).rig();
            wheels[i].rub = rub * rowOf(i, 1.0, TrackRow::drag);
            wheels[i].harsh = rowOf(i, 1.0, TrackRow::wear);
            wheels[i].pressure = pressure(rig);
            wheels[i].lift = rig != null && rig.kind().pressed() ? RIDE_STEP * raised * Math.min(1.0, rig.holds(0.0, pressure(rig)) / Math.max(1.0, rest[i])) : 0.0;
        }
        if (grounded) {
            Consumer<RigidBody> contact = b -> {
                for (int i = 0; i < push.length; i++) {
                    if (touches[i] != null) {
                        axles[i] = parts.wheels().get(i).apply(b, touches[i], even, rest[i], stable, Constants.STANDARD_GRAVITY, push[i], brakes[i], wheels[i]);
                    }
                }
            };
            if (limbs == null) {
                ImplicitLoad.apply(body, contact, seconds);
            } else {
                ImplicitLoad.settle(body, contact, seconds);
            }
        }
        strain(touches, rest, Math.abs(speed), weight, warnings, seconds);
        if (car) {
            steady(body, seconds);
        }
        return grounded ? watts : 0.0;
    }

    /** O compressor enche as bolsas com o motor ligado; subir gasta ar, e ele vaza devagar. @return potencia usada (W) */
    private double breathe(boolean powered, double seconds) {
        if (hasStruts()) {
            boolean up = ride > raised;
            double fed = oil == null ? 0.0 : oil.struts(up || struts < 1.0 ? STRUT_LITERS : 0.0);
            struts = Math.min(1.0, struts + fed * seconds / STRUT_SECONDS);
            if (!hasAir()) { // descer nao gasta nada; subir so com a bomba
                raised += Math.clamp(ride - raised, -seconds / RIDE_SECONDS, fed * seconds / RIDE_SECONDS);
            }
        }
        if (!hasAir()) {
            return 0.0;
        }
        double before = raised;
        raised += Math.clamp(ride - raised, -seconds / RIDE_SECONDS, seconds / RIDE_SECONDS);
        if (pressure < EMPTY && raised > before) {
            raised = before;
        }
        long bags = parts.wheels().stream().filter(w -> w.rig() != null && w.rig().air()).count();
        pressure = Math.max(0.0, pressure - LEAK * seconds - RAISE_COST * Math.max(0.0, raised - before));
        filling = powered && parts.compressors() > 0 && pressure < (filling ? 1.0 : REFILL);
        if (!filling) {
            return 0.0;
        }
        pressure = Math.min(1.0, pressure + seconds * parts.compressors() / (FILL_SECONDS * bags));
        return COMPRESSOR_WATTS * parts.compressors();
    }

    /** O compressor esta enchendo as bolsas. */
    public boolean filling() {
        return filling;
    }

    /** Gasta os pneus e cansa o chassi. */
    private void strain(Wheel.Touch[] touches, double[] rest, double speed, double weight, EnumSet<VehicleState.Warning> warnings, double seconds) {
        double carried = 0.0;
        double hottest = 0.0;
        for (int i = 0; i < touches.length; i++) {
            Wheel w = parts.wheels().get(i);
            if (w.folds()) {
                continue;
            }
            if (kind.drives()) {
                WheelState now = wheels[i];
                double joules = now.braked * speed * seconds;
                now.heat = Brake.heat(w.brake(), w.tire(), now.heat, joules, speed, seconds);
                now.brake = Math.min(1.0, now.brake + Brake.wear(w.brake(), joules));
                hottest = Math.max(hottest, Brake.strain(w.brake(), now.heat));
                if (Brake.fade(w.brake(), now.heat) < Brake.FADED) {
                    warnings.add(VehicleState.Warning.HOT_BRAKES);
                }
                if (now.brake >= Brake.WORN) {
                    warnings.add(VehicleState.Warning.WORN_BRAKES);
                }
            }
            if (touches[i] != null) {
                WheelState now = wheels[i];
                carried += now.load;
                now.tire = Math.min(1.0, now.tire + seconds * now.harsh * w.tire().wear(touches[i].terrain(), now.load, speed, now.skid));
                double stroke = now.stroke > STILL ? now.stroke : 0.0;
                if (w.rig() != null && w.rig().spring() != null) {
                    now.spring = Math.min(1.0, now.spring + seconds * w.rig().spring().wear(rest[i] / w.rig().kind().strength(), stroke));
                }
                if (w.rig() != null && w.rig().damper() != null) {
                    now.damper = Math.min(1.0, now.damper + seconds * w.rig().damper().wear(rest[i], stroke));
                }
            }
            if (rest[i] > w.capacityKg()) {
                warnings.add(w.tire().track() ? VehicleState.Warning.WEAK_TRACK : VehicleState.Warning.WEAK_TIRES);
            }
            if (wheels[i].tire >= Tire.WORN) {
                warnings.add(w.tire().track() ? VehicleState.Warning.WORN_TRACK : VehicleState.Warning.WORN_TIRES);
            }
            if (w.rig() != null && w.rig().bare()) {
                warnings.add(VehicleState.Warning.NO_SPRING);
            }
            if (Math.max(wheels[i].spring, wheels[i].damper) >= Damper.WORN) {
                warnings.add(VehicleState.Warning.WORN_SUSPENSION);
            }
        }
        brakeHeat = kind.drives() ? hottest : Double.NaN;
        if (kind.drives() && overload() > VehicleBuilder.OVERLOADED) {
            warnings.add(VehicleState.Warning.WEAK_DRIVE);
        }
        springs = springLoad(rest, false);
        if (hasAir() && pressure < EMPTY || hasStruts() && struts < EMPTY) {
            warnings.add(VehicleState.Warning.NO_PRESSURE);
        } else if (springs > 1.0) {
            warnings.add(VehicleState.Warning.WEAK_SPRINGS);
        }
        if (pairs.lone()) {
            warnings.add(VehicleState.Warning.LONE_BOGIE);
        }
        double now = frame.ratio() * Math.min(HARDEST_KNOCK, carried / weight); // um salto aperta mais que o peso parado
        fatigue = Math.max(0.0, fatigue + seconds * (now > 1.0 && speed > PARKED_SPEED ? (now - 1.0) / (BENDS_IN * frame.toughness()) : -RELIEF));
        if (frame.ratio() > 1.0) {
            warnings.add(VehicleState.Warning.WEAK_FRAME);
        }
        if (bent) {
            warnings.add(VehicleState.Warning.BENT_FRAME);
        }
    }

    /** Estabilizador dos carros: freia o giro que esta tombando o veiculo, para um salto num degrau nao virar cambalhota. Tombado, nao faz nada. */
    private void steady(RigidBody body, double seconds) {
        Vector3d up = body.orientation().transform(axes.up(), new Vector3d());
        Vector3d spin = new Vector3d(body.angularVelocity());
        double tilt = Math.hypot(up.x, up.z);
        boolean worse = spin.cross(up, new Vector3d()).y < 0.0;
        if (!worse || up.y < STEADY_LIMIT) {
            return;
        }
        double strength = Math.clamp((tilt - STEADY_FROM) / STEADY_RANGE, 0.0, 1.0);
        double left = Math.exp(-STEADY_RATE * strength * seconds);
        body.setAngularVelocity(new Vector3d(spin.x * left, spin.y, spin.z * left));
    }

    private static double total(double[] push) {
        return Arrays.stream(push).map(Math::abs).sum();
    }

    private static boolean pushless(double[] push) {
        return Arrays.stream(push).allMatch(f -> f == 0.0);
    }

    /** Quase parado e sem forca, o carro fica onde esta; uma transmissao travada segura as rodas dela em qualquer velocidade. */
    /** O que cada roda agarra; a motriz de uma esteira conta com ela inteira. */
    private double[] grips() {
        double[] out = Arrays.stream(wheels).mapToDouble(w -> w.hold).toArray();
        for (TrackRow t : parts.tracks()) {
            double all = grip(t) * t.holds();
            t.wheels().forEach(i -> out[i] = all);
        }
        return out;
    }

    private double grip(TrackRow t) {
        return t.wheels().stream().mapToDouble(i -> wheels[i].hold).sum();
    }

    /** A esteira leva a forca da motriz a todas as rodas dela, conforme o peso em cada uma. */
    private void spread(double[] push) {
        for (TrackRow t : parts.tracks()) {
            double all = t.wheels().stream().mapToDouble(i -> push[i]).sum();
            double most = grip(t) * t.holds();
            lay(t, Math.clamp(all, -most, most), push, false);
        }
    }

    /** Reparte uma forca pelas rodas de uma esteira. @param more soma ao que ja ha */
    private void lay(TrackRow t, double force, double[] push, boolean more) {
        double grip = grip(t);
        for (int i : t.wheels()) {
            double part = Double.isInfinite(grip) || grip <= 0.0 ? 1.0 / t.wheels().size() : wheels[i].hold / grip;
            push[i] = (more ? push[i] : 0.0) + force * part;
        }
    }

    private double rowOf(int wheel, double otherwise, ToDoubleFunction<TrackRow> what) {
        for (TrackRow t : parts.tracks()) {
            if (t.wheels().contains(wheel)) {
                return what.applyAsDouble(t);
            }
        }
        return otherwise;
    }

    /** Um freio de estacionamento em qualquer roda segura a esteira toda. */
    private boolean held(int wheel) {
        return rowOf(wheel, 0.0, t -> t.wheels().stream().anyMatch(i -> parts.wheels().get(i).parking()) ? 1.0 : 0.0) > 0.0;
    }

    /** Como as esteiras fazem curva agora: depende do que liga o motor a elas. */
    TrackRow.Steering trackSteering() {
        List<TrackRow> rows = parts.tracks();
        double half = halfTrack();
        if (rows.size() < 2 || half < MIN_TRACK || !rows.stream().allMatch(TrackRow::linked)) {
            return TrackRow.Steering.NONE;
        }
        List<DriveLine> lines = gearbox.state().lines().stream().filter(l -> !l.jammed()).toList();
        boolean apart = true; // cada lado com o motor dele
        boolean brakes = true;
        boolean cross = false;
        int driven = 0;
        for (DriveLine l : lines) {
            boolean left = false;
            boolean right = false;
            for (TrackRow t : rows) {
                boolean mine = l.wheels().stream().anyMatch(t.wheels()::contains);
                driven += mine ? 1 : 0;
                left |= mine && t.across() < middle;
                right |= mine && t.across() > middle;
            }
            if (left && right) {
                apart = false;
                cross |= l.splits().stream().anyMatch(s -> s.kind() == Differential.TRACK) || oil != null && oil.pipes(l.turns().keySet());
                brakes &= l.splits().stream().anyMatch(s -> s.kind().axle());
            }
        }
        return cross || apart && driven == rows.size() ? TrackRow.Steering.CROSS : brakes ? TrackRow.Steering.BRAKE : TrackRow.Steering.NONE;
    }

    /** Distancia media das esteiras ao meio do veiculo (m). */
    private double halfTrack() {
        return parts.tracks().stream().mapToDouble(t -> Math.abs(t.across() - middle)).average().orElse(0.0);
    }

    /**
     * Curva das esteiras: um lado puxa e o outro segura, vencendo os elos que raspam de lado no chao. Sem comando, a caixa de cada lado
     * o mantem reto.
     *
     * @param side volante @return potencia gasta (W)
     */
    private double turnTracks(RigidBody body, int side, double pedal, double speed, double supply, double[] push) {
        TrackRow.Steering how = parts.tracks().isEmpty() || !kind.drives() ? TrackRow.Steering.NONE : trackSteering();
        boolean turning = side != 0 && (how != TrackRow.Steering.NONE || parts.wheels().stream().anyMatch(w -> w.steer() != 0.0));
        for (TrackRow t : parts.tracks()) {
            t.wheels().forEach(i -> wheels[i].lateral = turning ? PLOWING : 1.0);
        }
        if (how == TrackRow.Steering.NONE || side == 0 && (how == TrackRow.Steering.BRAKE || pedal == 0.0)) {
            return 0.0;
        }
        double half = halfTrack();
        double rate = how == TrackRow.Steering.CROSS ? CROSS_RATE : BRAKE_RATE;
        // de re, o volante age como num carro
        double way = side * (speed < -ROLLING || pedal < 0.0 ? -1.0 : 1.0);
        double wanted = way * Math.min(rate / (1.0 + Math.abs(speed) / STEER_SPEED), sideways(body) / Math.max(1.0e-3, Math.abs(speed)));
        double inertia = body.mass().inertia().transform(axes.down(), new Vector3d()).dot(axes.down());
        double scrubs = 0.0; // momento dos elos arrastando de lado
        for (TrackRow t : parts.tracks()) {
            for (int i : t.wheels()) {
                double arm = Math.abs(new Vector3d(parts.wheels().get(i).mount()).sub(body.mass().center()).dot(axes.forward()));
                scrubs += Double.isInfinite(wheels[i].hold) ? 0.0 : wheels[i].hold * wheels[i].lateral * arm;
            }
        }
        double moment = inertia * (wanted - yaw) / TURN_SECONDS + (side == 0 ? 0.0 : Math.signum(wanted) * scrubs);
        double force = moment / (2.0 * half); // em cada lado; positiva vira para a direita
        if (how == TrackRow.Steering.CROSS) {
            List<DriveLine> lines = gearbox.state().lines();
            double grip = parts.tracks().stream().mapToDouble(t -> TURN_GRIP * grip(t) * t.holds()).min().orElse(0.0);
            double engines = lines.stream().mapToDouble(DriveLine::maxForce).sum() * spool;
            double power = Math.min(supply, lines.stream().mapToDouble(DriveLine::watts).sum()) * spool / Math.max(ROLLING, 2.0 * half * Math.abs(yaw));
            double most = Math.min(Math.min(grip, engines), power);
            force = Math.clamp(force, -most, most);
            for (TrackRow t : parts.tracks()) {
                lay(t, -Math.signum(t.across() - middle) * force / Math.max(1.0, 0.5 * parts.tracks().size()), push, true);
            }
            return 2.0 * Math.abs(force * yaw * half);
        }
        if (Math.abs(speed) < ROLLING && pedal == 0.0 || force * way <= 0.0) {
            return 0.0;
        }
        for (TrackRow t : parts.tracks()) {
            if ((t.across() - middle) * way * (speed < -ROLLING || pedal < 0.0 ? -1.0 : 1.0) > 0.0) { // a de dentro solta o motor e freia
                double brakes = t.wheels().stream().mapToDouble(i -> Brake.newtons(parts.wheels().get(i).brake(), parts.wheels().get(i).tire(), wheels[i].heat, wheels[i].brake, running())).sum();
                double hold = Math.min(Math.min(2.0 * Math.abs(force), brakes), TURN_GRIP * grip(t));
                lay(t, Math.abs(speed) < ROLLING ? 0.0 : -Math.signum(speed) * hold, push, false);
            }
        }
        return 0.0;
    }

    /** Velocidade com que uma roda passa pelo chao (m/s): a esteira de fora de uma curva anda mais. */
    private String lastDrive = "";

    /** Diagnostico: o que a tracao viu no ultimo passo. */
    public String debugDrive() {
        return lastDrive + " grounded=" + grounded + " running=" + running();
    }

    public double rolling(int wheel, double speed) {
        return speed - yaw * rowOf(wheel, middle, TrackRow::across) + yaw * middle;
    }

    private boolean jams(int wheel) {
        return gearbox.state().lines().stream().anyMatch(l -> l.jammed() && l.wheels().contains(wheel));
    }

    /** Quanto o volante vira, em relacao a uma direcao de barras simples. */
    private double turning() {
        double helped = oil == null ? Double.NaN : oil.steering();
        double box = !Double.isNaN(helped) ? STIFF_STEER + (OIL_STEER - STIFF_STEER) * helped : parts.wheels().stream().anyMatch(Wheel::geared) ? BOX_STEER : 1.0;
        List<DriveLine> lines = gearbox.state().lines();
        boolean free = !lines.isEmpty() && lines.stream().allMatch(l -> l.splits().stream().filter(s -> s.kind().axle()).mapToInt(s -> s.left().size() + s.right().size()).sum() == l.wheels().size());
        return box * (locked ? LOCKED_STEER : free ? FREE_STEER : 1.0);
    }

    /** Presas uma na outra, as rodas de um eixo raspam na curva: a de fora anda mais que a de dentro. */
    private void scrub(double speed) {
        double bend = Math.abs(speed) < SCRUB_SPEED ? 0.0 : Math.abs(speed * Math.tan(steering)) / wheelbase;
        for (WheelState w : wheels) {
            w.scrub = 0.0;
        }
        if (locked && bend > 0.0) {
            for (DriveLine l : gearbox.state().lines()) {
                l.splits().stream().filter(s -> s.kind() == Differential.LOCKABLE).flatMap(s -> Stream.concat(s.left().stream(), s.right().stream())).forEach(i -> {
                    int wheel = l.wheels().get(i);
                    wheels[wheel].scrub = bend * Math.abs(new Vector3d(parts.wheels().get(wheel).mount()).dot(axes.right()) - middle);
                });
            }
        }
    }

    /**
     * Volante como esta roda o segue. Com um terminal de direcao ela aponta para o centro da curva: a de dentro vira mais que a de fora,
     * e nenhuma e arrastada de lado.
     */
    private double follow(int wheel) {
        Wheel w = parts.wheels().get(wheel);
        double angle = steering * w.steer();
        if (!w.tied() || Math.abs(angle) < 1.0e-4) {
            return steering;
        }
        double length = Math.abs(new Vector3d(w.mount()).dot(axes.forward()) - pivot);
        double side = new Vector3d(w.mount()).dot(axes.right()) - middle;
        double radius = length / Math.tan(Math.abs(angle)) - Math.signum(steering) * side;
        return Math.signum(angle) * Math.atan2(length, Math.max(0.1, radius)) / w.steer();
    }

    /** Angulo em que uma roda esta virada (rad); positivo = direita. */
    public double steering(int wheel) {
        return follow(wheel) * parts.wheels().get(wheel).steer();
    }

    /** Torque do motor em relacao ao que a peca mais fraca do caminho aguenta, na marcha de agora. */
    double overload() {
        return gearbox.state().lines().stream().filter(l -> !l.jammed()).mapToDouble(DriveLine::overload).max().orElse(0.0);
    }

    /** Forca dos freios frios em relacao ao peso. */
    double stopping(MassProperties mass) {
        double sum = 0.0;
        for (int i = 0; i < wheels.length; i++) {
            sum += Brake.newtons(parts.wheels().get(i).brake(), parts.wheels().get(i).tire(), 0.0, wheels[i].brake, true);
        }
        return sum / (mass.massKg() * Constants.STANDARD_GRAVITY);
    }

    private double[] brakes(boolean all) {
        double[] out = new double[parts.wheels().size()];
        Arrays.fill(out, all ? 1.0 : 0.0);
        gearbox.state().lines().stream().filter(DriveLine::jammed).flatMap(l -> l.wheels().stream()).forEach(i -> out[i] = 1.0);
        return out;
    }

    /** Forca em cada roda: so as ligadas a um motor puxam. */
    private double[] drive(DriveSet.State state, double pedal, double speed, double supply, double cap) {
        double[] push = new double[parts.wheels().size()];
        double installed = state.lines().stream().mapToDouble(DriveLine::watts).sum();
        double share = installed > supply ? supply / installed : 1.0;
        double total = 0.0;
        double[] grips = grips();
        for (DriveLine line : state.lines()) {
            Traction.share(line, line.force(pedal, speed, share), grips, locked, push);
        }
        for (double f : push) {
            total += Math.abs(f);
        }
        for (int i = 0; i < push.length && total > cap; i++) {
            push[i] *= cap / total;
        }
        return push;
    }

    /**
     * Maior forca ao longo do veiculo, em relacao ao peso, sem tirar as rodas da outra ponta do chao.
     *
     * @param way para onde a forca aponta: 1 = frente, e o veiculo tende a empinar sobre as rodas de tras
     */
    private double tipping(RigidBody body, double way) {
        double arm = MIN_TRACK;
        double height = MIN_TRACK;
        double sink = 0.0;
        double stable = stableSink(body);
        double spread = MIN_TRACK * MIN_TRACK;
        double share = body.massKg() / parts.wheels().size();
        for (int i = 0; i < wheels.length; i++) {
            Wheel w = parts.wheels().get(i);
            Vector3d at = new Vector3d(w.mount()).sub(body.mass().center());
            sink = Math.max(sink, Math.min(stable, w.yields(share, wheels[i])));
            arm = Math.max(arm, -Math.signum(way) * at.dot(axes.forward()));
            spread += Math.pow(at.dot(axes.forward()), 2);
            height = Math.max(height, w.travelMeters() + w.traction().radiusMeters() - at.dot(axes.up()));
        }
        return TIPPING_SHARE * arm / height * springy(height, sink, spread / parts.wheels().size());
    }

    /** Quanto do volante resta se o veiculo ja inclina para fora da curva. */
    private double leaning(RigidBody body, int side) {
        double lean = side * body.orientation().transform(axes.right(), new Vector3d()).y; // curva para a direita, lado direito sobe
        return Math.clamp(1.0 - (lean - LEAN) / LEAN, MIN_STEER_LEFT, 1.0);
    }

    /** Mola mais macia (m) com que o veiculo ainda volta sozinho quando inclina: depende da altura do peso e da distancia entre as rodas. */
    private double stableSink(RigidBody body) {
        double height = MIN_TRACK;
        double along = MIN_TRACK * MIN_TRACK;
        double across = MIN_TRACK * MIN_TRACK;
        for (Wheel w : parts.wheels()) {
            Vector3d at = new Vector3d(w.mount()).sub(body.mass().center());
            along += Math.pow(at.dot(axes.forward()), 2);
            across += Math.pow(at.dot(axes.right()), 2);
            height = Math.max(height, w.travelMeters() + w.traction().radiusMeters() - at.dot(axes.up()));
        }
        return Math.min(along, across) / parts.wheels().size() / (UPRIGHTNESS * height);
    }

    /** Quanto da estabilidade sobra quando a mola deixa o peso cair para fora. @param spread media dos quadrados da distancia das rodas ao centro de massa (m2) */
    private static double springy(double height, double sink, double spread) {
        return 1.0 / (1.0 + height * sink / spread);
    }

    /** Verdadeiro se o veiculo ja esta empinado: as rodas da frente do movimento no ar, e ele apontando para cima. */
    private boolean rearing(RigidBody body, double way) {
        double rise = way * body.orientation().transform(axes.forward(), new Vector3d()).y;
        for (int i = 0; i < axles.length && rise > REARING; i++) {
            Wheel w = parts.wheels().get(i);
            boolean leading = way * new Vector3d(w.mount()).sub(body.mass().center()).dot(axes.forward()) > 0.0;
            if (leading && axles[i] < w.travelMeters()) {
                return false;
            }
        }
        return rise > REARING;
    }

    /** Quanto o volante pode virar sem capotar: a forca de lado nao pode passar da que a bitola segura. */
    private double safeSteer(RigidBody body, double speed) {
        return Math.atan(sideways(body) * bend / Math.max(1.0e-6, speed * speed));
    }

    /** Aceleracao de lado que nao o faz tombar (m/s2). */
    private double sideways(RigidBody body) {
        double half = Double.POSITIVE_INFINITY;
        double height = 0.0;
        double sink = 0.0;
        double stable = stableSink(body);
        double share = body.massKg() / parts.wheels().size();
        for (int i = 0; i < wheels.length; i++) {
            Wheel w = parts.wheels().get(i);
            sink = Math.max(sink, Math.min(stable, w.yields(share, wheels[i])));
            Vector3d arm = new Vector3d(w.mount()).sub(body.mass().center());
            double side = Math.abs(arm.dot(axes.right()));
            half = side > MIN_TRACK ? Math.min(half, side) : half;
            height = Math.max(height, w.travelMeters() + w.traction().radiusMeters() - arm.dot(axes.up()));
        }
        return ROLLOVER_SHARE * Constants.STANDARD_GRAVITY * Math.min(half, height) / Math.max(MIN_TRACK, height)
                * springy(height, sink, half * half);
    }

    // ---------- painel ----------

    private void read(RigidBody body, AttitudeReading now, AirState air, double altitude, double watts, EnumSet<VehicleState.Warning> warnings) {
        Vector3d nose = body.orientation().transform(axes.forward(), new Vector3d());
        double heading = Math.toDegrees(Math.atan2(nose.x, -nose.z)); // norte = -Z, leste = +X
        double speed = new Vector3d(body.velocity()).sub(air.wind()).length();
        VehicleState state = cranking() ? VehicleState.STARTING : !running() ? VehicleState.OFF : spool < 1.0 ? VehicleState.STARTING
                : body.velocity().length() < MOVING_SPEED ? VehicleState.READY : VehicleState.OPERATING;
        instruments = new Instruments(kind, state, warnings, speed, altitude, body.velocity().y(), heading < 0.0 ? heading + 360.0 : heading,
                Math.toDegrees(now.pitch()), Math.toDegrees(now.roll()), throttle, watts / 1000.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, revs(body), kind == VehicleKind.SUBMARINE ? ballast.level() : Double.NaN, course() == null ? Double.NaN : Math.hypot(course().x() - body.position().x(), course().z() - body.position().z()), flight, new GearReading(gearbox.reading().gear(), gearbox.reading().automatic(), gearbox.reading().released(), locked, parked), kind == VehicleKind.AIRPLANE ? airStress : parts.wheels().isEmpty() ? Double.NaN : frame.ratio(), worstTire(), springs, hasAir() ? pressure : hasStruts() ? struts : Double.NaN, ride, brakeHeat, oil == null ? OilReading.NONE : oil.reading());
    }

    /** Giro do motor de um carro: preso as rodas, segue a velocidade; solto ou parado, o acelerador. */
    private double revs(RigidBody body) {
        if (!kind.drives()) {
            return Double.NaN;
        }
        double speed = Math.abs(body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(axes.forward()));
        List<DriveLine> lines = gearbox.state().lines();
        double wheels = lines.stream().filter(l -> !l.jammed()).mapToDouble(l -> speed / l.maxSpeed()).max().orElse(Math.abs(throttle));
        if (!parts.screws().isEmpty()) {
            wheels = Math.max(wheels, parts.screws().stream().mapToDouble(Screw::effort).max().orElse(0.0));
        }
        return spool * Math.clamp(wheels, IDLE_REVS, 1.0);
    }
}
