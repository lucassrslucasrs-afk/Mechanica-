package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Oleo sob pressao num veiculo: bombas giradas pelo motor empurram o de um reservatorio, por mangueiras, ate o que ele move. A pressao da
 * a forca e a vazao da a velocidade: com varias coisas se mexendo juntas, elas repartem o que as bombas dao.
 */
public final class Hydraulics {
    /** Pressao de trabalho (Pa), e a mesma em bar. */
    public static final double PRESSURE = 25.0e6;
    public static final double BAR = 250.0;
    /** O que uma bomba empurra com o motor ligado (L/s). */
    public static final double PUMP_FLOW = 8.0;
    static final double LITERS = 1000.0;
    /** Oleo que cada coisa movida precisa ter no reservatorio (L). */
    static final double LITERS_EACH = 20.0;
    /** Com menos que esta parte do oleo, as bombas so sugam ar. */
    private static final double DRY = 0.25;
    /** Oleo de todo sujo: a pressao que falta. */
    private static final double DIRTY_LOSS = 0.6;
    /** Litros bombeados que sujam todo o oleo de um reservatorio, e a parte da sujeira que passa por um filtro. */
    private static final double LIFE_LITERS = 40_000.0;
    private static final double FILTERED = 0.04;
    /** A partir daqui o painel avisa. */
    public static final double DIRTY = 0.6;
    /** O que uma bomba gasta so para girar (W). */
    private static final double IDLE_WATTS = 1500.0;

    /** Tudo que as mangueiras juntam. */
    public static final class Circuit {
        private final List<GridPos> pumps = new ArrayList<>();
        private final List<GridPos> reservoirs = new ArrayList<>();
        private final List<GridPos> motors = new ArrayList<>();
        private final Set<GridPos> distributors = new TreeSet<>();
        private final List<GridPos> units = new ArrayList<>();
        /** Parte da vazao que chega a cada peca, pelo caminho com as valvulas mais abertas. */
        private final Map<GridPos, Double> reach = new HashMap<>();
        private boolean driving;
        private double liters;
        private double dirt;
        private int filters;
        private int users;
        private int turning;
        private boolean steering;
        private double wanted;
        private double share = 1.0;
        private double pressure;

        public List<GridPos> reservoirs() {
            return reservoirs;
        }

        List<GridPos> motors() {
            return motors;
        }

        public double liters() {
            return liters;
        }

        public double dirt() {
            return dirt;
        }

        /** Parte da pressao cheia que ha agora. */
        public double pressure() {
            return pressure;
        }

        /** Oleo que ha em relacao ao que as coisas ligadas a ele pedem. */
        double filled() {
            return Math.min(1.0, liters / (LITERS_EACH * Math.max(1, users)));
        }

        boolean dry() {
            return filled() < DRY;
        }

        /** Parte da velocidade cheia que uma peca consegue. */
        double speed(double open) {
            return dry() ? 0.0 : share * open * filled();
        }

        /** Pede vazao (L/s) para este passo. */
        void draw(double litersPerSecond) {
            wanted += litersPerSecond;
        }
    }

    private final List<Circuit> circuits;
    private final Map<GridPos, Circuit> circuitOf = new HashMap<>();
    /** Suspensoes a oleo. */
    private final Set<GridPos> struts = new TreeSet<>();

    private Hydraulics(List<Circuit> circuits, SortedMap<GridPos, VehicleBlock> blocks, Set<GridPos> driven, Set<GridPos> wired) {
        this.circuits = circuits;
        for (Circuit c : circuits) {
            c.reach.keySet().forEach(p -> circuitOf.put(p, c));
            c.turning = (int) c.pumps.stream().filter(driven::contains).count();
            c.driving = c.motors.stream().anyMatch(driven::contains);
            c.steering = c.units.stream().anyMatch(wired::contains);
        }
        blocks.forEach((p, b) -> {
            if (strut(b)) {
                struts.add(p);
            }
        });
    }

    /**
     * @param driven bombas e motores hidraulicos ligados a um motor
     * @param wired pecas a que o painel chega
     * @return nulo se nao ha nada de oleo a bordo
     */
    public static Hydraulics of(SortedMap<GridPos, VehicleBlock> blocks, Set<GridPos> driven, Set<GridPos> wired) {
        List<Circuit> found = trace(blocks);
        return found.isEmpty() && blocks.values().stream().noneMatch(Hydraulics::uses) ? null : new Hydraulics(found, blocks, driven, wired);
    }

    private static boolean strut(VehicleBlock b) {
        return b != null && b.spec() instanceof WheelSpec w && w.rig() != null && w.rig().oil();
    }

    private static HydraulicSpec oil(VehicleBlock b) {
        return b != null && b.spec() instanceof HydraulicSpec h ? h : null;
    }

