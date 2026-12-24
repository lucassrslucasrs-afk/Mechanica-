package com.mechanica.showcase;

import com.mechanica.api.network.Face;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.AirfoilBlock;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.vehicle.Cabin;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Monta os veiculos com blocos e pilota um de cada vez, como um jogador: cliques no painel e teclas. A frente e o sul. */
final class TestDrive {
    /** Teclas seguradas por {@code ticks}; {@code photos} quadros gravados no fim; {@code tap} apertada no comeco, ou 0. */
    private record Leg(int ticks, int forward, int side, int vertical, int photos, int tap) {
        Leg(int ticks, int forward, int side, int vertical, int photos) {
            this(ticks, forward, side, vertical, photos, 0);
        }
    }

    private record Ride(String name, int x, int height, float distance, float yaw, List<Leg> legs) {}

    private static final int GROUND = -60;
    private static final int BOARD = 40;
    private static final int FRAME_TICKS = 2;
    private static final List<Ride> RIDES = List.of(
            new Ride("carro", -8, 2, 5.0F, 150.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(30, 1, 0, 0, 15), new Leg(56, 1, 1, 0, 28), new Leg(56, 1, -1, 0, 28), new Leg(60, 1, 0, 0, 0), new Leg(120, 0, 0, 1, 0))),
            new Ride("helicoptero", 2, 2, 13.0F, 35.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(120, 0, 0, 1, 24), new Leg(80, 1, 0, 0, 24), new Leg(80, 0, 1, 0, 0),
                    new Leg(120, 0, 0, 0, 0), new Leg(260, 0, 0, -1, 0))),
            new Ride("aviao", 14, 2, 15.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(200, 0, 0, 1, 12), new Leg(60, -1, 0, 1, 24), new Leg(100, 0, 0, 0, 24), new Leg(40, 0, 1, 0, 12),
                    new Leg(100, 0, 0, 0, 0))),
            new Ride("dirigivel", 32, 2, 26.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(160, 0, 0, 1, 12), new Leg(160, 1, 0, 0, 24), new Leg(60, 0, 0, 0, 0))),
            new Ride("jipe", -20, 2, 10.0F, 145.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(80, 1, 0, 0, 40), new Leg(70, 1, -1, 0, 36), new Leg(80, 0, 0, 1, 0))),
            new Ride("marchas", -34, 2, 12.0F, -125.0F, List.of(new Leg(60, 0, 0, 0, 30), new Leg(100, 1, 0, 0, 50), new Leg(100, 1, 0, 0, 0), new Leg(60, 0, 0, 0, 10, GLFW.GLFW_KEY_B), new Leg(40, 1, 0, 0, 4),
                    new Leg(60, 1, 0, 0, 0, GLFW.GLFW_KEY_B), new Leg(60, 1, 0, 0, 0, GLFW.GLFW_KEY_Z), new Leg(80, 0, 0, 1, 0))),
            new Ride("monstro", -52, 3, 14.0F, -100.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(170, 1, 0, 0, 85), new Leg(60, 1, 1, 0, 0), new Leg(60, 1, -1, 0, 0), new Leg(100, 0, 0, 1, 0), new Leg(60, -1, 0, 0, 0), new Leg(60, 0, 0, 1, 0))),
            new Ride("carga", 46, 2, 9.0F, 140.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(30, 1, 0, 0, 15), new Leg(110, 1, 0, 0, 40), new Leg(100, 0, 0, 1, 0))));

    private final int parkZ;
    private final BiConsumer<Minecraft, String> camera;
    private int ride = -1;
    private int leg;
    private int tick;
    private int frame;
    private float distance = 4.0F;

    TestDrive(int parkZ, BiConsumer<Minecraft, String> camera) {
        this.parkZ = parkZ;
        this.camera = camera;
        NeoForge.EVENT_BUS.addListener(this::onCamera);
    }

    private void onCamera(CalculateDetachedCameraDistanceEvent event) {
        event.setDistance(distance);
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        if (ride < 0 || leg >= RIDES.get(ride).legs().size()) {
            hold(game, new Leg(0, 0, 0, 0, 0));
            if (ride >= 0) {
                note(game, "fim");
                KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_G, 0));
            }
            if (++ride >= RIDES.size()) {
                return false;
            }
            leg = -1;
            tick = 0;
        }
        Ride r = RIDES.get(ride);
        tick++;
        if (leg < 0) {
            board(game, r);
            return true;
        }
        Leg l = r.legs().get(leg);
        hold(game, l);
        look(game, r);
        game.options.hideGui = !r.name().equals("marchas"); // nesta, para ver a marcha no painel
        if (tick == 1 && l.tap() != 0) {
            KeyMapping.click(InputConstants.getKey(l.tap(), 0));
        }
        int first = l.ticks() - l.photos() * FRAME_TICKS;
        if (tick > first && (tick - first) % FRAME_TICKS == 0 && l.photos() > 0) {
            camera.accept(game, r.name() + String.format("_%d_%02d", leg, frame++));
        }
        if (tick >= l.ticks()) {
            note(game, "trecho " + leg);
            Showcase.heard(game, r.name() + " " + leg);
            leg++;
            tick = 0;
            frame = 0;
        }
        return true;
    }

    /** Espera a desmontagem do anterior, vai ate o painel, clica nele e liga o motor. */
    private void board(Minecraft game, Ride r) {
        BlockPos cockpit = new BlockPos(r.x(), GROUND + r.height(), parkZ);
        if (tick == BOARD / 2) {
            note(game, "chegada; o anterior deixou o jogador");
        } else if (tick == BOARD || tick == 3 * BOARD / 2 && game.player.distanceToSqr(Vec3.atCenterOf(cockpit)) > 100.0) { // longe, o primeiro pode se perder
            game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.stopRiding();
                player.setGameMode(GameType.CREATIVE);
                player.connection.teleport(r.x() + 0.5, GROUND, parkZ + 3.5, 180.0F, 0.0F);
            });
        } else if (tick == 2 * BOARD) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                ServerLevel level = player.serverLevel();
                level.getBlockState(cockpit).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.NORTH, cockpit, false));
            });
        } else if (tick == 3 * BOARD) {
            distance = r.distance();
            KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_R, 0));
            note(game, "embarque");
            leg = 0;
            tick = 0;
        }
    }

    private static void hold(Minecraft game, Leg l) {
        game.options.keyUp.setDown(l.forward() > 0);
        game.options.keyDown.setDown(l.forward() < 0);
        game.options.keyRight.setDown(l.side() > 0);
        game.options.keyLeft.setDown(l.side() < 0);
        game.options.keyJump.setDown(l.vertical() > 0);
        game.options.keySprint.setDown(l.vertical() < 0);
    }

    /** De frente e de lado, um pouco acima. */
    private static void look(Minecraft game, Ride r) {
        if (game.player.getVehicle() instanceof StructureEntity craft && craft.replica() != null) {
            double nose = Cabin.yawDegrees(craft.replica().current(), Face.SOUTH);
            game.player.setYRot((float) nose + 180.0F + r.yaw());
            game.player.setXRot(18.0F);
        }
    }

    private void note(Minecraft game, String when) {
        String panel = game.player.getVehicle() instanceof StructureEntity craft ? String.valueOf(craft.instruments()) : "fora do veiculo em " + game.player.position();
        LogUtils.getLogger().info("[vitrine] {} {}: {}", RIDES.get(ride).name(), when, panel);
    }

    // ---------- montagem ----------

    /** Coordenadas de um veiculo virado para o sul: para tras do painel, para a esquerda de quem pilota (leste) e altura do chao. */
    private record Yard(ServerLevel level, ServerPlayer player, int x, int z) {
        BlockPos at(int back, int left, int up) {
            return new BlockPos(x + left, GROUND + up, z - back);
        }

        void put(String id, int back, int left, int up) {
            put(state(id), back, left, up);
        }

        void put(BlockState state, int back, int left, int up) {
            BlockPos pos = at(back, left, up);
            level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
        }

        void cabin() {
            put(state("cockpit").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 0, 0, 2);
            put(state("vehicle_seat").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 1, 0, 2);
        }

        void engine(int back, int up) {
            engine(Direction.NORTH, back, 0, up);
        }

        void engine(Direction facing, int back, int left, int up) {
            put(state("vehicle_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, facing), back, left, up);
            if (level.getBlockEntity(at(back, left, up)) instanceof Operable tank) {
                tank.useItem(new ItemStack(Items.COAL_BLOCK, 20), player);
            }
        }

        void wheel(int back, int left, int up) {
            put(state("vehicle_wheel").setValue(BlockStateProperties.HORIZONTAL_FACING, left < 0 ? Direction.WEST : Direction.EAST), back, left, up);
        }

        /** Eixo ou engrenagem atravessado no veiculo. */
        void across(String id, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.AXIS, Direction.Axis.X), back, left, up);
        }

        /** Eixo ou engrenagem em outra direcao. */
        void along(String id, Direction.Axis axis, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.AXIS, axis), back, left, up);
        }

        /** Junta: uma ponta horizontal e a outra para onde o eixo vira. */
        void joint(Direction from, Direction to, int back, int left, int up) {
            boolean side = to.getAxis() != Direction.Axis.Y;
            Direction facing = side && from.getClockWise() != to ? to : from;
            put(state("cardan").setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                    .setValue(CardanBlock.TURN, side ? CardanBlock.Turn.SIDE : to == Direction.UP ? CardanBlock.Turn.UP : CardanBlock.Turn.DOWN), back, left, up);
        }

        /** Cola tudo entre dois cantos, com os cliques de um jogador. */
        void glue(BlockPos from, BlockPos to) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "strong_glue")));
            for (BlockPos p : List.of(from, to)) {
                stack.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
            }
        }

        void propeller(Direction facing, int size, int back, int left, int up) {
            put(state("propeller").setValue(BlockStateProperties.FACING, facing).setValue(PropellerBlock.SIZE, size), back, left, up);
        }

        void foil(String id, boolean upright, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(AirfoilBlock.UPRIGHT, upright), back, left, up);
        }
    }

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, id)).defaultBlockState();
    }

    static void build(ServerLevel level, ServerPlayer player, int parkZ) {
        car(new Yard(level, player, RIDES.get(0).x(), parkZ));
        helicopter(new Yard(level, player, RIDES.get(1).x(), parkZ));
        airplane(new Yard(level, player, RIDES.get(2).x(), parkZ));
        airship(new Yard(level, player, RIDES.get(3).x(), parkZ));
        jeep(new Yard(level, player, RIDES.get(4).x(), parkZ));
        geared(new Yard(level, player, RIDES.get(5).x(), parkZ));
        monster(new Yard(level, player, RIDES.get(6).x(), parkZ));
        hauler(new Yard(level, player, RIDES.get(7).x(), parkZ));
        Shelf.build(level);
    }

    /** O carro simples, sem carvao, virado para o sul. */
    static void stalled(ServerLevel level, ServerPlayer player, int x, int z) {
        Yard y = new Yard(level, player, x, z);
        car(y);
        level.removeBlockEntity(y.at(3, 1, 1)); // sem derrubar o carvao no chao
        y.put(Blocks.AIR.defaultBlockState(), 3, 1, 1);
        y.put(state("vehicle_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3, 1, 1);
    }

    /** O carro simples com tres caixotes de carga. */
    private static void hauler(Yard y) {
        car(y);
        for (int[] at : new int[][] {{2, 0}, {2, -1}, {3, -1}}) {
            y.put("freight_crate", at[0], at[1], 2);
        }
    }

    /** Transmissao toda a mostra: motor, caixa de marchas, embreagem e uma correia ate o eixo de tras. */
    private static void geared(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
        }
        for (int back = 1; back <= 6; back++) {
            if (back != 3) {
                y.put("vehicle_frame", back, 0, 1);
            }
        }
        y.engine(Direction.EAST, 3, -1, 1);
        y.put(state("speed_controller").setValue(BlockStateProperties.FACING, Direction.EAST), 3, 0, 1);
        y.put(state("clutch").setValue(BlockStateProperties.FACING, Direction.EAST), 3, 1, 1);
        y.across("pulley", 3, 2, 1);
        y.across("pulley", 6, 2, 0);
        for (int left = -2; left <= 1; left++) {
            y.across("shaft", 6, left, 0);
        }
        for (int side : new int[] {-1, 1}) {
            y.wheel(0, 2 * side, 0);
            y.wheel(6, 3 * side, 0);
        }
        Showcase.belt(y.level(), y.player(), y.at(3, 2, 1), y.at(6, 2, 0), "mechanica:drive_belt");
    }

    /** Tracao atras por duas engrenagens; direcao na frente por barras. */
    private static void car(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 3, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        y.engine(Direction.EAST, 3, 1, 1);
        y.put("vehicle_frame", 1, 0, 1);
        y.put("vehicle_frame", 2, 0, 1);
        y.put("vehicle_frame", 3, -1, 1);
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.wheel(3, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 2, left, 1);
        }
    }

    /** Carro de formato livre, de blocos do jogo e cola: dois motores numa engrenagem pequena que gira uma grande. */
    private static void jeep(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        y.across("large_cogwheel", 4, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        for (int left : new int[] {-1, 1}) {
            y.across("shaft", 4, left, 0);
            y.engine(Direction.EAST, 3, left, 1);
        }
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
        }
        for (int left : new int[] {-2, 2}) {
            y.wheel(0, left, 0);
            y.wheel(4, left, 0);
        }
        for (int back = -1; back <= 5; back++) {
            for (int left = -2; left <= 2; left++) {
                boolean gears = left == 0 && (back == 0 || back == 4) || back == 3 && Math.abs(left) < 2;
                if (!gears) {
                    y.put(Blocks.SPRUCE_PLANKS.defaultBlockState(), back, left, 1);
                }
                if (Math.abs(left) == 2 || back == -1 || back == 5) {
                    y.put((back == 2 ? Blocks.GLASS : Blocks.RED_CONCRETE).defaultBlockState(), back, left, 2);
                }
            }
        }
        y.put(Blocks.BARREL.defaultBlockState(), 4, 1, 2);
        y.put(Blocks.HAY_BLOCK.defaultBlockState(), 4, -1, 2);
        y.glue(y.at(-1, -2, 0), y.at(5, 2, 2));
    }

    /** Quatro rodas grandes de mola macia e dois motores pesados; na frente, um degrau, uma escada e lombadas. */
    private static void monster(Yard y) {
        y.put(state("cockpit").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 0, 0, 3);
        y.put(state("vehicle_seat").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 1, 0, 3);
        y.put("steering_rod", 0, 0, 2);
        for (int left = -2; left <= 2; left++) {
            y.put("steering_rod", 0, left, 1);
            y.across(left == 0 ? "large_cogwheel" : "shaft", 5, left, 1);
        }
        y.across("cogwheel", 4, 0, 2);
        for (int left : new int[] {-1, 1}) {
            y.put(state("heavy_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 4, left, 2);
            if (y.level().getBlockEntity(y.at(4, left, 2)) instanceof Operable tank) {
                tank.useItem(new ItemStack(Items.COAL_BLOCK, 50), y.player());
            }
            for (int back : new int[] {0, 5}) {
                y.put(state("vehicle_wheel").setValue(BlockStateProperties.HORIZONTAL_FACING, left < 0 ? Direction.WEST : Direction.EAST)
                        .setValue(WheelBlock.TIRE, 2).setValue(WheelBlock.SPRING, 1), back, 3 * left, 1);
            }
            for (int back : new int[] {0, 1, 2, 3, 5, 6}) {
                y.put("vehicle_frame", back, left, 2);
            }
            for (int back = 2; back <= 6; back++) {
                y.put(Blocks.YELLOW_CONCRETE.defaultBlockState(), back, left, 3);
            }
        }
        for (int back = 1; back <= 3; back++) {
            y.put("vehicle_frame", back, 0, 2);
        }
        for (int back = 3; back <= 6; back++) {
            y.put(Blocks.BLACK_CONCRETE.defaultBlockState(), back, 0, 3);
        }
        y.glue(y.at(0, -1, 2), y.at(6, 1, 3));
        for (int left = -5; left <= 5; left++) {
            for (int ahead = 14; ahead <= 60; ahead++) {
                int high = ahead <= 18 ? 1 : ahead < 26 ? 0 : ahead <= 30 ? 1 : ahead <= 36 ? 2 : 0;
                for (int up = 0; up < high; up++) {
                    y.put(Blocks.STONE_BRICKS.defaultBlockState(), -ahead, left, up);
                }
                if (ahead > 42 && ahead % 6 == 0) {
                    y.put(Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), -ahead, left, 0);
                }
            }
        }
    }

    private static void helicopter(Yard y) {
        y.cabin();
        for (int back = 0; back < 4; back++) {
            y.put("vehicle_frame", back, 0, 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.put("vehicle_frame", 0, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 3, left, 0);
            y.put("vehicle_frame", 3, left, 1);
        }
        y.engine(3, 2);
        y.joint(Direction.NORTH, Direction.UP, 2, 0, 2);
        y.along("shaft", Direction.Axis.Y, 2, 0, 3);
        y.propeller(Direction.UP, 2, 2, 0, 4);
        y.propeller(Direction.UP, 2, 2, 0, 5);
    }

    private static void airplane(Yard y) {
        y.cabin();
        for (int back = 0; back < 8; back++) { // a espinha do aviao leva os comandos do painel ate a cauda
            y.put("steering_rod", back, 0, 1);
        }
        for (int i = 1; i <= 3; i++) {
            y.put("steering_rod", 3, i, 1);
            y.put("steering_rod", 3, -i, 1);
        }
        y.engine(-1, 1);
        y.propeller(Direction.SOUTH, 1, -2, 0, 1);
        for (int side : new int[] {-1, 1}) {
            for (int i = 1; i <= 5; i++) {
                y.foil("wing", false, 1, side * i, 1);
                y.foil("wing", false, 2, side * i, 1);
                if (i >= 4) {
                    y.foil("control_surface", false, 3, side * i, 1);
                }
            }
            y.foil("control_surface", false, 7, side, 1);
            y.foil("control_surface", false, 7, 2 * side, 1);
            y.wheel(1, side, 0);
        }
        y.foil("control_surface", true, 7, 0, 2);
        y.foil("control_surface", true, 7, 0, 3);
        y.wheel(6, 0, 0);
    }

    private static void airship(Yard y) {
        y.cabin();
        y.put("vehicle_frame", 0, 0, 1);
        y.put("vehicle_frame", 1, 0, 1);
        y.put("vehicle_frame", 2, 0, 2);
        // um motor atravessado gira as duas dos lados e, por um par de engrenagens, a de baixo
        y.engine(Direction.EAST, 3, 0, 1);
        y.across("cogwheel", 3, 1, 1);
        y.across("cogwheel", 2, 1, 1);
        y.across("shaft", 3, -1, 1);
        y.joint(Direction.EAST, Direction.DOWN, 2, 0, 1);
        y.propeller(Direction.UP, 0, 2, 0, 0);
        for (int left : new int[] {-2, 2}) {
            y.joint(left < 0 ? Direction.EAST : Direction.WEST, Direction.SOUTH, 3, left, 1);
            y.propeller(Direction.SOUTH, 0, 2, left, 1);
        }
        for (int left = -4; left <= 4; left++) {
            for (int up = 3; up <= 11; up++) {
                for (int back = -6; back <= 9; back++) {
                    if (Math.abs(left) == 4 || up == 3 || up == 11 || back == -6 || back == 9) {
                        y.put("envelope", back, left, up);
                    }
                }
            }
        }
        if (y.level().getBlockEntity(y.at(0, 0, 2)) instanceof Operable cockpit) {
            cockpit.useItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "hydrogen_cylinder")), 16), y.player());
        }
    }
}
