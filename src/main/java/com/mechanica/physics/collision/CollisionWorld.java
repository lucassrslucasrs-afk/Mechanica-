package com.mechanica.physics.collision;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Move os corpos com colisao contra o terreno e entre si.
 *
 * <p>Uso por tick: aplicar as forcas de cada corpo (inclusive o peso) e chamar {@link #step}. Corpos parados adormecem e
 * nao custam nada ate uma forca mudar, um bloco proximo mudar ou outro corpo encostar. Um corpo que toca chunk
 * descarregado fica congelado.
 *
 * <p>Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class CollisionWorld {
    /** Situacao de um corpo. */
    public enum Activity {
        ACTIVE,
        /** Em repouso, sem custo. */
        SLEEPING,
        /** Encostado em area nao carregada: parado ate ela carregar. */
        FROZEN
    }

    /** Maior deslocamento entre duas deteccoes (m): menor que meio bloco, para nada ser atravessado. */
    private static final double MAX_MOTION = 0.4;
    private static final int MAX_DETECTIONS = 32;
    private static final double SUBSTEP_SECONDS = 0.0125;
    /** Distancia minima em que contatos sao antecipados (m). */
    private static final double BASE_MARGIN = 0.05;
    private static final double SLEEP_SPEED = 0.03;
    private static final double SLEEP_AFTER_SECONDS = 0.5;
    private static final double FORCE_CHANGE = 0.01;
    /** Um contato e o mesmo do passo anterior se quase nao saiu do lugar no corpo (m). */
    private static final double SAME_POINT = 0.15;

    private static final class Entry {
        final int id;
        final RigidBody body;
        final BodyShape shape;
        /** Distancia do centro de massa ao canto mais longe (m). */
        final double radius;
        Activity activity = Activity.ACTIVE;
        double stillFor;
        /** Neste passo ninguem calculou as forcas dele: continua dormindo. */
        boolean left;
        double frozenMargin;
        final Vector3d restForce = new Vector3d();
        final Vector3d restTorque = new Vector3d();
        // caixa no mundo, com folga
        final Vector3d min = new Vector3d();
        final Vector3d max = new Vector3d();

        /** O corpo inteiro, se este e uma parte dele. */
        final Entry whole;

        Entry(int id, RigidBody body, BodyShape shape, Entry whole) {
            this.whole = whole;
            this.id = id;
            this.body = body;
            this.shape = shape;
            GridBox b = shape.bounds();
            Vector3dc c = body.mass().center();
            double x = Math.max(c.x() - b.min().x(), b.max().x() + 1 - c.x());
            double y = Math.max(c.y() - b.min().y(), b.max().y() + 1 - c.y());
            double z = Math.max(c.z() - b.min().z(), b.max().z() + 1 - c.z());
            this.radius = Math.sqrt(x * x + y * y + z * z);
        }

        /** Velocidade que o peso e as outras forcas somam por segundo. */
        double pull() {
            return whole == null ? body.force().length() / body.massKg() : whole.pull();
        }

        boolean sameBody(Entry other) {
            return (whole == null ? this : whole) == (other.whole == null ? other : other.whole);
        }

        double maxPointSpeed() {
            return body.velocity().length() + body.angularVelocity().length() * radius;
        }
    }

    private record Pair(int a, int b) {}

    private final TerrainView terrain;
    private final Map<Integer, Entry> entries = new LinkedHashMap<>();
    private final Map<GridPos, Collider[]> terrainCache = new HashMap<>();
    private final Map<GridPos, CellShape> shapeCache = new HashMap<>();
    /** Mudancas no mundo chegam por {@link #onTerrainChanged}; as que nao avisam valem depois deste numero de passos. */
    private static final int CACHE_STEPS = 10;
    private int cachedFor;
    private final TerrainView cached = new TerrainView() {
        private GridPos asked;
        private CellShape found;

        /** Quem pergunta isto em seguida quer a forma: a procura e uma so. */
        @Override
        public boolean isLoaded(GridPos pos) {
            asked = pos;
            found = shapeCache.get(pos);
            return found != null || terrain.isLoaded(pos);
        }

        @Override
        public CellShape shape(GridPos pos) {
            return pos == asked && found != null ? found : terrainShape(pos);
        }

        @Override
        public boolean isOpen(GridPos min, GridPos max) {
            return terrain.isOpen(min, max);
        }

        @Override
        public double waterTop(GridPos pos) {
            return terrain.waterTop(pos);
        }
    };
    private final TerrainWindow window = new TerrainWindow(this::terrainAt);
    private final Map<Pair, List<Contact>> previous = new HashMap<>();
    private final BoxCollision boxes = new BoxCollision();
    private final ContactSolver solver = new ContactSolver();
    private final OrientedBox boxA = new OrientedBox();
    private final OrientedBox boxB = new OrientedBox();
    private final Vector3d temp = new Vector3d();
    private int nextId = 1;
    private int contactCount;

    private final List<Joint> joints = new ArrayList<>();

    /** Liga dois corpos (cabo, mola, engate). Os dois acordam e dormem juntos. */
    public void addJoint(Joint joint) {
        joints.add(joint);
        Entry b = entries.get(joint.b);
        if (b != null) {
            wake(b);
        }
        Entry a = joint.a == 0 ? null : entries.get(joint.a);
        if (a != null) {
            wake(a);
        }
    }

    public void removeJoint(Joint joint) {
        joints.remove(joint);
    }

    public List<Joint> joints() {
        return java.util.Collections.unmodifiableList(joints);
    }

    public CollisionWorld(TerrainView terrain) {
        if (terrain == null) {
            throw new IllegalArgumentException("terrain obrigatorio");
        }
        this.terrain = terrain;
    }

    public int add(RigidBody body, BodyShape shape) {
        if (body == null || shape == null) {
            throw new IllegalArgumentException("body e shape obrigatorios");
        }
        int id = nextId++;
        entries.put(id, new Entry(id, body, shape, null));
        return id;
    }

    /** Parte de um corpo que ja esta aqui: dorme e acorda com ele, e os dois nao se empurram. Retirar antes dele. */
    public int add(RigidBody body, BodyShape shape, int whole) {
        int id = nextId++;
        entries.put(id, new Entry(id, body, shape, require(whole)));
        return id;
    }

    /** Quanto uma parte entra em outra (m). @param ignored pontos do mundo que nao contam */
    public double depth(int one, int other, Predicate<Vector3dc> ignored) {
        Entry a = require(one);
        Entry b = require(other);
        bounds(a, 0.0);
        bounds(b, 0.0);
        double depth = 0.0;
        if (overlap(a, b)) {
            for (Contact c : touching(a, b, 0.0)) {
                depth = ignored.test(c.point) ? depth : Math.max(depth, -c.separation);
            }
        }
        return depth;
    }

    /** Retira o corpo; quem estava apoiado nele acorda. */
    public void remove(int id) {
        Entry e = require(id);
        bounds(e, BASE_MARGIN * 2);
        entries.remove(id);
        previous.keySet().removeIf(p -> p.a == id || p.b == id);
        for (Entry other : entries.values()) {
            bounds(other, BASE_MARGIN * 2);
            if (overlap(e, other)) {
                wake(other);
            }
        }
    }

    public RigidBody body(int id) {
        return require(id).body;
    }

    public Activity activity(int id) {
        return require(id).activity;
    }

    public void wake(int id) {
        wake(require(id));
    }

    /**
     * Para nao calcular as forcas de quem dorme: o proximo passo o deixa quieto, sem compara-las com as de quando ele parou.
     *
     * @return falso se ele esta acordado, e as forcas sao necessarias
     */
    public boolean leaveAsleep(int id) {
        Entry e = require(id);
        e.left = e.activity == Activity.SLEEPING && e.maxPointSpeed() <= SLEEP_SPEED;
        return e.left;
    }

    /** Contatos usados no ultimo passo, ja reduzidos (diagnostico). */
    public int contactCount() {
        return contactCount;
    }

    /** Quanto o corpo, na pose atual, entra no terreno (m); zero se nao encosta. */
    public double terrainDepth(int id) {
        Entry e = require(id);
        bounds(e, 0.0);
        double depth = 0.0;
        for (Contact c : againstTerrain(e, 0.0, 0.0)) {
            depth = Math.max(depth, -c.separation);
        }
        forgetTerrain();
        return depth;
    }

    /** Diagnostico: pontos (no mundo) onde o corpo encosta no terreno. */
    public java.util.List<Vector3d> terrainPoints(int id) {
        Entry e = require(id);
        bounds(e, 0.0);
        java.util.List<Vector3d> out = new java.util.ArrayList<>();
        for (Contact c : againstTerrain(e, 0.0, 0.0)) {
            if (c.separation < 0.0) {
                out.add(new Vector3d(c.point));
            }
        }
        forgetTerrain();
        return out;
    }

    private void forgetTerrain() {
        cachedFor = 0;
        terrainCache.clear();
        shapeCache.clear();
    }

    /** O mesmo terreno, com as formas ja lidas neste e nos ultimos passos. */
    public TerrainView terrain() {
        return cached;
    }

    /** Verdadeiro se parte do corpo, na pose atual, esta em area nao carregada. */
    public boolean unloaded(int id) {
        Entry e = require(id);
        bounds(e, BASE_MARGIN);
        return touchesUnloaded(e);
    }

    /** Avisar quando um bloco do mundo muda: acorda os corpos por perto. */
    public void onTerrainChanged(GridPos p) {
        shapeCache.remove(p);
        for (int x = -1; x <= 1; x++) { // a forma usada nos choques depende dos vizinhos
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    terrainCache.remove(new GridPos(p.x() + x, p.y() + y, p.z() + z));
                }
            }
        }
        for (Entry e : entries.values()) {
            bounds(e, 1.0);
            if (p.x() + 1 >= e.min.x && p.x() <= e.max.x && p.y() + 1 >= e.min.y && p.y() <= e.max.y
                    && p.z() + 1 >= e.min.z && p.z() <= e.max.z) {
                wake(e);
            }
        }
    }

    private static void wake(Entry e) {
        if (e.whole != null) {
            wake(e.whole);
        }
        if (e.activity == Activity.SLEEPING) {
            e.activity = Activity.ACTIVE;
        }
        e.stillFor = 0.0;
    }

    // ---------- passo ----------

    public void step(double dt) {
        if (!(dt > 0.0) || !Double.isFinite(dt)) {
            throw new IllegalArgumentException("dt deve ser > 0: " + dt);
        }
        contactCount = 0;
        for (Entry e : entries.values()) {
            if (e.whole != null) {
                e.activity = e.whole.activity; // ele veio antes na lista
                continue;
            }
            if (e.body.driven()) {
                e.activity = e.maxPointSpeed() > 0.0 ? Activity.ACTIVE : Activity.SLEEPING;
                continue;
            }
            boolean left = e.left;
            e.left = false;
            if (left && e.activity == Activity.SLEEPING) {
                continue;
            }
            if (e.activity == Activity.SLEEPING && (changed(e.body.force(), e.restForce, e.body.massKg())
                    || changed(e.body.torque(), e.restTorque, e.body.massKg()) || e.maxPointSpeed() > SLEEP_SPEED)) {
                wake(e);
            }
            if (e.activity == Activity.FROZEN) {
                bounds(e, e.frozenMargin); // a mesma folga de quando parou, senao soltaria antes de a area carregar
                if (!touchesUnloaded(e)) {
                    e.activity = Activity.ACTIVE;
                }
            }
        }
        joints.removeIf(j -> j.broken() || !entries.containsKey(j.b) || (j.a != 0 && !entries.containsKey(j.a)));
        for (Joint j : joints) { // ligados acordam juntos: um carro andando arrasta o reboque dormindo
            Entry b = entries.get(j.b);
            Entry a = j.a == 0 ? null : entries.get(j.a);
            boolean any = b.activity == Activity.ACTIVE || a != null && a.activity == Activity.ACTIVE;
            if (any) {
                if (b.activity == Activity.SLEEPING) {
                    wake(b);
                }
                if (a != null && a.activity == Activity.SLEEPING) {
                    wake(a);
                }
            }
            j.begin();
        }
        if (entries.values().stream().anyMatch(e -> e.activity == Activity.ACTIVE)) {
            double speed = 0.0;
            boolean several = entries.values().stream().filter(e -> e.activity == Activity.ACTIVE).count() > 1; // sozinho, nao ha a quem poupar
            for (Entry e : entries.values()) {
                if (e.activity == Activity.ACTIVE) {
                    double own = e.maxPointSpeed() + dt * e.pull();
                    speed = own <= speed || several && own * dt > MAX_MOTION && alone(e, dt) ? speed : own;
                }
            }
            int detections = (int) Math.clamp(Math.ceil(speed * dt / MAX_MOTION), 1, MAX_DETECTIONS);
            for (int i = 0; i < detections; i++) {
                advance(dt / detections);
            }
            if (++cachedFor >= CACHE_STEPS) {
                forgetTerrain();
            }
        }
        joints.forEach(j -> j.end(dt));
        for (Entry e : entries.values()) {
            if (e.activity == Activity.ACTIVE && !e.body.driven() && e.whole == null) {
                rest(e, dt);
            }
            e.body.clearForces();
        }
    }

    /** Nada no caminho dele neste passo, nem terreno nem outro corpo: um aviao no ar nao obriga os carros a passos menores. */
    private boolean alone(Entry e, double dt) {
        bounds(e, margin(e, dt) + 1.0);
        if (!terrain.isOpen(new GridPos(floor(e.min.x), floor(e.min.y), floor(e.min.z)), new GridPos(floor(e.max.x), floor(e.max.y), floor(e.max.z)))) {
            return false;
        }
        for (Entry other : entries.values()) {
            if (!other.sameBody(e)) {
                bounds(other, margin(other, dt));
                if (overlap(e, other)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean changed(Vector3dc now, Vector3dc then, double mass) {
        return now.distance(then) > FORCE_CHANGE * (then.length() + mass);
    }

    /** Uma deteccao e seus subpassos. */
    private void advance(double dt) {
        List<Entry> all = List.copyOf(entries.values());
        for (Entry e : all) {
            bounds(e, margin(e, dt));
            if (e.activity == Activity.ACTIVE && !e.body.driven() && touchesUnloaded(e)) {
                Entry inteiro = e.whole == null ? e : e.whole;
                inteiro.frozenMargin = margin(e, dt);
                freeze(inteiro);
            }
        }
        all.stream().filter(e -> e.whole != null).forEach(e -> e.activity = e.whole.activity);
        Map<Pair, List<Contact>> found = new LinkedHashMap<>();
        for (Entry e : all) {
            if (e.activity == Activity.ACTIVE && !e.body.driven()) {
                List<Contact> contacts = againstTerrain(e, margin(e, dt), dt);
                if (!contacts.isEmpty()) {
                    found.put(new Pair(0, e.id), contacts);
                }
            }
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                Entry a = all.get(i);
                Entry b = all.get(j);
                if (!a.sameBody(b) && (yields(a) || yields(b)) && (a.activity == Activity.ACTIVE || b.activity == Activity.ACTIVE) && overlap(a, b)) {
                    List<Contact> contacts = between(a, b, margin(a, dt) + margin(b, dt));
                    if (!contacts.isEmpty()) {
                        found.put(new Pair(a.id, b.id), contacts);
                        wakeByContact(a, b);
                        wakeByContact(b, a);
                    }
                }
            }
        }
        List<ContactSolver.Manifold> manifolds = new ArrayList<>();
        contactCount = 0;
        found.forEach((pair, contacts) -> {
            Entry a = pair.a == 0 ? null : entries.get(pair.a);
            Entry b = entries.get(pair.b);
            if (!(a != null && a.activity == Activity.ACTIVE && yields(a)) && !(b.activity == Activity.ACTIVE && yields(b))) {
                return; // nenhum dos dois pode se mexer com o contato
            }
            contactCount += contacts.size();
            boolean fixedA = a == null || a.activity != Activity.ACTIVE;
            boolean fixedB = b.activity != Activity.ACTIVE;
            if (fixedB) { // so B parado: inverte, para o movel ser sempre B
                contacts.forEach(c -> c.normal.negate());
                manifolds.add(new ContactSolver.Manifold(null, a.body, contacts));
            } else {
                manifolds.add(new ContactSolver.Manifold(fixedA ? null : a.body, b.body, contacts));
            }
            reuse(contacts, previous.get(pair));
        });
        List<RigidBody> moving = new ArrayList<>();
        for (Entry e : all) {
            if (e.activity == Activity.ACTIVE) {
                moving.add(e.body);
            }
        }
        solver.prepare(manifolds);
        List<ContactSolver.Link> links = new ArrayList<>();
        for (Joint j : joints) {
            Entry b = entries.get(j.b);
            Entry a = j.a == 0 ? null : entries.get(j.a);
            if (b == null || b.activity != Activity.ACTIVE && (a == null || a.activity != Activity.ACTIVE)) {
                continue;
            }
            links.add(new ContactSolver.Link(j, a == null ? null : a.body, b.body));
        }
        int substeps = (int) Math.ceil(dt / SUBSTEP_SECONDS - 1.0e-9);
        for (int i = 0; i < substeps; i++) {
            solver.substep(moving, manifolds, links, dt / substeps);
        }
        solver.bounce(manifolds);
        previous.clear();
        previous.putAll(found);
    }

    /** Falso para um corpo preso, que os contatos nao movem. */
    private static boolean yields(Entry e) {
        return !e.body.driven();
    }

    /** Aproveita os impulsos do passo anterior nos contatos que continuam: pilhas se acomodam sem tremer. */
    private static void reuse(List<Contact> now, List<Contact> before) {
        if (before == null) {
            return;
        }
        for (Contact c : now) {
            for (Contact old : before) {
                if (old.normalImpulse > 0.0 && old.normal.dot(c.normal) > 0.98 && old.point.distance(c.point) < SAME_POINT) {
                    c.normalImpulse = old.normalImpulse;
                    c.friction.set(old.friction).fma(-old.friction.dot(c.normal), c.normal);
                    old.normalImpulse = 0.0; // cada um so e aproveitado uma vez
                    break;
                }
            }
        }
    }

    /**
     * Acorda ja no contato antecipado, antes de se tocarem: tratado como parede fixa por um passo, o corpo parado
     * absorveria toda a batida.
     */
    private static void wakeByContact(Entry sleeper, Entry other) {
        if (sleeper.activity == Activity.SLEEPING && other.activity == Activity.ACTIVE
                && (other.body.driven() || other.maxPointSpeed() > 2.0 * SLEEP_SPEED)) {
            wake(sleeper);
        }
    }

    private void rest(Entry e, double dt) {
        if (e.maxPointSpeed() > SLEEP_SPEED) {
            e.stillFor = 0.0; // no topo de um salto ele fica parado por muito menos que o tempo de adormecer
            return;
        }
        e.stillFor += dt;
        if (e.stillFor >= SLEEP_AFTER_SECONDS) {
            e.activity = Activity.SLEEPING;
            stop(e);
            e.restForce.set(e.body.force());
            e.restTorque.set(e.body.torque());
        }
    }

    private void freeze(Entry e) {
        e.activity = Activity.FROZEN;
        stop(e);
    }

    private static void stop(Entry e) {
        e.body.setVelocity(new Vector3d());
        e.body.setAngularVelocity(new Vector3d());
    }

    // ---------- deteccao ----------

    private static double margin(Entry e, double dt) {
        if (e.activity != Activity.ACTIVE) {
            return BASE_MARGIN;
        }
        double fall = dt * e.pull();
        return BASE_MARGIN + dt * (e.maxPointSpeed() + fall);
    }

    /** Caixa alinhada ao mundo que contem o corpo girado. */
    private void bounds(Entry e, double margin) {
        GridBox g = e.shape.bounds();
        double hx = 0.5 * (g.max().x() + 1 - g.min().x());
        double hy = 0.5 * (g.max().y() + 1 - g.min().y());
        double hz = 0.5 * (g.max().z() + 1 - g.min().z());
        boxB.setAxes(e.body.orientation(), temp);
        double rx = hx * Math.abs(boxB.axes[0]) + hy * Math.abs(boxB.axes[3]) + hz * Math.abs(boxB.axes[6]) + margin;
        double ry = hx * Math.abs(boxB.axes[1]) + hy * Math.abs(boxB.axes[4]) + hz * Math.abs(boxB.axes[7]) + margin;
        double rz = hx * Math.abs(boxB.axes[2]) + hy * Math.abs(boxB.axes[5]) + hz * Math.abs(boxB.axes[8]) + margin;
        e.body.toWorld(temp.set(g.min().x() + hx, g.min().y() + hy, g.min().z() + hz), temp);
        e.min.set(temp.x - rx, temp.y - ry, temp.z - rz);
        e.max.set(temp.x + rx, temp.y + ry, temp.z + rz);
    }

    private static boolean overlap(Entry a, Entry b) {
        return a.min.x <= b.max.x && a.max.x >= b.min.x && a.min.y <= b.max.y && a.max.y >= b.min.y
                && a.min.z <= b.max.z && a.max.z >= b.min.z;
    }

    /** Basta conferir um ponto por secao de 16 blocos: chunks carregam inteiros. */
    private boolean touchesUnloaded(Entry e) {
        int y = floor(e.body.position().y());
        for (int x = floor(e.min.x) >> 4; x <= floor(e.max.x) >> 4; x++) {
            for (int z = floor(e.min.z) >> 4; z <= floor(e.max.z) >> 4; z++) {
                int px = Math.clamp(x << 4, floor(e.min.x), floor(e.max.x));
                int pz = Math.clamp(z << 4, floor(e.min.z), floor(e.max.z));
                if (!terrain.isLoaded(new GridPos(px, y, pz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private CellShape terrainShape(GridPos p) {
        CellShape s = shapeCache.get(p);
        if (s == null) {
            if (!terrain.isLoaded(p)) {
                return CellShape.FULL; // sem guardar: pode carregar a qualquer momento
            }
            s = terrain.shape(p);
            shapeCache.put(p, s);
        }
        return s;
    }

    private Collider[] terrainAt(GridPos p) {
        Collider[] c = terrainCache.get(p);
        if (c == null) {
            c = Colliders.of(p, this::terrainShape);
            terrainCache.put(p, c);
        }
        return c;
    }

    private void place(OrientedBox box, Collider c, RigidBody body) {
        body.toWorld(temp.set(c.x(), c.y(), c.z()), temp);
        box.cx = temp.x;
        box.cy = temp.y;
        box.cz = temp.z;
        dimensions(box, c);
    }

    private static void dimensions(OrientedBox box, Collider c) {
        box.half[0] = c.hx();
        box.half[1] = c.hy();
        box.half[2] = c.hz();
        box.faces = c.faces();
        box.surface = c.surface();
    }

    private List<Contact> againstTerrain(Entry e, double margin, double dt) {
        List<Contact> out = new ArrayList<>();
        // um bloco a mais que a caixa do corpo: a forma de cada bloco do terreno depende dos vizinhos
        GridPos low = new GridPos(floor(e.min.x) - 1, floor(e.min.y) - 1, floor(e.min.z) - 1);
        GridPos high = new GridPos(floor(e.max.x) + 1, floor(e.max.y) + 1, floor(e.max.z) + 1);
        if (terrain.isOpen(low, high)) {
            return out;
        }
        window.move(low.x(), low.y(), low.z(), high.x(), high.y(), high.z());
        boxB.setAxes(e.body.orientation(), temp);
        boxA.setAxes(IDENTITY, temp);
        for (Collider c : e.shape.colliders()) {
            place(boxB, c, e.body);
            double rx = boxB.extent(1, 0, 0) + margin;
            double ry = boxB.extent(0, 1, 0) + margin;
            double rz = boxB.extent(0, 0, 1) + margin;
            for (int x = floor(boxB.cx - rx); x <= floor(boxB.cx + rx); x++) {
                for (int y = floor(boxB.cy - ry); y <= floor(boxB.cy + ry); y++) {
                    for (int z = floor(boxB.cz - rz); z <= floor(boxB.cz + rz); z++) {
                        for (Collider t : window.at(x, y, z)) {
                            boxA.cx = t.x();
                            boxA.cy = t.y();
                            boxA.cz = t.z();
                            dimensions(boxA, t);
                            boxes.collide(boxA, boxB, margin, out);
                        }
                    }
                }
            }
        }
        // depressa, a folga alcanca o chao por baixo de um carro que so passa por cima dele: fica o que pode mesmo encostar neste passo
        double fall = dt * e.pull();
        Vector3d v = new Vector3d();
        out.removeIf(c -> c.separation > BASE_MARGIN + dt * (fall + Math.max(0.0, -e.body.velocityAt(c.point, v).dot(c.normal))));
        return ContactReducer.reduce(out);
    }

    private List<Contact> between(Entry a, Entry b, double margin) {
        return ContactReducer.reduce(touching(a, b, margin));
    }

    private List<Contact> touching(Entry a, Entry b, double margin) {
        List<Contact> out = new ArrayList<>();
        boolean swap = a.shape.colliderCount() < b.shape.colliderCount();
        Entry big = swap ? b : a;
        Entry small = swap ? a : b;
        OrientedBox boxBig = swap ? boxB : boxA;
        OrientedBox boxSmall = swap ? boxA : boxB;
        boxBig.setAxes(big.body.orientation(), temp);
        boxSmall.setAxes(small.body.orientation(), temp);
        Vector3d local = new Vector3d();
        for (Collider c : small.shape.colliders()) {
            place(boxSmall, c, small.body);
            if (boxSmall.cx + 1 < big.min.x || boxSmall.cx - 1 > big.max.x || boxSmall.cy + 1 < big.min.y || boxSmall.cy - 1 > big.max.y
                    || boxSmall.cz + 1 < big.min.z || boxSmall.cz - 1 > big.max.z) {
                continue;
            }
            big.body.toLocal(local.set(boxSmall.cx, boxSmall.cy, boxSmall.cz), local);
            double rx = boxSmall.extent(boxBig.axes[0], boxBig.axes[1], boxBig.axes[2]) + margin;
            double ry = boxSmall.extent(boxBig.axes[3], boxBig.axes[4], boxBig.axes[5]) + margin;
            double rz = boxSmall.extent(boxBig.axes[6], boxBig.axes[7], boxBig.axes[8]) + margin;
            for (int x = floor(local.x - rx); x <= floor(local.x + rx); x++) {
                for (int y = floor(local.y - ry); y <= floor(local.y + ry); y++) {
                    for (int z = floor(local.z - rz); z <= floor(local.z + rz); z++) {
                        for (Collider t : big.shape.at(new GridPos(x, y, z))) {
                            place(boxBig, t, big.body);
                            boxes.collide(boxA, boxB, margin, out);
                        }
                    }
                }
            }
        }
        return out;
    }

    private static final org.joml.Quaterniondc IDENTITY = new org.joml.Quaterniond();

    static int floor(double v) {
        return (int) Math.floor(v);
    }

    private Entry require(int id) {
        Entry e = entries.get(id);
        if (e == null) {
            throw new IllegalArgumentException("Corpo inexistente: " + id);
        }
        return e;
    }
}
