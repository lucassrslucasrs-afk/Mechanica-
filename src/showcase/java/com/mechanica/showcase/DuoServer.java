package com.mechanica.showcase;

import com.mechanica.config.MachineAccess;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.config.ServerConfig;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.world.access.AccessControl;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;

/**
 * Servidor dedicado de verdade com dois jogos ligados nele, Ana e Bia. Dita as etapas, escrevendo o nome da atual num arquivo que os dois
 * jogos leem, e anota o que o servidor ve.
 */
@Mod(value = "mechanica_showcase", dist = Dist.DEDICATED_SERVER)
public final class DuoServer {
    static final String ROLE = "mechanica.duo";
    static final Path STEP = Path.of(System.getProperty("mechanica.duo.step", "step"));
    static final String ANA = "Ana";
    static final String BIA = "Bia";
    private static final int GROUND = -60;
    private static final int CAR_Z = 0;
    private static final int RAFT_X = 20;
    private static final int STONE_X = -20;
    private static final int CRAFT_X = 60;
    private static final int MACHINE_X = 100;
    private static final int MACHINES_Z = 300;
    private static final int COLUMNS = 20;
    private static final int CROWD_X = -58;
    private static final int CROWD_Z = 40;
    private static final int SETTLE = 40;
    /** Espera pelos dois jogos (ticks). */
    private static final int PATIENCE = 12_000;

    /** @param crowd carros com piloto simulado nesta etapa, ou 0 */
    private record Step(String name, int ticks, int crowd, boolean machines) {
        Step(String name, int ticks) {
            this(name, ticks, 0, false);
        }

        Step(String name, int ticks, int crowd) {
            this(name, ticks, crowd, false);
        }
    }

    private static final List<Step> STEPS = List.of(new Step("monta", 160), new Step("ocupado", 60), new Step("senta", 80), new Step("dirige", 180), new Step("para", 80),
            new Step("rede_ruim", 60), new Step("dirige_ruim", 180), new Step("para_ruim", 80), new Step("rede_boa", 60), new Step("sai", 200), new Step("volta", 500), new Step("so_a_dona", 60), new Step("aberto", 80),
            new Step("pedra", 100), new Step("pedra_uma", 80), new Step("pedra_duas", 120), new Step("sobe", 100), new Step("em_cima", 160), new Step("em_cima_para", 60),
            new Step("nave", 120), new Step("nave_sobe", 180), new Step("nave_anda", 160), new Step("nave_auto", 700), new Step("maquina", 120), new Step("braco", 120), new Step("braco_para", 80),
            new Step("vazio", 100), new Step("muitos_10", 160, 10), new Step("muitos_25", 160, 25), new Step("muitos_50", 160, 50), new Step("muitos_100", 200, 100),
            new Step("muitos_parados", 200, -1), new Step("maquinas_20", 220, 20, true), new Step("maquinas_paradas", 200, -1, true), new Step("receitas", 160), new Step("fim", 60));

    private final List<ServerPlayer> crowd = new ArrayList<>();
    /** Escavadeiras de esteira com piloto simulado. */
    private final List<ServerPlayer> machines = new ArrayList<>();
    private int waited;
    private int step = -1;
    private int tick;
    private boolean closed;
    private long stepsBefore;
    private volatile boolean watching;

    public DuoServer() {
        if (System.getProperty(ROLE) != null) {
            say("espera");
            NeoForge.EVENT_BUS.addListener(this::onTick);
        }
    }

