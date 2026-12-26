package com.mechanica.physics.buoyancy;

import com.mechanica.api.network.Face;
import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.ImplicitLoad;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * O que a agua faz com um corpo de blocos: empurra para cima o volume que ele ocupa, inclusive o vazio dentro de um casco sem furos, e
 * segura o movimento, bem mais de lado do que de proa. Se a agua passa da borda de um casco aberto, ele enche aos poucos e afunda.
 */
public final class Hull {
    /** Caixas ao longo do lado maior e do menor, e camadas, no maximo. */
    private static final int MAX_LONG = 8;
    private static final int MAX_WIDE = 4;
    /** Coeficiente de arrasto de uma proa reta e de uma toda inclinada; de lado; e para cima e para baixo. */
    private static final double BLUNT = 0.9;
    private static final double SHARP = 0.22;
    private static final double SIDEWAYS = 1.1;
    private static final double VERTICAL = 1.2;
    /** Freio proporcional a velocidade (1/s), que faz o balanco morrer. */
    private static final double SLOW_FORWARD = 0.05;
    private static final double SLOW_SIDEWAYS = 0.5;
    private static final double SLOW_VERTICAL = 4.0;
    /** O mesmo para um corpo todo no fundo, que nao gasta forca fazendo ondas. */
    private static final double SLOW_DEEP = 0.4;
    /** Pontos da borda de um casco aberto que procuram a agua. */
    private static final int RIM_POINTS = 12;
    /** Agua entrando pela borda: velocidade maxima (m/s) e quanto dela passa. */
    private static final double INFLOW_SPEED = 3.0;
    private static final double INFLOW = 0.3;
    /** Parte do casco que a bomba de porao esvazia por segundo, com a borda fora d'agua. */
    private static final double BAILING = 0.03;
    private static final double FULL = 0.999;
    /** Quanto abaixo da borda ele procura a agua (m). */
    private static final double LOOK_DOWN = 0.5;
    /** Cosseno da inclinacao ate onde o casco ainda corta a agua como um barco. */
    private static final double UPRIGHT = 0.5;

    /** Pedaco do corpo que desloca agua. @param hold de que porao ele e, ou -1 se e um bloco */
    private static final class Lump {
        final Vector3d center;
        final Vector3d half;
        final double volume;
        final int hold;
        /** Volume debaixo d'agua (m3) e o meio dele no mundo, no passo atual. */
        double wet;
        final Vector3d at = new Vector3d();

        Lump(Vector3d center, Vector3d half, double volume, int hold) {
            this.center = center;
            this.half = half;
            this.volume = volume;
            this.hold = hold;
        }
    }

    /** Vazio que a agua so alcanca por cima. */
    private static final class Hold {
        final Set<GridPos> cells;
        final double volume;
        /** Pontos da borda; nenhum num espaco fechado. */
        final List<Vector3d> rim = new ArrayList<>();
        int mouth;
        double flooded;

        Hold(Set<GridPos> cells) {
            this.cells = cells;
            this.volume = cells.size();
        }
    }

    private final FlightAxes axes;
    private final List<Lump> lumps = new ArrayList<>();
    private final List<Hold> holds = new ArrayList<>();
    private final Set<GridPos> dry = new HashSet<>();
    private final double length;
    private final double beam;
    private final double height;
    private final double bow;
    private final double capacity;
    private boolean afloat;
    private double freeboard;
    private boolean submerged;
    private double lift;
    private final Vector3d middle = new Vector3d();