    /** O oleo passa por ela. */
    private static boolean carries(VehicleBlock b) {
        return oil(b) != null || b != null && b.spec() instanceof JointSpec j && j.kind().passes();
    }

    /** So existe para ser movida a oleo. */
    private static boolean uses(VehicleBlock b) {
        return b.spec() instanceof JointSpec j && j.kind().needsOil() || strut(b);
    }

    private static boolean takes(VehicleBlock b) {
        return b != null && (uses(b) || b.spec() instanceof JointSpec j && !j.kind().steered());
    }

    static List<Circuit> trace(SortedMap<GridPos, VehicleBlock> blocks) {
        List<Circuit> out = new ArrayList<>();
        Map<GridPos, Circuit> seen = new TreeMap<>();
        for (GridPos start : blocks.keySet()) {
            if (oil(blocks.get(start)) == null || seen.containsKey(start)) {
                continue;
            }
            Circuit c = new Circuit();
            List<GridPos> cells = new ArrayList<>(List.of(start));
            ArrayDeque<GridPos> open = new ArrayDeque<>(cells);
            seen.put(start, c);
            while (!open.isEmpty()) {
                GridPos p = open.poll();
                for (Face f : Face.values()) {
                    GridPos to = p.relative(f);
                    if (carries(blocks.get(to)) && seen.putIfAbsent(to, c) == null) {
                        cells.add(to);
                        open.add(to);
                    }
                }
            }
            fill(c, cells, blocks);
            out.add(c);
        }
        return out;
    }

    private static void fill(Circuit c, List<GridPos> cells, Map<GridPos, VehicleBlock> blocks) {
        double soiled = 0.0;
        for (GridPos p : cells) {
            HydraulicSpec h = oil(blocks.get(p));
            if (h == null) {
                continue;
            }
            switch (h.part()) {
                case PUMP -> c.pumps.add(p);
                case RESERVOIR -> {
                    c.reservoirs.add(p);
                    c.liters += h.liters();
                    soiled += h.liters() * h.dirt();
                }
                case FILTER -> c.filters++;
                case DISTRIBUTOR -> c.distributors.add(p);
                case MOTOR -> c.motors.add(p);
                case STEERING -> c.units.add(p);
                default -> { }
            }
        }
        c.dirt = c.liters > 0.0 ? soiled / c.liters : 0.0;
        c.pumps.sort(Comparator.naturalOrder());
        c.motors.sort(Comparator.naturalOrder());
        // da bomba para fora: a valvula mais fechada do caminho manda, e vale o melhor caminho
        PriorityQueue<Map.Entry<GridPos, Double>> open = new PriorityQueue<>(Map.Entry.<GridPos, Double>comparingByValue().reversed());
        for (GridPos p : c.pumps.isEmpty() ? List.of(cells.get(0)) : c.pumps) {
            open.add(Map.entry(p, 1.0));
        }
        while (!open.isEmpty()) {
            Map.Entry<GridPos, Double> e = open.poll();
            if (c.reach.putIfAbsent(e.getKey(), e.getValue()) != null) {
                continue;
            }
            for (Face f : Face.values()) {
                GridPos to = e.getKey().relative(f);
                VehicleBlock b = blocks.get(to);
                if (carries(blocks.get(e.getKey())) && (carries(b) || takes(b)) && !c.reach.containsKey(to)) {
                    open.add(Map.entry(to, Math.min(e.getValue(), oil(b) == null ? 1.0 : oil(b).open())));
                }
            }
        }
        c.users = (int) c.reach.keySet().stream().filter(p -> takes(blocks.get(p))).count() + c.motors.size() + c.units.size();
    }

    /** Motores hidraulicos que uma bomba gira. */
    record Piped(GridPos pump, List<GridPos> motors) {}

    /** Os de cada circuito. @param turned a bomba recebe um motor pelo eixo */
    static List<Piped> links(SortedMap<GridPos, VehicleBlock> blocks, Predicate<GridPos> turned) {
        List<Piped> out = new ArrayList<>();
        for (Circuit c : trace(blocks)) {
            if (!c.motors.isEmpty()) {
                c.pumps.stream().filter(turned).findFirst().ifPresent(p -> out.add(new Piped(p, List.copyOf(c.motors))));
            }
        }
        return out;
    }

    public List<Circuit> circuits() {
        return circuits;
    }

