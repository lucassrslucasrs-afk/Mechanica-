package com.mechanica.showcase;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.Seat;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

/** Um dos dois jogos: faz a parte dele em cada etapa com teclas e mouse, fotografa e mede os trancos do que aparece na tela. */
final class DuoClient {
    /** Olhar para a pedra de baixo (graus). */
    private static final float LOW = 32.0F;
    private static final String SERVER = "localhost:25565";

    /** Maior mudanca de um tick para o outro e a media, de algo que deveria ficar no lugar. */
    private static final class Shake {
        private Vector3d last;
        private double sum;
        private double most;
        private int n;
        private int when;

        void add(Vector3d now, int tick) {
            if (last != null) {
                double d = now.distance(last);
                when = d > most ? tick : when;
                sum += d;
                most = Math.max(most, d);
                n++;
            }
            last = now;
        }

        @Override
        public String toString() {
            return n == 0 ? "-" : String.format("media %.1f cm, maior %.1f cm no tick %d", 100.0 * sum / n, 100.0 * most, when);
        }
    }

    private final String name;
    private final Map<String, Shake> shakes = new TreeMap<>();
    private final Map<String, Vector3d> before = new HashMap<>();
    private volatile String step = "espera";
    private int tick;
    private int shot;
    private long cutout;
    private long drawing;
    private int frames;
    private long since;