    private static void say(String name) {
        try {
            Files.createDirectories(STEP.toAbsolutePath().getParent());
            Files.writeString(STEP, name);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ServerPlayer person(ServerLevel level, String name) {
        return level.getServer().getPlayerList().getPlayerByName(name);
    }

    private void onTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        ServerPlayer ana = person(level, ANA);
        ServerPlayer bia = person(level, BIA);
        if (closed) {
            return;
        }
        if (step > 0 && ana == null && !List.of("sai", "volta", "fim").contains(STEPS.get(step).name())) {
            LogUtils.getLogger().error("[duo] Ana nao voltou");
            close(event);
            return;
        }
        if (step < 0) {
            if (++waited > PATIENCE) {
                LogUtils.getLogger().error("[duo] so chegaram: {}", (Object) event.getServer().getPlayerNames());
                close(event);
            } else if (ana != null && bia != null && ana.tickCount > 100 && bia.tickCount > 100) {
                step = 0;
                tick = 0;
                say(STEPS.get(0).name());
            }
            return;
        }
        Step s = STEPS.get(step);
        tick++;
        if (tick == 80 && s.crowd() > 0) {
            stepsBefore = StructureManager.get(level).steps();
            watching = true;
            Thread main = Thread.currentThread();
            Thread watcher = new Thread(() -> profile(s.name(), main), "perfil");
            watcher.setDaemon(true);
            watcher.start();
        }
        if (tick == 1) {
            begin(s.name(), level, ana, bia);
        }
        if (s.crowd() > 0 && tick == 2) {
            gather(level, s.crowd(), s.machines());
        }
        List<ServerPlayer> driven = s.machines() ? machines : crowd;
        if (!driven.isEmpty()) {
            drive(level, driven, s.crowd() < 0);
        }
        if ((s.name().equals("maquina") || s.name().startsWith("braco")) && tick % 20 == 0) {
            StructureManager.get(level).records().keySet().forEach(id -> {
                double[] bends = StructureManager.get(level).bends(id);
                if (bends.length > 0) {
                    LogUtils.getLogger().info("[duo]   {} tick {}: juntas {} / painel {}", s.name(), tick, Arrays.toString(bends), StructureManager.get(level).panel(id));
                }
            });
        }
        if (tick == 30 && s.name().equals("maquina")) {
            click(level, ana, new BlockPos(MACHINE_X, GROUND + 2, CAR_Z));
        }
        if (tick == 90 && s.name().equals("monta")) {
            click(level, ana, new BlockPos(0, GROUND + 2, CAR_Z));
        } else if (tick == 30 && s.name().equals("pedra")) {
            click(level, bia, new BlockPos(STONE_X, GROUND + 2, CAR_Z));
        } else if (tick == 30 && s.name().equals("sobe")) {
            click(level, ana, new BlockPos(RAFT_X, GROUND + 2, CAR_Z));
        } else if (tick == 30 && s.name().equals("nave")) {
            click(level, ana, new BlockPos(CRAFT_X, GROUND + 3, CAR_Z - 2));
        } else if (tick == 60 && s.name().equals("nave") && ana.getVehicle() instanceof StructureEntity craft) {
            int free = 1 - craft.cabin().pilot();
            Vector3d seat = craft.cabin().seatPoint(free, craft.replica().current());
            bia.connection.teleport(seat.x, seat.y, seat.z, 0.0F, 10.0F);
            LogUtils.getLogger().info("[duo] Bia no banco da nave: {}", craft.sit(bia, free));
        } else if (tick == 70 && s.name().equals("sobe")) {
            bia.connection.teleport(RAFT_X + 0.5, GROUND + 4.0, CAR_Z - 2.0, 0.0F, 10.0F);
        }
        if (tick >= s.ticks()) {
            if (watching) {
                LogUtils.getLogger().info("[duo]   a fisica andou {} de {} ticks", StructureManager.get(level).steps() - stepsBefore, tick - 80);
                watching = false;
            }
            end(s, level, ana, bia);
            if (++step >= STEPS.size()) {
                close(event);
                return;
            }
            tick = 0;
            say(STEPS.get(step).name());
        }
    }

    /** Onde o servidor gasta o tempo dos veiculos. */
    private void profile(String name, Thread server) {
        Map<String, Integer> inner = new HashMap<>();
        Map<String, Integer> outer = new HashMap<>();
        int n = 0;
        while (watching) {
            StackTraceElement[] stack = server.getStackTrace();
            for (int i = 0; i < stack.length; i++) {
                if (stack[i].getClassName().endsWith("StructureManager") && stack[i].getMethodName().equals("tick")) {
                    n++;
                    outer.merge("linha " + stack[i].getLineNumber() + (i > 0 ? " " + name(stack[i - 1]) : ""), 1, Integer::sum);
                    for (StackTraceElement e : stack) {
                        if (e.getClassName().startsWith("com.mechanica.")) {
                            inner.merge(name(e), 1, Integer::sum);
                            break;
                        }
                    }
                    break;
                }
            }
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                return;
            }
        }
        for (Map<String, Integer> m : List.of(outer, inner)) {
            LogUtils.getLogger().info("[duo] servidor, {}, {} amostras: {}", name, n, m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(12).map(Object::toString).toList());
        }
    }

    private static String name(StackTraceElement e) {
        return e.getClassName().replaceAll(".*\\.", "") + "." + e.getMethodName() + ":" + e.getLineNumber();
    }

    private void close(ServerTickEvent.Post event) {
        closed = true;
        say("fim");
        event.getServer().halt(false);
    }

