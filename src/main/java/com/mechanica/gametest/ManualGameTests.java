package com.mechanica.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.progression.manual.Lesson;
import com.mechanica.progression.manual.CatalogPage;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.hand.HandGrip;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mechanica.structures.vehicle.VehicleState;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.structures.selection.GridPos;
import net.minecraft.server.level.ServerPlayer;
import com.mechanica.structures.entity.StructureEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3dc;

/** O que o manual mostra funciona de verdade; e a mao empurra os corpos soltos. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ManualGameTests {
    /** As cenas nao cabem na sala: ficam no ar, cada teste numa altura. */
    private static final int ABOVE = 30;
    private static final int FLOOR_HEIGHT = 20;
    /** Altura do tanque do barco: acima de tudo que os outros testes montam. */
    private static final int TANK_HEIGHT = 300;
    private static final int DEEP_TANK = 270;
    /** Pista da nave, acima de todos os outros. */
    private static final int PAD_HEIGHT = 285;
    private static final int SPIN_UP = 300;
    private static final double SAME = 0.02;

    private ManualGameTests() {}

    private static Path folder() {
        return ModList.get().getModFileById(MechanicaConstants.MOD_ID).getFile().findResource("assets", MechanicaConstants.MOD_ID, "manual");
    }

    private static Lesson read(Path file) {
        try (Reader in = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
            return Lesson.read(Ids.id(file.getFileName().toString().replace(".json", "")), json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Tambem usada pela vitrine. */
    public static Lesson lesson(String name) {
        return read(folder().resolve(name + ".json"));
    }

    /** Poe a cena do ultimo passo, sem avisar os vizinhos. */
    public static Map<BlockPos, BlockState> place(ServerLevel level, BlockPos origin, Lesson lesson, int step) {
        Map<BlockPos, BlockState> scene = lesson.scene(step);
        scene.forEach((p, s) -> level.setBlock(origin.offset(p), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        return scene;
    }

    /** Prende as correias e barras do ultimo passo, com os cliques de um jogador. */
    private static void attach(ServerLevel level, BlockPos origin, Lesson lesson, Map<BlockPos, BlockState> scene) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        for (Lesson.Belt b : lesson.steps().get(lesson.steps().size() - 1).belts()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(scene.get(b.from()).is(ModBlocks.DRIVE_JOINT.get()) ? ModItems.DRIVESHAFTS.get(b.from().distSqr(b.to()) > 25.0 ? BeltKind.REINFORCED_BAR : BeltKind.BAR).get() : ModItems.DRIVE_BELT.get(), 16));
            for (BlockPos p : List.of(origin.offset(b.from()), origin.offset(b.to()))) {
                level.getBlockState(p).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static void clear(ServerLevel level, BlockPos origin, Map<BlockPos, BlockState> scene) {
        scene.keySet().forEach(p -> level.setBlock(origin.offset(p), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
    }

    /** Todas as licoes carregam, e cada cano, cabo e barra desenhado e como o jogo o ligaria. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void scenesLookLikeTheGame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(4, ABOVE, 4));
        List<Path> files = new ArrayList<>();
        try (Stream<Path> all = Files.list(folder())) {
            all.forEach(files::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        helper.assertTrue(files.size() >= 15, "so " + files.size() + " licoes");
        for (Path file : files) {
            Lesson lesson = read(file);
            for (int step = 0; step < lesson.steps().size(); step++) {
                Map<BlockPos, BlockState> scene = place(level, origin, lesson, step);
                int shown = step;
                scene.forEach((p, s) -> {
                    BlockState joined = Block.updateFromNeighbourShapes(s, level, origin.offset(p));
                    helper.assertTrue(joined == s, lesson.id() + " passo " + (shown + 1) + ", " + p + ": " + s + " deveria ser " + joined);
                });
                clear(level, origin, scene);
            }
        }
        helper.succeed();
    }

    /** Cada item do mod tem a sua pagina no catalogo, e todas carregam. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void everyItemHasACatalogPage(GameTestHelper helper) {
        Path folder = ModList.get().getModFileById(MechanicaConstants.MOD_ID).getFile().findResource("assets", MechanicaConstants.MOD_ID, "catalog");
        Set<Item> covered = new HashSet<>();
        List<String> broken = new ArrayList<>();
        try (Stream<Path> all = Files.list(folder)) {
            for (Path file : all.toList()) {
                try (Reader in = Files.newBufferedReader(file)) {
                    covered.add(CatalogPage.read(Ids.id(file.getFileName().toString().replace(".json", "")), JsonParser.parseReader(in).getAsJsonObject()).item());
                } catch (RuntimeException e) {
                    broken.add(file.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        helper.assertTrue(broken.isEmpty(), "paginas que nao carregam: " + broken);
        List<String> missing = BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(MechanicaConstants.MOD_ID) && !covered.contains(i))
                .map(i -> BuiltInRegistries.ITEM.getKey(i).getPath()).toList();
        helper.assertTrue(missing.isEmpty(), "sem pagina: " + missing);
        helper.succeed();
    }

    /** Os motores das cenas, com carvao, giram tudo que o manual mostra girando, na mesma proporcao e no mesmo sentido. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * SPIN_UP)
    public static void machinesInTheManualTurn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        List<String> names = List.of("power", "gears", "cardan", "line", "machining", "bearing", "piston", "trouble");
        List<Runnable> checks = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            Lesson lesson = lesson(names.get(i));
            int last = lesson.steps().size() - 1;
            BlockPos origin = helper.absolutePos(new BlockPos(4, ABOVE + FLOOR_HEIGHT * (i + 1), 4));
            Map<BlockPos, BlockState> scene = place(level, origin, lesson, last);
            BlockPos engine = scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.FUEL_ENGINE.get())).findFirst().orElseThrow().getKey();
            ((Operable) level.getBlockEntity(origin.offset(engine))).useItem(new ItemStack(Items.COAL, 16), player);
            attach(level, origin, lesson, scene);
            checks.add(() -> {
                double reference = omega(level, origin.offset(engine)) / lesson.steps().get(last).turn().get(engine).shaft();
                helper.assertTrue(Math.abs(reference) > 0.1, lesson.id() + ": o motor nao gira");
                lesson.steps().get(last).turn().forEach((p, turn) -> {
                    if (turn.shaft() != 0.0) {
                        double ratio = omega(level, origin.offset(p)) / turn.shaft() / reference;
                        helper.assertTrue(Math.abs(ratio - 1.0) < SAME, lesson.id() + " em " + p + ": " + ratio + " do que o manual mostra");
                    }
                });
                clear(level, origin, scene);
            });
        }
        helper.runAfterDelay(SPIN_UP, () -> {
            checks.forEach(Runnable::run);
            helper.succeed();
        });
    }

    /** Quem entra no mundo ganha o livro, uma vez. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void newPlayersGetTheManual(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceLocation id = Ids.id("gift/manual");
        AdvancementHolder gift = level.getServer().getAdvancements().get(id);
        helper.assertTrue(gift != null, "presente nao carregou");
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, player).withParameter(LootContextParams.ORIGIN, player.position())
                .create(LootContextParamSets.ADVANCEMENT_REWARD);
        List<ItemStack> items = gift.value().rewards().loot().stream().flatMap(t -> level.getServer().reloadableRegistries().getLootTable(t).getRandomItems(params).stream()).toList();
        helper.assertTrue(items.size() == 1 && items.get(0).is(ModItems.ENGINEER_MANUAL.get()), "o presente foi " + items);
        helper.succeed();
    }

    private static double omega(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ShaftNodeBlockEntity part ? part.shaftState().omega() : Double.NaN;
    }

    /** Carro, helicoptero e aviao copiados do manual montam inteiros e sem nenhum aviso. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void vehiclesInTheManualAssemble(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        List<String> names = List.of("car", "helicopter", "airplane", "ecar", "roadster", "pickup", "truck", "hybrid", "boat", "ship", "submarine", "twin", "jet", "craft");
        for (int i = 0; i < names.size(); i++) {
            Lesson lesson = lesson(names.get(i));
            BlockPos origin = helper.absolutePos(new BlockPos(4, ABOVE + FLOOR_HEIGHT * (i % 8 + 9), 4));
            Map<BlockPos, BlockState> scene = place(level, origin, lesson, lesson.steps().size() - 1);
            attach(level, origin, lesson, scene);
            BlockPos cockpit = origin.offset(scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.COCKPIT.get())).findFirst().orElseThrow().getKey());
            level.getBlockState(cockpit).useWithoutItem(level, FakePlayerFactory.getMinecraft(level), new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.UP, cockpit, false));
            UUID id = manager.nearest(cockpit.getX() + 0.5, cockpit.getY() + 0.5, cockpit.getZ() + 0.5, 12.0).orElse(null);
            helper.assertTrue(id != null, lesson.id() + " nao montou");
            int parts = manager.records().get(id).structure().parts().size();
            VehicleBuilder.Advice advice = manager.advice(id);
            List<String> left = scene.keySet().stream().filter(p -> !level.getBlockState(origin.offset(p)).isAir()).map(p -> p.toShortString() + " " + scene.get(p).getBlock().getDescriptionId()).toList();
            manager.disassemble(id);
            helper.assertTrue(parts == scene.size() && advice == VehicleBuilder.Advice.NONE, lesson.id() + ": " + parts + " de " + scene.size() + " blocos, aviso " + advice + ", ficou " + left);
            clear(level, origin, scene);
        }
        helper.succeed();
    }

    /** O carro com gerador do manual, sem bateria: com carvao pega e tem forca nas rodas; sem carvao, nao pega. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 300)
    public static void theGeneratorCarRunsWithoutABattery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        Lesson lesson = lesson("hybrid");
        BlockPos origin = helper.absolutePos(new BlockPos(4, ABOVE, 4));
        Map<BlockPos, BlockState> scene = place(level, origin, lesson, lesson.steps().size() - 1);
        BlockPos engine = scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.V_ENGINE_BLOCK.get())).findFirst().orElseThrow().getKey();
        BlockPos cockpit = scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.COCKPIT.get())).findFirst().orElseThrow().getKey();
        level.getBlockState(origin.offset(cockpit)).useWithoutItem(level, FakePlayerFactory.getMinecraft(level), new BlockHitResult(Vec3.atCenterOf(origin.offset(cockpit)), Direction.UP, origin.offset(cockpit), false));
        Vec3 near = Vec3.atCenterOf(origin.offset(cockpit));
        UUID id = manager.nearest(near.x, near.y, near.z, 6.0).orElseThrow();
        PilotActions key = new PilotActions(true, 0, false);
        helper.startSequence().thenExecute(() -> manager.control(id, PilotKeys.NONE, key)).thenIdle(60).thenExecute(() -> {
            helper.assertTrue(manager.panel(id).state() == VehicleState.OFF, "pegou sem carvao: " + manager.panel(id));
            ItemStack coal = new ItemStack(Items.COAL, 64);
            manager.refuel(id, LevelStructureView.toGridPos(engine.subtract(cockpit)), coal, FakePlayerFactory.getMinecraft(level));
            helper.assertTrue(coal.isEmpty(), "sobrou carvao");
            manager.control(id, PilotKeys.NONE, key);
        }).thenIdle(100).thenExecute(() -> {
            Instruments now = manager.panel(id);
            boolean ready = now.state() == VehicleState.READY && Double.isNaN(now.charge()) && !now.warnings().contains(VehicleState.Warning.NO_FUEL) && !now.warnings().contains(VehicleState.Warning.NO_CHARGE);
            manager.disassemble(id);
            clear(level, origin, scene);
            helper.assertTrue(ready, now.toString());
        }).thenSucceed();
    }

    /** O barco do manual montado num tanque: boia nivelado, a agua volta para onde ele estava, anda, e desmontado continua seco por dentro. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 500)
    public static void theBoatInTheManualFloats(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        Lesson lesson = lesson("boat");
        BlockPos room = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos origin = new BlockPos(room.getX(), TANK_HEIGHT, room.getZ()); // acima dos outros testes
        List<BlockPos> tank = new ArrayList<>();
        BlockPos.betweenClosed(origin.offset(-6, -1, -14), origin.offset(6, 2, 8)).forEach(p -> tank.add(p.immutable()));
        for (BlockPos p : tank) {
            boolean wall = p.getY() == origin.getY() - 1 || Math.abs(p.getX() - origin.getX()) == 6 || p.getZ() == origin.getZ() - 14 || p.getZ() == origin.getZ() + 8;
            level.setBlock(p, (wall ? Blocks.STONE : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        Map<BlockPos, BlockState> scene = place(level, origin, lesson, lesson.steps().size() - 1);
        BlockPos cockpit = origin.offset(scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.COCKPIT.get())).findFirst().orElseThrow().getKey());
        BlockPos bottom = cockpit.below();
        level.getBlockState(cockpit).useWithoutItem(level, FakePlayerFactory.getMinecraft(level), new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.UP, cockpit, false));
        UUID id = manager.nearest(cockpit.getX() + 0.5, cockpit.getY() + 0.5, cockpit.getZ() + 0.5, 8.0).orElseThrow();
        helper.assertTrue(level.getFluidState(bottom).isSource(), "ficou um buraco na agua onde o barco estava");
        helper.startSequence().thenIdle(200).thenExecute(() -> {
            Instruments now = manager.panel(id);
            double speed = manager.records().get(id).state().velocity().length();
            helper.assertTrue(now.kind() == VehicleKind.BOAT && Math.abs(now.rollDegrees()) < 3 && Math.abs(now.pitchDegrees()) < 8 && speed < 0.1, "parado: " + now + ", " + speed);
            helper.assertTrue(!now.warnings().contains(VehicleState.Warning.FLOODED), "entrou agua");
            double height = manager.records().get(id).state().position().y();
            helper.assertTrue(height > cockpit.getY() - 1.0 && height < cockpit.getY() + 1.5, "altura " + (height - cockpit.getY()));
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou: " + back);
        }).thenIdle(40).thenExecute(() -> {
            BlockPos found = BlockPos.betweenClosedStream(origin.offset(-6, 0, -14), origin.offset(6, 8, 8)).map(BlockPos::immutable).filter(p -> level.getBlockState(p).is(ModBlocks.COCKPIT.get())).findFirst().orElse(null);
            helper.assertTrue(found != null, "o painel sumiu");
            boolean dry = level.getBlockState(found.south()).isAir();
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-6, -1, -14), origin.offset(6, 8, 8))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            helper.assertTrue(dry, "agua dentro do casco depois de desmontar");
        }).thenSucceed();
    }

    /** A nave do manual: sem combustivel nao liga; com po de blaze no reator sobe, para no ar sem ninguem segurar tecla, carrega a bateria e, sem piloto, pousa. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void theCraftInTheManualHovers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        Lesson lesson = lesson("craft");
        BlockPos room = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos origin = new BlockPos(room.getX(), PAD_HEIGHT, room.getZ());
        BlockPos.betweenClosed(origin.offset(-6, 0, -14), origin.offset(6, 0, 6)).forEach(p -> level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        Map<BlockPos, BlockState> scene = place(level, origin, lesson, lesson.steps().size() - 1);
        BlockPos local = scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.COCKPIT.get())).findFirst().orElseThrow().getKey();
        GridPos reactor = LevelStructureView.toGridPos(scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.PLASMA_REACTOR.get())).findFirst().orElseThrow().getKey().subtract(local));
        BlockPos cockpit = origin.offset(local);
        FakePlayer hands = FakePlayerFactory.getMinecraft(level);
        level.getBlockState(cockpit).useWithoutItem(level, hands, new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.UP, cockpit, false));
        UUID id = manager.nearest(cockpit.getX() + 0.5, cockpit.getY() + 0.5, cockpit.getZ() + 0.5, 10.0).orElseThrow();
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        PilotActions key = new PilotActions(true, 0, false);
        int[] up = new int[1];
        double[] y = new double[4];
        double[] charge = new double[2];
        List<String> seen = new ArrayList<>();
        helper.onEachTick(() -> {
            if (pilot.isPassenger()) {
                manager.control(id, new PilotKeys(0, 0, up[0]), PilotActions.NONE);
            }
        });
        helper.startSequence().thenIdle(60).thenExecute(() -> {
            level.getEntitiesOfClass(StructureEntity.class, new AABB(cockpit).inflate(12.0)).stream().filter(e -> id.equals(e.structureId())).forEach(e -> {
                org.joml.Vector3d seat = e.cabin().seatPoint(e.cabin().pilot(), e.replica().current());
                pilot.setPos(seat.x, seat.y, seat.z);
                e.sit(pilot, e.cabin().pilot());
            });
            seen.add(manager.advice(id) + " " + pilot.isPassenger());
            manager.control(id, PilotKeys.NONE, key);
        }).thenIdle(40).thenExecute(() -> {
            seen.add("vazia " + manager.panel(id).state());
            ItemStack powder = new ItemStack(Items.BLAZE_POWDER, 64);
            manager.refuel(id, reactor, powder, hands);
            seen.add("sobrou " + powder.getCount());
            y[0] = manager.records().get(id).state().position().y();
            charge[0] = manager.panel(id).charge();
            manager.control(id, PilotKeys.NONE, key);
        }).thenIdle(60).thenExecute(() -> up[0] = 1).thenIdle(60).thenExecute(() -> up[0] = 0).thenIdle(160).thenExecute(() -> {
            y[1] = manager.records().get(id).state().position().y();
        }).thenIdle(100).thenExecute(() -> {
            y[2] = manager.records().get(id).state().position().y();
            Instruments now = manager.panel(id);
            charge[1] = now.charge();
            seen.add(now.kind() + " " + now.warnings() + " " + (Math.abs(now.pitchDegrees()) < 1.0 && Math.abs(now.rollDegrees()) < 1.0));
            pilot.stopRiding();
        }).thenIdle(400).thenExecute(() -> {
            y[3] = manager.records().get(id).state().position().y();
            double watts = manager.panel(id).powerKilowatts();
            StructureManager.Disassembly back = manager.disassemble(id);
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-7, 0, -15), origin.offset(7, 10, 7))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            String all = "alturas " + java.util.Arrays.toString(y) + ", carga " + java.util.Arrays.toString(charge) + ", " + seen + ", " + watts + " kW, " + back.alignment();
            helper.assertTrue(seen.equals(List.of("NONE true", "vazia OFF", "sobrou 0", "CRAFT [] true")), all);
            helper.assertTrue(y[1] - y[0] > 8.0 && Math.abs(y[2] - y[1]) < 0.5 && Math.abs(y[3] - y[0]) < 0.5 && watts == 0.0 && charge[1] > charge[0] + 0.02, all);
        }).thenSucceed();
    }

    /** O submarino do manual num tanque fundo, com alguem no assento: boia, desce, segura a profundidade, a escotilha leva para fora e para dentro, e desligado volta a tona. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void theSubmarineInTheManualDives(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        Lesson lesson = lesson("submarine");
        BlockPos room = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos origin = new BlockPos(room.getX(), DEEP_TANK, room.getZ());
        BlockPos low = origin.offset(-7, -14, -19);
        BlockPos high = origin.offset(7, 2, 8);
        for (BlockPos p : BlockPos.betweenClosed(low, high)) {
            boolean wall = p.getY() == low.getY() || p.getX() == low.getX() || p.getX() == high.getX() || p.getZ() == low.getZ() || p.getZ() == high.getZ();
            level.setBlock(p, (wall ? Blocks.STONE : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        Map<BlockPos, BlockState> scene = place(level, origin, lesson, lesson.steps().size() - 1);
        scene.forEach((p, state) -> {
            if (state.getBlock() instanceof BatteryBlock) {
                ItemStack charged = new ItemStack(state.getBlock());
                charged.set(ModDataComponents.BATTERY.get(), new PackedBattery(1.2e7, 1.0, 0.0));
                level.getBlockEntity(origin.offset(p)).applyComponentsFromItemStack(charged);
            }
        });
        BlockPos coal = origin.offset(1, 2, -10); // num canto livre, so para conferir o aviso
        level.setBlock(coal, ModBlocks.ENGINE_BLOCK.get().defaultBlockState().setValue(AssembledEngineBlock.PARTS, 6), Block.UPDATE_ALL);
        BlockPos local = scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.COCKPIT.get())).findFirst().orElseThrow().getKey();
        GridPos hatch = LevelStructureView.toGridPos(scene.entrySet().stream().filter(e -> e.getValue().is(ModBlocks.HATCH.get())).findFirst().orElseThrow().getKey().subtract(local));
        BlockPos cockpit = origin.offset(local);
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        ServerPlayer player = new net.neoforged.neoforge.common.util.FakePlayer(level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "mergulhador")) {
            @Override
            public void teleportTo(double x, double y, double z) {
                setPos(x, y, z); // sem conexao, ninguem confirma o teleporte
            }
        };
        player.moveTo(cockpit.getX() + 0.5, cockpit.getY(), cockpit.getZ() - 1.5);
        level.getBlockState(cockpit).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.UP, cockpit, false));
        UUID id = manager.nearest(cockpit.getX() + 0.5, cockpit.getY() + 0.5, cockpit.getZ() + 0.5, 10.0).orElseThrow();
        int[] keys = new int[1];
        double[] y = new double[4];
        List<String> seen = new ArrayList<>();
        helper.onEachTick(() -> {
            if (pilot.isPassenger()) {
                manager.control(id, new PilotKeys(0, 0, keys[0]), PilotActions.NONE);
            }
        });
        helper.startSequence().thenIdle(100).thenExecute(() -> {
            level.getEntitiesOfClass(StructureEntity.class, new AABB(cockpit).inflate(12.0)).stream().filter(e -> id.equals(e.structureId())).forEach(e -> {
                org.joml.Vector3d seat = e.cabin().seatPoint(e.cabin().pilot(), e.replica().current());
                pilot.setPos(seat.x, seat.y, seat.z);
                e.sit(pilot, e.cabin().pilot());
            });
            seen.add("sentado " + pilot.isPassenger() + ", " + manager.advice(id));
            seen.add("sem ar na superficie " + manager.panel(id).warnings().contains(VehicleState.Warning.NO_AIR));
            y[0] = manager.records().get(id).state().position().y();
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
            keys[0] = -1;
        }).thenIdle(200).thenExecute(() -> {
            keys[0] = 0;
        }).thenIdle(80).thenExecute(() -> {
            y[1] = manager.records().get(id).state().position().y();
            seen.add("sem ar no fundo " + manager.panel(id).warnings().contains(VehicleState.Warning.NO_AIR) + ", " + manager.panel(id).kind());
        }).thenIdle(100).thenExecute(() -> {
            y[2] = manager.records().get(id).state().position().y();
            seen.add("olhos na agua " + pilot.isEyeInFluid(net.minecraft.tags.FluidTags.WATER));
            pilot.stopRiding();
            var at = manager.records().get(id).state().position();
            player.moveTo(at.x(), at.y(), at.z());
            double before = player.getY();
            manager.passHatch(id, hatch, player);
            seen.add("saiu " + (player.getY() - before > 1.5));
            before = player.getY();
            manager.passHatch(id, hatch, player);
            seen.add("entrou " + (player.getY() - before < -2.5));
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false)); // desliga
        }).thenIdle(300).thenExecute(() -> {
            y[3] = manager.records().get(id).state().position().y();
            StructureManager.Disassembly back = manager.disassemble(id);
            for (BlockPos p : BlockPos.betweenClosed(low, high.above(8))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            String all = "alturas " + java.util.Arrays.toString(y) + ", " + seen + ", " + back.alignment();
            helper.assertTrue(seen.equals(List.of("sentado true, NONE", "sem ar na superficie false", "sem ar no fundo true, SUBMARINE", "olhos na agua false", "saiu true", "entrou true")), all);
            helper.assertTrue(y[0] - y[1] > 4.0 && Math.abs(y[1] - y[2]) < 0.4 && Math.abs(y[3] - y[0]) < 0.5, all);
        }).thenSucceed();
    }

    /** Um casco fundo e carregado: o porco no porao fica abaixo da agua de fora e mesmo assim no seco; o de fora nada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void theHoldBelowTheWaterIsDry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos room = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos floor = new BlockPos(room.getX(), TANK_HEIGHT - 14, room.getZ());
        List<BlockPos> tank = new ArrayList<>();
        BlockPos.betweenClosed(floor.offset(-6, -1, -6), floor.offset(6, 5, 6)).forEach(p -> tank.add(p.immutable()));
        for (BlockPos p : tank) {
            boolean wall = p.getY() == floor.getY() - 1 || Math.abs(p.getX() - floor.getX()) == 6 || Math.abs(p.getZ() - floor.getZ()) == 6;
            level.setBlock(p, (wall ? Blocks.STONE : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        BlockPos keel = floor.above(2);
        for (BlockPos p : BlockPos.betweenClosed(keel.offset(-3, 0, -3), keel.offset(3, 4, 3))) {
            boolean shell = p.getY() == keel.getY() || Math.abs(p.getX() - keel.getX()) == 3 || Math.abs(p.getZ() - keel.getZ()) == 3;
            level.setBlock(p, (shell ? ModBlocks.BOAT_HULL.get() : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        BlockPos cockpit = keel.offset(0, 1, -1);
        level.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(cockpit.south(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
        for (int side : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                BlockPos chest = keel.offset(side, 1, z);
                level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
                for (int i = 0; i < 27; i++) {
                    ((Container) level.getBlockEntity(chest)).setItem(i, new ItemStack(Items.COBBLESTONE, 64));
                }
            }
        }
        StructureManager manager = StructureManager.get(level);
        level.getBlockState(cockpit).useWithoutItem(level, FakePlayerFactory.getMinecraft(level), new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.UP, cockpit, false));
        UUID id = manager.nearest(cockpit.getX() + 0.5, cockpit.getY() + 0.5, cockpit.getZ() + 0.5, 8.0).orElseThrow();
        Pig[] pigs = new Pig[2];
        helper.startSequence().thenIdle(160).thenExecute(() -> {
            var at = manager.records().get(id).state().position();
            for (int i = 0; i < 2; i++) {
                pigs[i] = EntityType.PIG.create(level);
                pigs[i].setNoAi(false);
                pigs[i].moveTo(at.x() + (i == 0 ? 2.0 : 5.0), at.y() + (i == 0 ? 0.5 : 0.0), at.z());
                level.addFreshEntity(pigs[i]);
            }
        }).thenIdle(40).thenExecute(() -> {
            double water = floor.getY() + 5 + 8.0 / 9.0;
            String seen = "dentro a " + (water - pigs[0].getY()) + " m, na agua " + pigs[0].isInWater() + ", olhos " + pigs[0].isEyeInFluid(net.minecraft.tags.FluidTags.WATER) + "; fora na agua " + pigs[1].isInWater() + "; painel " + manager.panel(id).warnings();
            boolean ok = water - pigs[0].getY() > 0.3 && !pigs[0].isInWater() && water > pigs[0].getEyeY() && !pigs[0].isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && pigs[1].isInWater();
            pigs[0].discard();
            pigs[1].discard();
            manager.disassemble(id);
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-6, -1, -6), floor.offset(6, 10, 6))) {
                if (level.getBlockEntity(p) instanceof Container c) {
                    c.clearContent();
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            helper.assertTrue(ok, seen);
        }).thenSucceed();
    }

    /** Uma pessoa pega uma caixa solta e anda para tras: a caixa vai atras, e largada fica. Com algo na mao, nada acontece. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 300)
    public static void aHandDragsALooseCrate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        BlockPos crate = new BlockPos(2, 2, 4);
        helper.setBlock(crate, ModBlocks.PHYSICS_CORE.get());
        helper.setBlock(crate.above(), Blocks.OAK_PLANKS);
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("mechanica:mao".getBytes()), "mao"));
        ItemStack glue = new ItemStack(ModItems.STRONG_GLUE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glue);
        for (BlockPos p : List.of(helper.absolutePos(crate), helper.absolutePos(crate.above()))) {
            glue.onItemUseFirst(new net.minecraft.world.item.context.UseOnContext(level, player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        }
        BlockPos core = helper.absolutePos(crate);
        helper.assertTrue(((Operable) level.getBlockEntity(core)).useEmptyHand(player) != null, "o nucleo nao respondeu");
        UUID id = manager.nearest(core.getX() + 0.5, core.getY() + 0.5, core.getZ() + 0.5, 3.0).orElse(null);
        helper.assertTrue(id != null, "nao soltou");
        double mass = manager.records().get(id).structure().massKg();
        double[] from = new double[1];
        helper.startSequence().thenIdle(40).thenExecute(() -> {
            Vector3dc p = manager.records().get(id).state().position();
            from[0] = p.x();
            player.moveTo(p.x() + 2.2, p.y() - 1.0, p.z(), 90.0F, 20.0F); // olha para o oeste
            manager.hands().touch(player, id, true); // ainda com a cola na mao
            helper.assertTrue(manager.records().get(id).state().velocity().length() < 0.05, "mexeu com a mao ocupada");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            manager.hands().touch(player, id, true);
        }).thenExecuteFor(60, () -> player.moveTo(player.getX() + 0.05, player.getY(), player.getZ(), 90.0F, 20.0F)).thenExecute(() -> {
            double moved = manager.records().get(id).state().position().x() - from[0];
            helper.assertTrue(moved > 1.5, "a caixa de " + mass + " kg andou " + moved + " m; da para erguer " + HandGrip.LIFT_KG);
            manager.hands().release(player);
            from[0] += moved;
        }).thenIdle(40).thenExecute(() -> {
            double x = manager.records().get(id).state().position().x();
            helper.assertTrue(Math.abs(x - from[0]) < 1.0, "largada, ainda andou " + (x - from[0]));
            manager.disassemble(id);
        }).thenSucceed();
    }
}