    DuoClient(String name) {
        this.name = name;
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onStage);
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent e) -> e.setDistance(7.0F));
    }

    private boolean ana() {
        return name.equals(DuoServer.ANA);
    }

    /** Tempo gasto desenhando entidades. */
    private void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            cutout = System.nanoTime();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            drawing += System.nanoTime() - cutout;
            frames++;
        }
    }

    private void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        String now = read();
        if (!now.equals(step)) {
            finish();
            step = now;
            tick = 0;
            shot = 0;
            shakes.clear();
            before.clear();
            frames = 0;
            drawing = 0L;
            since = System.nanoTime();
            if (step.equals("muitos_100")) {
                Thread main = Thread.currentThread();
                Thread watcher = new Thread(() -> profile(main), "perfil");
                watcher.setDaemon(true);
                watcher.start();
            }
            keys(game, 0, 0, false);
            game.options.keyUse.setDown(false);
        }
        tick++;
        if (step.equals("fim")) {
            game.stop();
            return;
        }
        if (game.player == null || game.level == null) {
            if (step.equals("volta") && ana() && tick == 40) {
                ConnectScreen.startConnecting(new TitleScreen(), game, ServerAddress.parseString(SERVER), new ServerData("duo", SERVER, ServerData.Type.OTHER), false, null);
            }
            return;
        }
        if (game.screen != null && !step.equals("espera") && !step.equals("receitas")) {
            game.setScreen(null);
        }
        act(game);
        if (game.level != null) { // pode ter acabado de sair
            watch(game);
        }
    }

    private static String read() {
        try {
            String s = Files.readString(DuoServer.STEP);
            return s.isEmpty() ? "espera" : s;
        } catch (IOException e) {
            return "espera";
        }
    }

    private static void keys(Minecraft game, int forward, int side, boolean brake) {
        game.options.keyUp.setDown(forward > 0);
        game.options.keyDown.setDown(forward < 0);
        game.options.keyRight.setDown(side > 0);
        game.options.keyLeft.setDown(side < 0);
        game.options.keyJump.setDown(brake);
    }

    private void photo(Minecraft game, String what) {
        Showcase.save(game, what + "_" + name + String.format("_%02d", shot++));
    }

    private void act(Minecraft game) {
        boolean riding = game.player.getVehicle() instanceof StructureEntity;
        switch (step) {
            case "ocupado" -> {
                if (!ana()) {
                    sit(game, true);
                }
            }
            case "so_a_dona", "aberto" -> {
                if (!ana()) {
                    sit(game, true);
                    if (tick == 40) {
                        photo(game, step);
                    }
                }
            }
            case "receitas" -> {
                if (ModList.get().isLoaded("jei") && tick % 40 == 5 && tick < 120) {
                    DuoRecipes.show(tick / 40);
                } else if (tick % 40 == 35 && tick < 120) {
                    photo(game, step);
                }
            }
            case "senta" -> {
                if (!ana()) {
                    sit(game, false);
                }
                if (tick == 60) {
                    photo(game, step);
                }
            }
            case "dirige", "dirige_ruim" -> {
                game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (ana()) {
                    if (tick == 1 && step.equals("dirige")) { // no segundo trecho o motor ja esta ligado
                        KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_R, 0));
                    }
                    keys(game, 1, tick > 60 && tick < 120 ? 1 : 0, false);
                }
                if (tick > 80 && tick % 4 == 0) {
                    photo(game, step);
                }
            }
            case "para", "para_ruim", "em_cima_para" -> {
                if (ana()) {
                    keys(game, 0, 0, true);
                }
            }
            case "sai" -> {
                if (ana()) {
                    keys(game, 1, 0, false);
                    if (tick == 60) {
                        game.level.disconnect();
                        game.disconnect(new GenericMessageScreen(Component.literal("Saindo")));
                        game.setScreen(new TitleScreen());
                    }
                }
            }
            case "volta" -> {
                if (tick == 400) {
                    photo(game, step);
                }
                if (!ana() && tick == 420 && riding) {
                    game.options.keyShift.setDown(true);
                } else if (!ana() && tick == 430) {
                    game.options.keyShift.setDown(false);
                }
            }
            case "braco" -> {
                game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (ana()) {
                    if (tick == 1) {
                        KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_R, 0));
                    }
                    KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_UP), tick > 50 && tick < 90);
                }
                if (tick % 30 == 25) {
                    photo(game, step);
                }
            }
            case "braco_para" -> {
                KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_UP), false);
                StructureEntity machine = nearest(game);
                if (tick == 60 && machine != null && machine.replica().limbs() != null) {
                    Limbs limbs = machine.replica().limbs();
                    double[] seen = new double[limbs.joints().size()];
                    for (int j = 0; j < seen.length; j++) {
                        seen[j] = limbs.angle(j);
                    }
                    LogUtils.getLogger().info("[duo] {} viu as juntas: {}", name, java.util.Arrays.toString(seen));
                    photo(game, step);
                }
            }
            case "pedra" -> game.options.setCameraType(CameraType.FIRST_PERSON);
            case "pedra_uma", "pedra_duas" -> {
                boolean holds = ana() || step.equals("pedra_duas");
                if (holds && (tick == 2 || tick == 1)) {
                    game.player.setXRot(LOW);
                } else if (holds && tick == 5) {
                    KeyMapping.click(game.options.keyUse.getKey());
                    game.options.keyUse.setDown(true);
                } else if (holds && tick > 25 && tick < 70) {
                    game.options.keyUse.setDown(true);
                    game.player.setXRot(Math.max(-10.0F, LOW - (tick - 25)));
                } else if (holds) {
                    game.options.keyUse.setDown(true);
                }
                if (step.equals("pedra_duas") && tick % 4 == 0) {
                    photo(game, step);
                }
            }
            case "em_cima" -> {
                game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (ana()) {
                    if (tick == 1) {
                        KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_R, 0));
                    }
                    keys(game, 1, 0, false);
                }
                if (tick > 60 && tick % 4 == 0) {
                    photo(game, step);
                }
            }
            case "nave_sobe", "nave_anda", "nave_auto" -> {
                game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (ana()) {
                    if (tick == 1 && !step.equals("nave_anda")) {
                        KeyMapping.click(InputConstants.getKey(step.equals("nave_sobe") ? GLFW.GLFW_KEY_R : GLFW.GLFW_KEY_O, 0));
                    }
                    keys(game, step.equals("nave_anda") ? 1 : 0, 0, step.equals("nave_sobe") && tick > 50 && tick < 110);
                }
                if (tick % 60 == 50) {
                    photo(game, step);
                }
            }
            default -> {
                if (step.startsWith("muitos") || step.equals("vazio")) {
                    game.options.setCameraType(CameraType.FIRST_PERSON);
                    if (tick == 120) {
                        photo(game, step);
                    }
                }
            }
        }
    }

    /** Olha para o assento e clica, como quem joga. */
    private void sit(Minecraft game, boolean pilot) {
        StructureEntity car = nearest(game);
        if (car == null || car.cabin().seats().size() < 2 || game.player.isPassenger()) {
            return;
        }
        int seat = pilot ? car.cabin().pilot() : 1 - car.cabin().pilot();
        Seat s = car.cabin().seats().get(seat);
        Vector3d to = car.replica().current().toWorld(new Vector3d(s.pos().x() + 0.5, s.pos().y() + 0.4, s.pos().z() + 0.5), new Vector3d())
                .sub(game.player.getX(), game.player.getEyeY(), game.player.getZ());
        game.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        game.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
        if (tick == 20) {
            KeyMapping.click(game.options.keyUse.getKey());
        }
    }

    private static StructureEntity nearest(Minecraft game) {
        StructureEntity best = null;
        for (var e : game.level.entitiesForRendering()) {
            if (e instanceof StructureEntity s && s.replica() != null && (best == null || s.distanceToSqr(game.player) < best.distanceToSqr(game.player))) {
                best = s;
            }
        }
        return best;
    }

    /** O veiculo deveria andar liso; quem esta nele deveria ficar parado em relacao a ele. */
    private void watch(Minecraft game) {
        StructureEntity car = nearest(game);
        if (car == null || tick < 10) {
            return;
        }
        Vector3d at = new Vector3d(car.replica().current().position());
        Vector3d was = before.put("carro", at);
        if (was != null) {
            shakes.computeIfAbsent("mudanca de passo do veiculo", k -> new Shake()).add(new Vector3d(at).sub(was), tick);
        }
        for (Player p : game.level.players()) {
            if (p.distanceToSqr(car) < 64.0) {
                if (step.startsWith("em_cima") && tick % 25 == 0) {
                    LogUtils.getLogger().info("[duo] {} viu {} no tick {}: {} em {}", name, step, tick, p.getScoreboardName(), car.replica().current().toLocal(new Vector3d(p.getX(), p.getY(), p.getZ()), new Vector3d()));
                }
                shakes.computeIfAbsent((p == game.player ? "eu" : p.getScoreboardName()) + " em relacao ao veiculo", k -> new Shake())
                        .add(car.replica().current().toLocal(new Vector3d(p.getX(), p.getY(), p.getZ()), new Vector3d()), tick);
            }
        }
    }

    /** Onde o tempo de desenho vai: olha a pilha da thread do jogo muitas vezes por segundo. */
    private void profile(Thread game) {
        Map<String, Integer> ours = new HashMap<>();
        Map<String, Integer> tops = new HashMap<>();
        int n = 0;
        int vehicles = 0;
        while (step.equals("muitos_100")) {
            StackTraceElement[] stack = game.getStackTrace();
            boolean entities = false;
            boolean vehicle = false;
            String first = null;
            for (StackTraceElement e : stack) {
                if (first == null && e.getClassName().startsWith("com.mechanica.") && !e.getClassName().contains("showcase")) {
                    first = e.getClassName().replaceAll(".*\\.", "") + "." + e.getMethodName() + ":" + e.getLineNumber();
                }
                entities |= e.getMethodName().equals("renderLevel");
                vehicle |= e.getClassName().endsWith("StructureEntityRenderer") && e.getMethodName().equals("render");
            }
            if (entities && stack.length > 0) {
                n++;
                vehicles += vehicle ? 1 : 0;
                tops.merge(stack[0].getClassName().replaceAll(".*\\.", "") + "." + stack[0].getMethodName(), 1, Integer::sum);
                ours.merge(first == null ? "jogo" : first, 1, Integer::sum);
            }
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                return;
            }
        }
        LogUtils.getLogger().info("[duo] {} preparar os veiculos: {}% do tempo de desenho", name, Math.round(100.0 * vehicles / Math.max(1, n)));
        for (Map<String, Integer> m : List.of(ours, tops)) {
            LogUtils.getLogger().info("[duo] {} perfil de {} amostras: {}", name, n, m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(14).map(Object::toString).toList());
        }
    }

    private void finish() {
        double seconds = (System.nanoTime() - since) / 1.0e9;
        LogUtils.getLogger().info("[duo] {} viu {}: {} / {} quadros por segundo, {} ms por quadro em entidades", name, step, shakes, String.format("%.0f", frames / seconds),
                String.format("%.2f", frames == 0 ? 0.0 : drawing / 1.0e6 / frames));
    }
}
