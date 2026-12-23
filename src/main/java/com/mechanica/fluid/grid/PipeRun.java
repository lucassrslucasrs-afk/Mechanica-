package com.mechanica.fluid.grid;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidContents;
import com.mechanica.fluid.FluidNetwork;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.fluid.PipeSpec;
import com.mechanica.fluid.PipeState;
import com.mechanica.fluid.TankSpec;
import com.mechanica.fluid.grid.PipeGrid.Entry;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Um conjunto de canos ligados. Leva um fluido por vez, para nada se misturar. */
final class PipeRun {
    private static final double DIAMETER = 0.15;
    private static final double ROUGHNESS = 5.0e-5;
    /** Curva ou entrada, por ponta. */
    private static final double END_LOSS = 0.5;
    private static final double MAX_PRESSURE = 1.0e7;
    /** A temperatura nao e acompanhada nos canos. */
    private static final double KELVIN = 293.15;

    /** Ponta solta. */
    private record Opening(Entry entry, Face side) {}

    /** Lado de uma peca com mais de um no: valvula e bomba tem um de cada lado. */
    private record End(Entry entry, Face side) {}

    /** Trecho entre duas pecas que nao sao cano de passagem. */
    private record Stretch(End a, End b, int blocks) {}

    private record Tap(Opening opening, PipePort port, int pipe) {}

    private final GridPos anchor;
    private final List<Entry> members;
    /** Pecas que viram nos; as outras so somam comprimento. */
    private final Set<Entry> knots = new LinkedHashSet<>();
    private final List<Stretch> stretches = new ArrayList<>();
    private final List<Opening> openings = new ArrayList<>();
    /** Fracoes de mB devidas a cada ponta. */
    private final Map<Opening, Double> owed = new HashMap<>();
    private String fluid;
    private int inTransit;
    private double throughput;

    PipeRun(List<Entry> members, BiFunction<Entry, Face, Entry> linked) {
        this.members = members;
        this.anchor = members.get(0).pos;
        for (Entry e : members) {
            int links = 0;
            for (Face f : e.part.ends()) {
                if (linked.apply(e, f) != null) {
                    links++;
                } else {
                    openings.add(new Opening(e, f));
                }
            }
            if (e.part.kind() != PipePart.Kind.PIPE || links != 2 || e.part.ends().size() != 2) {
                knots.add(e);
            }
        }
        for (Entry e : knots) {
            for (Face f : e.part.ends()) {
                if (linked.apply(e, f) != null) {
                    walk(e, f, linked);
                }
            }
        }
    }

    /** Segue canos de passagem ate a proxima peca que e um no. Cada trecho e achado pelas duas pontas; vale uma. */
    private void walk(Entry from, Face side, BiFunction<Entry, Face, Entry> linked) {
        Entry at = linked.apply(from, side);
        Face entered = side.opposite();
        int blocks = 1;
        while (!knots.contains(at)) {
            Face out = entered;
            for (Face f : at.part.ends()) {
                out = f == entered ? out : f;
            }
            at = linked.apply(at, out);
            entered = out.opposite();
            blocks++;
        }
        int order = from.pos.compareTo(at.pos);
        if (order < 0 || order == 0 && side.ordinal() < entered.ordinal()) {
            stretches.add(new Stretch(new End(from, side), new End(at, entered), blocks));
        }
    }

    GridPos anchor() {
        return anchor;
    }

    String fluid() {
        return fluid;
    }

    double throughput() {
        return throughput;
    }

    void inherit(PipeRun old) {
        if (old.inTransit > 0 && (inTransit == 0 || old.fluid.equals(fluid))) {
            fluid = old.fluid;
            inTransit += old.inTransit;
        }
    }

    // ---------- passo ----------

    void advance(double seconds, PipeGrid.Surroundings around, Function<String, FluidProperties> fluids) {
        throughput = 0.0;
        for (Entry e : members) {
            e.flow = 0.0;
            e.pumpWatts = 0.0;
        }
        Map<Opening, PipePort> ports = new HashMap<>();
        for (Opening o : openings) {
            PipePort p = around.port(o.entry.pos, o.side);
            if (p != null) {
                ports.put(o, p);
            }
        }
        if (ports.size() < 2) {
            return;
        }
        choose(ports, fluids);
        FluidProperties properties = fluid == null ? null : fluids.apply(fluid);
        if (properties == null || properties.isGas()) {
            return;
        }
        boolean source = inTransit > 0;
        boolean sink = false;
        for (PipePort p : ports.values()) {
            source |= gives(p);
            sink |= takes(p);
        }
        if (source && sink) {
            solve(ports, properties, seconds);
        }
    }

    private boolean gives(PipePort p) {
        return fluid.equals(p.fluid()) && p.available() > 0;
    }

    private boolean takes(PipePort p) {
        return p.accepts(fluid) && p.room() > 0;
    }

    /** Continua com o mesmo fluido enquanto houver; so troca com os canos vazios. */
    private void choose(Map<Opening, PipePort> ports, Function<String, FluidProperties> fluids) {
        if (inTransit > 0 || fluid != null && ports.values().stream().anyMatch(this::gives)) {
            return;
        }
        String next = null;
        for (Opening o : openings) {
            PipePort p = ports.get(o);
            if (next == null && p != null && p.fluid() != null && p.available() > 0 && fluids.apply(p.fluid()) != null) {
                next = p.fluid();
            }
        }
        if (next != null && !next.equals(fluid)) {
            owed.clear();
            fluid = next;
        }
    }

