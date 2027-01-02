package com.mechanica.multiplayer;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.config.MachineAccess;
import com.mechanica.physics.body.BodyState;
import com.mechanica.storage.transport.Belt;
import com.mechanica.storage.transport.BeltSync;
import com.mechanica.structures.sync.PoseInterpolator;
import com.mechanica.structures.sync.PoseSender;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Um servidor e varios clientes: todos precisam ver a mesma coisa. */
class MultiplayerTest {
    private static final double TICK_SECONDS = 0.05;
    private static final Path SOURCES = Path.of("src/main/java/com/mechanica");

    // ---------- esteiras ----------

    private record Snapshot(List<Integer> items, List<Double> positions, double speed) {
        static Snapshot of(Belt<Integer> belt, double speed) {
            return new Snapshot(belt.parcels().stream().map(Belt.Parcel::item).toList(), belt.parcels().stream().map(Belt.Parcel::position).toList(), speed);
        }
    }

    /** Um jogador: move sozinho e se corrige com o que chega, com atraso de rede. */
    private static final class Viewer {
        final Belt<Integer> belt = new Belt<>();
        final TreeMap<Long, List<Snapshot>> arriving = new TreeMap<>();
        final int delay;
        double speed;
        long ticks;

        Viewer(int delay) {
            this.delay = delay;
        }

        void send(long now, Snapshot s) {
            arriving.computeIfAbsent(now + delay, k -> new ArrayList<>()).add(s);
        }

        void tick(long now) {
            belt.advance(speed * TICK_SECONDS, ++ticks, (item, over) -> item);
            while (!arriving.isEmpty() && arriving.firstKey() <= now) {
                for (Snapshot s : arriving.pollFirstEntry().getValue()) {
                    belt.clear();
                    for (int i = 0; i < s.items.size(); i++) {
                        belt.restore(s.items.get(i), s.positions.get(i));
                    }
                    speed = s.speed;
                }
            }
        }

        List<Integer> items() {
            return Snapshot.of(belt, speed).items();
        }
    }

    /**
     * Velocidade variando, pacotes entrando, saindo e trancando na ponta; um jogador entra no meio. Sempre que o servidor
     * fica quieto pelo tempo da rede, todos mostram os mesmos itens, quase no mesmo lugar.
     */
    @Test
    void everyPlayerSeesTheSameBelt() {
        Random random = new Random(56);
        for (int round = 0; round < 50; round++) {
            Belt<Integer> server = new Belt<>();
            BeltSync sync = new BeltSync();
            List<Viewer> viewers = new ArrayList<>(List.of(new Viewer(0), new Viewer(3)));
            int next = 0;
            long quietSince = 0;
            boolean[] open = {true};
            int compared = 0;
            for (long now = 1; now <= 3000; now++) {
                double speed = Math.max(0.0, 1.0 + Math.sin(now / 200.0) * 1.2);
                if (random.nextInt(100) == 0) {
                    open[0] = !open[0];
                }
                boolean moved = !server.isEmpty() && server.advance(speed * TICK_SECONDS, now, (item, over) -> open[0] ? null : item);
                if (random.nextInt(15) == 0 && server.enter(next, 0.0, 0.0, now)) {
                    next++;
                    moved = true;
                }
                if (moved) {
                    sync.contentsChanged();
                    quietSince = now;
                }
                if (now == 1500) { // entrou agora: recebe o estado ao carregar o chunk
                    Viewer late = new Viewer(1);
                    late.send(now, Snapshot.of(server, sync.shownSpeed()));
                    viewers.add(late);
                    quietSince = now;
                }
                if (sync.due(now, speed, server.isEmpty())) {
                    for (Viewer v : viewers) {
                        v.send(now, Snapshot.of(server, speed));
                    }
                }
                for (Viewer v : viewers) {
                    v.tick(now);
                    if (now - quietSince > BeltSync.INTERVAL_TICKS + v.delay) {
                        Snapshot truth = Snapshot.of(server, speed);
                        assertEquals(truth.items(), v.items(), "tick " + now);
                        List<Double> seen = Snapshot.of(v.belt, speed).positions();
                        for (int i = 0; i < seen.size(); i++) {
                            // o atraso da rede mais o erro de velocidade tolerado
                            assertEquals(truth.positions().get(i), seen.get(i), 2.2 * TICK_SECONDS * (v.delay + 1) + 0.06, "tick " + now);
                        }
                        compared++;
                    }
                }
            }
            assertTrue(compared > 1000, "" + compared);
        }
    }

    /** Uma esteira parada ou vazia nao gasta rede. */
    @Test
    void idleBeltsAreSilent() {
        BeltSync sync = new BeltSync();
        sync.contentsChanged();
        int sent = 0;
        for (long t = 1; t <= 2000; t++) {
            sent += sync.due(t, 1.0 + 0.01 * Math.sin(t), false) ? 1 : 0;
        }
        assertEquals(1, sent);
        for (long t = 1; t <= 2000; t++) {
            assertFalse(sync.due(t, 2.0 * Math.random(), true));
        }
    }

    // ---------- estruturas ----------

    private static BodyState flight(long tick) {
        double t = Math.min(tick, 400) * TICK_SECONDS; // pousa e para
        boolean moving = tick < 400;
        return new BodyState(new Vector3d(4 * t, 80 + 3 * Math.sin(t), 2 * t), new Quaterniond().fromAxisAngleRad(0, 1, 0, 0.3 * t),
                moving ? new Vector3d(4, 3 * Math.cos(t), 2) : new Vector3d(), moving ? new Vector3d(0, 0.3, 0) : new Vector3d());
    }