    /** O circuito que chega a uma peca; nulo se nenhum. */
    public Circuit at(Collection<GridPos> some) {
        return some.stream().map(circuitOf::get).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** Parte da vazao que passa pelas valvulas ate uma peca. */
    double open(Collection<GridPos> some) {
        return some.stream().filter(circuitOf::containsKey).mapToDouble(p -> circuitOf.get(p).reach.get(p)).max().orElse(0.0);
    }

    /** Um distribuidor deste circuito recebe o painel. @param wired pecas a que ele chega */
    static boolean commanded(Circuit c, Set<GridPos> wired) {
        return c != null && c.distributors.stream().anyMatch(wired::contains);
    }

    /** Comeco do passo: ve o que o motor da agora. */
    public void begin(boolean running) {
        for (Circuit c : circuits) {
            c.share = Math.min(1.0, c.turning * PUMP_FLOW / Math.max(1.0e-6, c.wanted));
            c.wanted = 0.0;
            c.pressure = running && c.turning > 0 && !c.dry() ? 1.0 - DIRTY_LOSS * c.dirt : 0.0;
        }
    }

    /** Fim do passo: o oleo que correu se suja. @return o que as bombas gastaram so para girar (W) */
    public double end(double seconds) {
        double watts = 0.0;
        for (Circuit c : circuits) {
            if (c.pressure > 0.0) {
                double moved = Math.min(c.wanted, c.turning * PUMP_FLOW) * seconds;
                c.dirt = Math.min(1.0, c.dirt + moved * (HydraulicSpec.CAPACITY / c.liters) / LIFE_LITERS * (c.filters > 0 ? FILTERED : 1.0));
                watts += IDLE_WATTS * c.turning;
            }
        }
        return watts;
    }

    /** Pressao na direcao hidraulica; NaN sem uma no caminho das barras. */
    /**
     * Algum motor a oleo esta entre estas pecas. Cada motor tem a valvula dele: os dois lados de uma maquina podem girar em sentidos
     * contrarios, como num diferencial para esteiras.
     */
    boolean pipes(Collection<GridPos> turning) {
        return circuits.stream().anyMatch(c -> c.motors.stream().anyMatch(turning::contains));
    }

    double steering() {
        return circuits.stream().filter(c -> c.steering).mapToDouble(c -> c.pressure).max().orElse(Double.NaN);
    }

    /** Parte da forca que os motores hidraulicos fazem; 1 se nenhum gira as rodas. @param watts o que as rodas pedem */
    double drive(double watts) {
        double out = 1.0;
        for (Circuit c : circuits) {
            if (c.driving) {
                c.draw(watts * LITERS / PRESSURE);
                out = Math.min(out, c.pressure * c.share);
            }
        }
        return out;
    }

    /** Alguma suspensao a oleo esta sem mangueira. */
    boolean loose() {
        return !circuitOf.keySet().containsAll(struts);
    }

    /** Pressao que chega na suspensao; zero se falta mangueira em alguma. @param liters quanto cada uma toma agora (L/s) */
    double struts(double liters) {
        double out = struts.isEmpty() || loose() ? 0.0 : 1.0;
        for (GridPos p : struts) {
            Circuit c = circuitOf.get(p);
            if (c != null) {
                c.draw(liters);
                out = Math.min(out, c.pressure * (liters > 0.0 ? c.share : 1.0));
            }
        }
        return out;
    }

    /** O que falta para ele trabalhar. */
    public VehicleBuilder.Advice advice() {
        for (Circuit c : circuits) {
            if (c.users == 0) {
                continue;
            }
            if (c.pumps.isEmpty() || c.turning == 0) {
                return VehicleBuilder.Advice.NO_PUMP;
            }
            if (c.filled() < 1.0) {
                return VehicleBuilder.Advice.LOW_OIL;
            }
        }
        return VehicleBuilder.Advice.NONE;
    }

    /** Poe oleo novo no circuito de um reservatorio. */
    public void fill(GridPos reservoir, double liters) {
        Circuit c = circuitOf.get(reservoir);
        double now = Math.min(HydraulicSpec.CAPACITY * c.reservoirs.size(), c.liters + liters);
        c.dirt = c.liters * c.dirt / now;
        c.liters = now;
    }

    /** Litros em cada reservatorio do circuito deste. */
    public double liters(GridPos reservoir) {
        Circuit c = circuitOf.get(reservoir);
        return c == null ? 0.0 : c.liters / c.reservoirs.size();
    }

    public double dirt(GridPos reservoir) {
        Circuit c = circuitOf.get(reservoir);
        return c == null ? 0.0 : c.dirt;
    }

    /** O circuito em pior estado, para o painel; nulo se nao ha nenhum. */
    public OilReading reading() {
        Circuit worst = circuits.stream().filter(c -> c.users > 0).min(Comparator.comparingDouble(c -> c.pressure)).orElse(null);
        return worst == null ? OilReading.NONE : new OilReading(BAR * worst.pressure, worst.liters, worst.dirt);
    }

    boolean low() {
        return circuits.stream().anyMatch(c -> c.users > 0 && c.filled() < 1.0);
    }

    boolean dirty() {
        return circuits.stream().anyMatch(c -> c.users > 0 && c.dirt >= DIRTY);
    }
}