    private void solve(Map<Opening, PipePort> ports, FluidProperties properties, double seconds) {
        FluidNetwork net = new FluidNetwork(2 * knots.size() + ports.size() + 1);
        Map<End, Integer> nodes = new HashMap<>();
        Map<Entry, Integer> devices = new HashMap<>();
        for (Entry e : knots) {
            if (e.part.kind() == PipePart.Kind.PIPE) {
                int node = junction(net, properties, e);
                e.part.ends().forEach(f -> nodes.put(new End(e, f), node));
                continue;
            }
            int in = junction(net, properties, e);
            int out = junction(net, properties, e);
            nodes.put(new End(e, e.part.outlet()), out);
            nodes.put(new End(e, e.part.outlet().opposite()), in);
            boolean pump = e.part.kind() == PipePart.Kind.PUMP;
            PipeSpec body = pipe(1);
            int id = net.connect(in, out, pump ? body.withPump(e.part.pump()).withCheckValve() : body);
            if (pump) {
                net.setPumpSpeed(id, e.control);
            }
            net.setOpening(id, pump ? (e.control > 0.0 ? 1.0 : 0.0) : Math.min(1.0, e.control)); // bomba parada nao deixa passar
            devices.put(e, id);
        }
        for (Stretch s : stretches) {
            int a = nodes.get(s.a);
            int b = nodes.get(s.b);
            if (a != b) {
                net.connect(a, b, pipe(s.blocks));
            }
        }
        List<Tap> taps = new ArrayList<>();
        ports.forEach((o, p) -> {
            boolean out = gives(p);
            boolean in = takes(p);
            if (out || in) {
                taps.add(new Tap(o, p, tap(net, properties, o, p, nodes.get(new End(o.entry, o.side)), out, in)));
            }
        });
        net.advance(seconds);
        devices.forEach((e, id) -> {
            PipeState state = net.pipeState(id);
            e.flow = Math.abs(state.volumeFlowM3PerS());
            e.pumpWatts = state.pumpWatts();
        });
        move(net, taps, properties.density(), seconds);
    }

    private static int junction(FluidNetwork net, FluidProperties properties, Entry e) {
        return net.addJunction(properties, e.pos.y(), MAX_PRESSURE, KELVIN);
    }

    private static PipeSpec pipe(int blocks) {
        return new PipeSpec(blocks, DIAMETER, ROUGHNESS, END_LOSS, MAX_PRESSURE, false, null);
    }

    /** Liga uma ponta. A ligacao vai sempre de fora para dentro, ou de dentro para fora se so recebe. */
    private static int tap(FluidNetwork net, FluidProperties properties, Opening o, PipePort p, int node, boolean out, boolean in) {
        double height = o.entry.pos.relative(o.side).y();
        int outside;
        if (Double.isNaN(p.pressurePa())) {
            double volume = p.capacity() * FluidVolume.M3_PER_MB;
            double held = Math.min(p.available(), p.capacity()) * FluidVolume.M3_PER_MB;
            outside = net.addTank(properties, TankSpec.open(volume, volume, MAX_PRESSURE), height, new FluidContents(held * properties.density(), KELVIN));
        } else {
            outside = net.addBoundary(properties, height, p.pressurePa(), KELVIN);
        }
        return !out ? net.connect(node, outside, pipe(1).withCheckValve())
                : net.connect(outside, node, in ? pipe(1) : pipe(1).withCheckValve());
    }

    /** Transforma vazoes em mB inteiros. Primeiro tira, depois poe: nunca aparece fluido do nada. */
    private void move(FluidNetwork net, List<Tap> taps, double density, double seconds) {
        Map<Tap, Double> arriving = new HashMap<>();
        double wanted = 0.0;
        double offered = 0.0;
        Map<Tap, Double> leaving = new HashMap<>();
        for (Tap t : taps) {
            boolean gives = gives(t.port);
            double flow = net.pipeState(t.pipe).massFlowKgPerS() / density * seconds / FluidVolume.M3_PER_MB;
            double outward = gives ? -flow : flow; // positivo = entra na ponta
            if (outward > 0.0 && takes(t.port)) {
                double due = Math.min(t.port.room(), owed.getOrDefault(t.opening, 0.0) + outward);
                arriving.put(t, due);
                wanted += due;
            } else if (outward < 0.0 && gives) {
                leaving.put(t, -outward);
                offered -= outward;
            }
        }
        int missing = (int) Math.ceil(wanted - inTransit);
        for (Map.Entry<Tap, Double> e : leaving.entrySet()) {
            if (missing > 0 && offered > 0.0) {
                int share = (int) Math.ceil(missing * e.getValue() / offered);
                offered -= e.getValue();
                int got = e.getKey().port.give(share);
                inTransit += got;
                missing -= got;
            }
        }
        int moved = 0;
        for (Map.Entry<Tap, Double> e : arriving.entrySet()) {
            int amount = Math.min(inTransit, (int) Math.floor(e.getValue()));
            int accepted = amount > 0 ? e.getKey().port.take(fluid, amount) : 0;
            inTransit -= accepted;
            moved += accepted;
            owed.put(e.getKey().opening, accepted < amount ? 0.0 : Math.min(1.0, e.getValue() - accepted));
        }
        throughput = moved * FluidVolume.M3_PER_MB / seconds;
    }
}