    /** Tres jogadores com redes diferentes, um deles chegando no meio do voo: no fim, a mesma pose, exata. */
    @Test
    void everyPlayerEndsWithTheSamePose() {
        PoseSender sender = new PoseSender();
        int[] delays = {0, 4, 12};
        int[] jitter = {0, 3, 6};
        List<PoseInterpolator> viewers = List.of(new PoseInterpolator(), new PoseInterpolator(), new PoseInterpolator());
        List<TreeMap<Long, Map<Long, BodyState>>> network = List.of(new TreeMap<>(), new TreeMap<>(), new TreeMap<>());
        Random random = new Random(3);
        BodyState[] shown = new BodyState[3];
        for (long now = 0; now < 600; now++) {
            BodyState truth = flight(now);
            boolean send = sender.shouldSend(now, truth);
            for (int i = 0; i < 3; i++) {
                boolean joined = i < 2 || now >= 200;
                if (joined && (send || i == 2 && now == 200)) {
                    network.get(i).computeIfAbsent(now + delays[i] + (jitter[i] == 0 ? 0 : random.nextInt(jitter[i])), k -> new TreeMap<>()).put(now, truth);
                }
                while (!network.get(i).isEmpty() && network.get(i).firstKey() <= now) {
                    network.get(i).pollFirstEntry().getValue().forEach(viewers.get(i)::add);
                }
                if (viewers.get(i).ready()) {
                    shown[i] = viewers.get(i).tick();
                }
            }
            if (now > 260 && now < 400) { // voando: ninguem se afasta mais do que a rede explica
                for (int i = 0; i < 3; i++) {
                    double lag = (delays[i] + jitter[i] + 6) * TICK_SECONDS;
                    assertTrue(shown[i].position().distance(truth.position()) < 6.0 * lag, i + " em " + now);
                }
            }
        }
        for (BodyState s : shown) {
            assertEquals(0.0, s.position().distance(flight(599).position()), 1e-9);
            assertEquals(1.0, Math.abs(s.orientation().dot(flight(599).orientation())), 1e-9);
        }
    }

    // ---------- permissoes ----------

    @Test
    void accessRules() {
        for (MachineAccess mode : MachineAccess.values()) {
            assertTrue(mode.allows(true, true, false, false)); // o dono
            assertTrue(mode.allows(true, false, false, true)); // administrador
            assertTrue(mode.allows(false, false, false, false)); // sem dono
        }
        assertTrue(MachineAccess.OPEN.allows(true, false, false, false));
        assertFalse(MachineAccess.TEAM.allows(true, false, false, false));
        assertTrue(MachineAccess.TEAM.allows(true, false, true, false));
        assertFalse(MachineAccess.OWNER.allows(true, false, true, false));
    }

    // ---------- arquitetura ----------

    private static Map<String, String> sources() throws IOException {
        Map<String, String> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                out.put(SOURCES.relativize(p).toString().replace('\\', '/'), Files.readString(p));
            }
        }
        return out;
    }

    /** Um servidor dedicado nao tem as classes do cliente: citar uma delas o derruba ao iniciar. */
    @Test
    void theServerNeverLoadsClientClasses() throws IOException {
        sources().forEach((name, text) -> {
            if (!name.startsWith("client/") && !name.startsWith("mixin/client/")) {
                text.lines().filter(line -> line.startsWith("import ")).forEach(line -> {
                    for (String forbidden : List.of("minecraft.client.", "mechanica.client.", "neoforge.client.", ".blaze3d.", ".lwjgl.")) {
                        assertFalse(line.contains(forbidden), name + ": " + line);
                    }
                });
            }
        });
    }

    /** O cliente so manda pedidos: nada do que ele envia e um estado de maquina ou de estrutura. */
    @Test
    void clientsOnlySendRequests() throws IOException {
        List<String> sent = new ArrayList<>();
        sources().forEach((name, text) -> {
            for (int at = text.indexOf(".playToServer("); at >= 0; at = text.indexOf(".playToServer(", at + 1)) {
                sent.add(name.substring(name.lastIndexOf('/') + 1) + ":" + text.substring(at + ".playToServer(".length(), text.indexOf(".TYPE", at)));
            }
        });
        // um pacote novo do cliente precisa ser revisto e acrescentado aqui
        // o painel industrial manda pedidos e ordens de liga, desliga e regulagem: o servidor confere alcance, dono e limites
        // a exoarmadura manda so "troca o perfil" e "liga a visao noturna": o servidor confere o peitoral vestido
        // a mochila manda so o comando da propulsao (armada, subir, direcao de -1 a 1): o servidor decide o empuxo com os recursos
        // dele e so zera a contagem de voo enquanto o empuxo sai de verdade; e as ordens das teclas e da Central, por numero, que o
        // servidor confere na mochila vestida
        // a central de baterias manda pedidos e o modo e a reserva: o servidor confere alcance, dono e limites
        assertEquals(List.of("MonitorNetwork.java:Request", "BackpackNetwork.java:Input", "BackpackNetwork.java:Command", "BatteryBankNetwork.java:Request", "BatteryBankNetwork.java:Order", "ExoNetwork.java:Command", "IndustrialPanelNetwork.java:Request", "IndustrialPanelNetwork.java:Order", "ProductionNetwork.java:Request", "GlueNetwork.java:CorePayload", "RiderNetwork.java:StandPayload", "StructureNetwork.java:HandPayload", "StructureNetwork.java:DockPayload", "StructureNetwork.java:SitPayload", "StructureNetwork.java:FuelPayload", "StructureNetwork.java:KeysPayload", "WorkshopNetwork.java:Request", "DeliveryNetwork.java:Choice"), sent);
    }
}