    /**
     * @param volumes quanto cada bloco desloca (m3)
     * @param sealed blocos que nao deixam a agua passar
     * @param sloped quais deles sao inclinados: na proa, cortam a agua
     */
    public Hull(Map<GridPos, Double> volumes, Set<GridPos> sealed, Set<GridPos> sloped, FlightAxes axes) {
        this.axes = axes;
        // a agua desce e se espalha: o que segura gas de cabeca para baixo segura a agua do lado de fora
        for (Compartment space : EnvelopeFinder.find(sealed, Set.of(), Face.DOWN)) {
            holds.add(new Hold(space.cells()));
            dry.addAll(space.cells());
        }
        Set<GridPos> all = new HashSet<>(volumes.keySet());
        all.addAll(dry);
        int[] min = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] max = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (GridPos p : all) {
            int[] c = {p.x(), p.y(), p.z()};
            for (int i = 0; i < 3; i++) {
                min[i] = Math.min(min[i], c[i]);
                max[i] = Math.max(max[i], c[i]);
            }
        }
        int[] size = new int[3];
        for (int i = 0; i < 3; i++) {
            int across = max[i] - min[i] + 1;
            boolean longer = i == 1 || across >= max[2 - i] - min[2 - i] + 1;
            size[i] = Math.ceilDiv(across, longer ? MAX_LONG : MAX_WIDE);
        }
        Vector3d span = new Vector3d(max[0] - min[0] + 1, max[1] - min[1] + 1, max[2] - min[2] + 1);
        length = Math.abs(span.dot(axes.forward()));
        beam = Math.abs(span.dot(axes.right()));
        height = Math.abs(span.dot(axes.up()));
        Map<GridPos, Double> blocks = new HashMap<>(volumes);
        blocks.keySet().removeAll(dry);
        split(blocks, min, size, -1);
        for (int i = 0; i < holds.size(); i++) {
            Hold hold = holds.get(i);
            Map<GridPos, Double> empty = new HashMap<>();
            hold.cells.forEach(p -> empty.put(p, 1.0));
            split(empty, min, size, i);
            rim(hold, sealed);
        }
        bow = bow(sealed, sloped);
        capacity = lumps.stream().mapToDouble(l -> l.volume).sum();
    }

    private void split(Map<GridPos, Double> cells, int[] min, int[] size, int hold) {
        Map<List<Integer>, double[]> sums = new HashMap<>();
        cells.forEach((p, v) -> {
            int[] c = {p.x(), p.y(), p.z()};
            double[] s = sums.computeIfAbsent(List.of((c[0] - min[0]) / size[0], (c[1] - min[1]) / size[1], (c[2] - min[2]) / size[2]),
                    k -> new double[] {0, 0, 0, 0, 1e9, 1e9, 1e9, -1e9, -1e9, -1e9});
            for (int i = 0; i < 3; i++) {
                s[i] += v * (c[i] + 0.5);
                s[4 + i] = Math.min(s[4 + i], c[i]);
                s[7 + i] = Math.max(s[7 + i], c[i] + 1.0);
            }
            s[3] += v;
        });
        sums.entrySet().stream().sorted((a, b) -> Arrays.compare(a.getKey().toArray(Integer[]::new), b.getKey().toArray(Integer[]::new))).map(Map.Entry::getValue)
                .filter(s -> s[3] > 0.0).forEach(s -> lumps.add(new Lump(new Vector3d(s[0], s[1], s[2]).div(s[3]), new Vector3d(s[7] - s[4], s[8] - s[5], s[9] - s[6]).mul(0.5), s[3], hold)));
    }

    private static void rim(Hold hold, Set<GridPos> sealed) {
        List<GridPos> open = hold.cells.stream().filter(p -> !hold.cells.contains(p.relative(Face.UP)) && !sealed.contains(p.relative(Face.UP))).sorted().toList();
        hold.mouth = open.size();
        for (int i = 0; i < Math.min(RIM_POINTS, open.size()); i++) {
            GridPos p = open.get(open.size() <= RIM_POINTS ? i : i * (open.size() - 1) / (RIM_POINTS - 1));
            hold.rim.add(new Vector3d(p.x() + 0.5, p.y() + 1.0, p.z() + 0.5));
        }
    }

    /** Coeficiente de arrasto de proa, pela parte da frente do casco que e inclinada. */
    private double bow(Set<GridPos> sealed, Set<GridPos> sloped) {
        Map<List<Long>, GridPos> front = new HashMap<>();
        Vector3d right = axes.right();
        for (GridPos p : sealed) {
            Vector3d at = new Vector3d(p.x(), p.y(), p.z());
            front.merge(List.of(Math.round(at.dot(right)), Math.round(at.dot(axes.up()))), p, (a, b) -> new Vector3d(b.x() - a.x(), b.y() - a.y(), b.z() - a.z()).dot(axes.forward()) > 0.0 ? b : a);
        }
        double share = front.isEmpty() ? 0.0 : (double) front.values().stream().filter(sloped::contains).count() / front.size();
        return BLUNT + (SHARP - BLUNT) * share;
    }

    /** Celulas de dentro do casco que ficam secas. */
    public Set<GridPos> dry() {
        return dry;
    }

    /** Volume que o corpo todo desloca, afundado ate a borda (m3). */
    public double capacity() {
        return capacity;
    }

    /** Quanto a proa resiste: ver as constantes. */
    double bow() {
        return bow;
    }

    /** Alguma parte tocou a agua no ultimo passo. */
    public boolean afloat() {
        return afloat;
    }

    /** Altura da borda mais baixa acima da agua (m), no maximo uns 0,5; infinito sem casco aberto. */
    public double freeboard() {
        return freeboard;
    }

    /** Ha um espaco fechado por todos os lados, que nao enche nem no fundo. */
    public boolean enclosed() {
        return holds.stream().anyMatch(h -> h.rim.isEmpty());
    }

    /** Nada ficou para fora da agua no ultimo passo. */
    public boolean submerged() {
        return submerged;
    }

    /** O que a agua empurrou para cima no ultimo passo (N), e em que ponto, na grade local. */
    public double lift() {
        return lift;
    }

    public Vector3dc middle() {
        return middle;
    }

    /** Parte dos poroes cheia de agua, de 0 a 1. */
    public double flooded() {
        double all = holds.stream().mapToDouble(h -> h.volume).sum();
        return all == 0.0 ? 0.0 : holds.stream().mapToDouble(h -> h.volume * h.flooded).sum() / all;
    }

    /**
     * Um passo: aplica as forcas da agua ao corpo. Chamar depois do peso e dos motores.
     *
     * @param density kg por m3 da agua, na escala de peso dos blocos
     */
    public void tick(RigidBody body, TerrainView terrain, double density, double seconds) {
        afloat = false;
        submerged = true;
        lift = 0.0;
        middle.zero();
        freeboard = Double.POSITIVE_INFINITY;
        Vector3d up = body.orientation().transformInverse(new Vector3d(0.0, 1.0, 0.0), new Vector3d());
        for (Hold h : holds) {
            flood(h, body, terrain, seconds);
        }
        double weight = density * Constants.STANDARD_GRAVITY;
        for (Lump l : lumps) {
            double reach = Math.abs(up.x) * l.half.x + Math.abs(up.y) * l.half.y + Math.abs(up.z) * l.half.z;
            body.toWorld(l.center, l.at);
            double surface = WaterSurface.height(terrain, l.at.x, l.at.y, l.at.z, reach);
            double under = surface == WaterSurface.NONE ? 0.0 : Math.clamp((surface - l.at.y + reach) / (2.0 * reach), 0.0, 1.0);
            submerged &= under == 1.0;
            l.wet = l.volume * under * (l.hold < 0 ? 1.0 : 1.0 - holds.get(l.hold).flooded);
            if (l.wet > 0.0) {
                afloat = true;
                lift += weight * l.wet;
                middle.fma(weight * l.wet, l.center);
                l.at.y -= reach * (1.0 - under); // o empuxo age no meio da parte molhada
                body.applyForce(new Vector3d(0.0, weight * l.wet, 0.0), l.at);
            }
        }
        if (afloat) {
            middle.div(lift);
            ImplicitLoad.apply(body, b -> drag(b, density), seconds);
        }
    }

    private void drag(RigidBody body, double density) {
        Vector3d v = new Vector3d();
        // a agua e plana: quem a corta de lado e empurrado de lado, e nao para cima, mesmo inclinado
        Vector3d forward = body.orientation().transform(axes.forward(), new Vector3d());
        Vector3d up = body.orientation().transform(axes.up(), new Vector3d());
        if (Math.abs(up.y) > UPRIGHT) {
            up.set(0.0, 1.0, 0.0);
            forward.y = 0.0;
            forward.normalize();
        }
        Vector3d right = forward.cross(up, new Vector3d());
        double whole = submerged ? new Vector3d(body.velocity()).dot(up) : 0.0;
        for (Lump l : lumps) {
            if (l.wet == 0.0) {
                continue;
            }
            body.velocityAt(l.at, v);
            double mass = density * l.wet;
            double ahead = v.dot(forward);
            double aside = v.dot(right);
            double rise = v.dot(up);
            // a area de frente de cada pedaco e o volume molhado dele dividido pelo comprimento do casco, e assim por diante
            double f = -mass * ahead * (SLOW_FORWARD + 0.5 * bow * Math.abs(ahead) / length);
            double s = -mass * aside * (SLOW_SIDEWAYS + 0.5 * SIDEWAYS * Math.abs(aside) / beam);
            double u = mass * whole * (SLOW_VERTICAL - SLOW_DEEP) - mass * rise * (SLOW_VERTICAL + 0.5 * VERTICAL * Math.abs(rise) / height);
            Vector3d force = new Vector3d(forward).mul(f).fma(s, right).fma(u, up);
            body.applyForce(force, l.at);
        }
    }

    private void flood(Hold hold, RigidBody body, TerrainView terrain, double seconds) {
        double in = 0.0;
        Vector3d at = new Vector3d();
        for (Vector3d point : hold.rim) {
            body.toWorld(point, at);
            double surface = WaterSurface.height(terrain, at.x, at.y, at.z, LOOK_DOWN);
            double depth = surface == WaterSurface.NONE ? 0.0 : Math.max(0.0, surface - at.y);
            freeboard = Math.min(freeboard, surface == WaterSurface.NONE ? LOOK_DOWN : at.y - surface);
            in += depth > 0.0 ? Math.min(INFLOW_SPEED, Math.sqrt(2.0 * Constants.STANDARD_GRAVITY * depth)) : 0.0;
        }
        if (in > 0.0) {
            hold.flooded = Math.min(FULL, hold.flooded + INFLOW * in * hold.mouth / hold.rim.size() / hold.volume * seconds);
        } else {
            hold.flooded = Math.max(0.0, hold.flooded - BAILING * seconds);
        }
    }
}