    private static void begin(String step, ServerLevel level, ServerPlayer ana, ServerPlayer bia) {
        switch (step) {
            case "monta" -> {
                level.setDayTime(5000L);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
                for (ServerPlayer p : List.of(ana, bia)) {
                    p.setGameMode(GameType.CREATIVE);
                    p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                // um banco de carona atras do piloto
                Garage.Yard car = new Garage.Yard(level, ana, 0, CAR_Z);
                Garage.car(car);
                car.put(ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 2, 0, 2);
                AccessControl.claim(level, car.at(0, 0, 2), ana); // o painel de comando e dela
                ana.connection.teleport(0.5, GROUND, CAR_Z + 3.5, 180.0F, 0.0F);
                bia.connection.teleport(3.5, GROUND, CAR_Z - 0.5, 90.0F, 0.0F);
            }
            case "so_a_dona", "aberto" -> {
                ServerConfig.MACHINE_ACCESS.set(step.equals("aberto") ? MachineAccess.OPEN : MachineAccess.OWNER);
                ServerConfig.SPEC.save();
                LogUtils.getLogger().info("[duo] permissao agora: {}", MechanicaConfig.serverSettings().machineAccess());
            }
            case "pedra" -> {
                BlockPos core = new BlockPos(STONE_X, GROUND + 2, CAR_Z);
                level.setBlock(core.below(2), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(core.below(), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(core, ModBlocks.PHYSICS_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
                glue(level, bia, core.below(2), core);
                walk(ana, STONE_X + 0.5, CAR_Z + 2.8, 180.0F);
                walk(bia, STONE_X + 0.5, CAR_Z - 1.8, 0.0F);
            }
            case "sobe" -> {
                Garage.Yard raft = new Garage.Yard(level, ana, RAFT_X, CAR_Z);
                Garage.car(raft);
                for (int back = 2; back <= 4; back++) {
                    for (int left = -1; left <= 1; left++) {
                        raft.put(Blocks.OAK_PLANKS.defaultBlockState(), back, left, 2);
                    }
                }
                raft.glue(raft.at(2, -1, 1), raft.at(4, 1, 2));
                walk(ana, RAFT_X + 0.5, CAR_Z + 3.5, 180.0F);
                bia.connection.teleport(RAFT_X + 6.5, GROUND, CAR_Z + 0.5, 90.0F, 10.0F);
            }
            case "nave" -> {
                Garage.craft(new Garage.Yard(level, ana, CRAFT_X, CAR_Z), new BlockPos(CRAFT_X + 150, GROUND, CAR_Z + 350));
                for (ServerPlayer p : List.of(ana, bia)) {
                    p.stopRiding();
                }
                walk(ana, CRAFT_X + 0.5, CAR_Z + 2.5, 180.0F);
                walk(bia, CRAFT_X + 4.5, CAR_Z - 2.5, 90.0F);
            }
            case "maquina" -> {
                for (ServerPlayer p : List.of(ana, bia)) {
                    p.stopRiding();
                }
                Garage.excavator(new Garage.Yard(level, ana, MACHINE_X, CAR_Z), true, false);
                walk(ana, MACHINE_X + 0.5, CAR_Z + 2.5, 180.0F);
                walk(bia, MACHINE_X + 7.5, CAR_Z - 3.0, 90.0F);
            }
            case "vazio" -> {
                for (ServerPlayer p : List.of(ana, bia)) {
                    p.stopRiding();
                    p.setGameMode(GameType.SPECTATOR);
                    p.connection.teleport(p == ana ? -6.0 : 8.0, GROUND + 14.0, CROWD_Z - 14.0, 0.0F, 22.0F);
                }
            }
            default -> { }
        }
    }

    /** No criativo, mas com os pes no chao. */
    private static void walk(ServerPlayer player, double x, double z, float yaw) {
        player.stopRiding();
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.connection.teleport(x, GROUND, z, yaw, 14.0F);
    }

    private static void glue(ServerLevel level, ServerPlayer player, BlockPos a, BlockPos b) {
        ItemStack glue = new ItemStack(ModItems.STRONG_GLUE.get());
        for (BlockPos p : List.of(a, b)) {
            glue.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        }
    }

    private static void click(ServerLevel level, ServerPlayer player, BlockPos p) {
        BlockState state = level.getBlockState(p);
        state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false));
    }

    private static String where(ServerPlayer p) {
        if (p == null) {
            return "fora do jogo";
        }
        return String.format("%.2f %.2f %.2f%s", p.getX(), p.getY(), p.getZ(), p.getVehicle() instanceof StructureEntity s ? (s.pilot() == p ? " pilotando" : " de carona no banco " + s.seatOf(p)) : "");
    }

    private void end(Step now, ServerLevel level, ServerPlayer ana, ServerPlayer bia) {
        String step = now.name();
        List<ServerPlayer> crowd = now.machines() ? machines : this.crowd;
        if (step.startsWith("braco")) {
            StructureManager.get(level).records().keySet().forEach(id -> {
                double[] bends = StructureManager.get(level).bends(id);
                if (bends.length > 0) {
                    LogUtils.getLogger().info("[duo]   servidor: juntas {}", Arrays.toString(bends));
                }
            });
        }
        long[] times = level.getServer().getTickTimesNanos();
        double[] ms = Arrays.stream(times).filter(t -> t > 0).mapToDouble(t -> t / 1.0e6).sorted().toArray();
        LogUtils.getLogger().info("[duo] {}: Ana {} / Bia {} / tick: media {} ms, pior de cada 20 {} ms, corpos {}", step, where(ana), where(bia),
                String.format("%.2f", Arrays.stream(ms).average().orElse(0.0)), String.format("%.2f", ms.length == 0 ? 0.0 : ms[(int) (0.95 * (ms.length - 1))]),
                StructureManager.get(level).records().size());
        if (!crowd.isEmpty()) {
            LogUtils.getLogger().info("[duo]   {} pilotos sentados de {}; velocidade media {} m/s", crowd.stream().filter(p -> p.getVehicle() instanceof StructureEntity s && s.pilot() == p).count(), crowd.size(),
                    String.format("%.1f", crowd.stream().filter(p -> p.getVehicle() instanceof StructureEntity).mapToDouble(p -> ((StructureEntity) p.getVehicle()).replica().state().velocity().length()).average().orElse(0.0)));
        }
        for (Entity e : level.getAllEntities()) {
            if (e instanceof StructureEntity s && crowd.isEmpty() && s.replica() != null && s.distanceToSqr(ana == null ? bia : ana) < 900.0) {
                LogUtils.getLogger().info("[duo]   corpo de {} kg em {}, a {} m/s", Math.round(s.replica().mass().massKg()), String.format("%.2f %.2f %.2f", s.getX(), s.getY(), s.getZ()),
                        String.format("%.2f", s.replica().state().velocity().length()));
            }
        }
    }

    // ---------- multidao ----------

    /** Completa ate este numero de carros, cada um montado e pilotado por um jogador simulado. */
    private void gather(ServerLevel level, int count, boolean heavy) {
        List<ServerPlayer> crowd = heavy ? machines : this.crowd;
        long start = System.nanoTime();
        int before = crowd.size();
        while (crowd.size() < count) {
            int i = crowd.size();
            String name = "piloto" + i;
            // o jogador simulado do NeoForge nao monta em nada; este usa so a conexao muda dele
            ServerPlayer pilot = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), ClientInformation.createDefault());
            pilot.connection = FakePlayerFactory.getMinecraft(level).connection;
            int x = heavy ? CROWD_X + 8 * (i % (COLUMNS / 2)) : CROWD_X + 6 * (i % COLUMNS);
            int z = heavy ? MACHINES_Z + 18 * (i / (COLUMNS / 2)) : CROWD_Z + 18 * (i / COLUMNS);
            pilot.moveTo(x + 0.5, GROUND + 2.0, z);
            if (heavy) {
                Garage.excavator(new Garage.Yard(level, pilot, x, z), true, false);
            } else {
                Garage.car(new Garage.Yard(level, pilot, x, z));
            }
            click(level, pilot, new BlockPos(x, GROUND + 2, z));
            crowd.add(pilot);
        }
        LogUtils.getLogger().info("[duo] {} {} montados em {} ms", count - before, heavy ? "escavadeiras" : "carros", (System.nanoTime() - start) / 1_000_000);
    }

    /** Vao para a frente e para tras. */
    private void drive(ServerLevel level, List<ServerPlayer> crowd, boolean rest) {
        if (tick < SETTLE) {
            return;
        }
        for (ServerPlayer pilot : crowd) {
            if (pilot.getVehicle() == null) {
                for (Entity e : level.getAllEntities()) {
                    if (e instanceof StructureEntity s && s.pilot() == null && s.cabin().hasPilotSeat() && s.replica() != null) {
                        Vector3d seat = s.cabin().seatPoint(s.cabin().pilot(), s.replica().current());
                        if (seat.distance(pilot.getX(), pilot.getY(), pilot.getZ()) < 4.0 && s.sit(pilot, s.cabin().pilot())) {
                            StructureManager.get(level).control(s.structureId(), PilotKeys.NONE, new PilotActions(true, 0, false));
                            break;
                        }
                    }
                }
            } else if (tick % 10 == 0 && pilot.getVehicle() instanceof StructureEntity s) {
                int way = (tick - SETTLE) % 60 < 30 ? 1 : -1;
                StructureManager.get(level).control(s.structureId(), rest ? PilotKeys.NONE : new PilotKeys(way, 0, 0), new PilotActions(rest && tick == SETTLE, 0, false));
            }
        }
    }
}
