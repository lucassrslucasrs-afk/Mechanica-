package com.mechanica.showcase;

import static com.mechanica.decoration.DecoBlocks.*;

import com.mechanica.decoration.DecoAxisBlock;
import com.mechanica.decoration.DecoFacingBlock;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Com [vitrine] [deco] na mensagem do envio: monta uma fabrica, uma rua e um celeiro so com blocos de decoracao e da uma volta fotografando. */
final class DecoTour {
    private static final int SETTLE = 120;
    private static final int FRAMES = 24;
    private static final int GAP = 3;

    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int frame;
    private int since;
    private BlockPos o;
    private List<Vec3[]> close;

    DecoTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(-8, 0, 10);
            BlockPos at = o;
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), at));
            close = List.of(
                    new Vec3[] {Vec3.atCenterOf(o.offset(4, 3, -4)), Vec3.atCenterOf(o.offset(3, 1, 4))},
                    new Vec3[] {Vec3.atCenterOf(o.offset(9, 3, -6)), Vec3.atCenterOf(o.offset(9, 0, 3))},
                    new Vec3[] {Vec3.atCenterOf(o.offset(17, 3, -3)), Vec3.atCenterOf(o.offset(14, 1, 3))},
                    new Vec3[] {Vec3.atCenterOf(o.offset(9, 2, -9)), Vec3.atCenterOf(o.offset(9, 0, -3))});
            return true;
        }
        if (tick < SETTLE) {
            return true;
        }
        Vec3 center = Vec3.atCenterOf(o.offset(9, 1, 3));
        if (frame < FRAMES) { // uma volta inteira em volta da cena
            if (since == 0) {
                double a = Math.PI + 2 * Math.PI * frame / FRAMES;
                Vec3 eye = center.add(Math.sin(a) * 17, 9, Math.cos(a) * 17);
                teleport(game, eye);
            }
            since++;
            if (since == 2) {
                game.player.lookAt(EntityAnchorArgument.Anchor.EYES, center);
            }
            if (since == 2 + GAP) {
                camera.accept(game, String.format("deco_volta_%02d", frame));
                frame++;
                since = 0;
            }
            return true;
        }
        int shot = frame - FRAMES;
        if (shot >= close.size()) {
            return false;
        }
        Vec3[] s = close.get(shot);
        if (since == 0) {
            teleport(game, s[0]);
        }
        since++;
        if (since == 3) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, s[1]);
        }
        if (since == 12) {
            camera.accept(game, String.format("deco_perto_%d", shot));
            frame++;
            since = 0;
        }
        return true;
    }

    private static void teleport(Minecraft game, Vec3 eye) {
        game.getSingleplayerServer().execute(() -> {
            ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 30.0F);
        });
    }

    // ---------- montagem ----------

    private static BlockState s(DeferredBlock<? extends Block> b) {
        return b.get().defaultBlockState();
    }

    private static BlockState slab(DeferredBlock<? extends Block> b, SlabType t) {
        return s(b).setValue(SlabBlock.TYPE, t);
    }

    private static BlockState stairs(DeferredBlock<? extends Block> b, Direction f) {
        return s(b).setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.BOTTOM);
    }

    private static void put(ServerLevel level, BlockPos o, int x, int y, int z, BlockState state) {
        BlockPos p = o.offset(x, y, z);
        level.setBlock(p, Block.updateFromNeighbourShapes(state, level, p), Block.UPDATE_ALL);
    }

    private static void build(ServerLevel l, BlockPos o) {
        // chao de concreto e ladrilho
        for (int x = -1; x <= 19; x++) {
            for (int z = -3; z <= 8; z++) {
                put(l, o, x, -1, z, s(x >= 7 && x <= 11 ? ASPHALT : x < 7 ? CONCRETE_TILES : REINFORCED_PLANKS));
            }
        }
        for (int z = -3; z <= 8; z++) {
            put(l, o, 9, -1, z, s(ASPHALT_LINE).setValue(DecoAxisBlock.AXIS, Direction.Axis.Z));
        }
        for (int x = 7; x <= 11; x++) {
            put(l, o, x, -1, -2, s(ASPHALT_CROSSING).setValue(DecoAxisBlock.AXIS, Direction.Axis.X));
        }
        // fabrica: parede de tijolo com janelas, lado de fuligem com respiros, vigas nos cantos
        for (int y = 0; y <= 4; y++) {
            for (int x = 0; x <= 6; x++) {
                boolean window = y >= 1 && y <= 2 && (x == 2 || x == 4);
                put(l, o, x, y, 7, s(window ? REINFORCED_GLASS : INDUSTRIAL_BRICKS));
            }
            for (int z = 1; z <= 6; z++) {
                put(l, o, 0, y, z, s(y == 2 && z % 2 == 0 ? VENT_GRILLE : SOOTY_BRICKS));
            }
            put(l, o, 0, y, 0, s(STEEL_BEAM));
            put(l, o, 6, y, 0, s(STEEL_BEAM));
            put(l, o, 6, y, 6, s(PIPE_COLUMN));
        }
        for (int x = 0; x <= 6; x++) {
            put(l, o, x, 5, 7, s(INDUSTRIAL_BRICKS_WALL));
            put(l, o, x, 5, 0, s(STEEL_BEAM).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        // passarela de grade com guarda-corpo
        for (int x = 1; x <= 5; x++) {
            put(l, o, x, 2, 6, slab(STEEL_GRATE_SLAB, SlabType.TOP));
            put(l, o, x, 2, 5, slab(STEEL_GRATE_SLAB, SlabType.TOP));
            put(l, o, x, 3, 4, s(STEEL_RAILING));
        }
        put(l, o, 3, 1, 6, s(GAUGE_PANEL).setValue(DecoFacingBlock.FACING, Direction.NORTH));
        put(l, o, 3, 4, 3, s(FACTORY_LAMP));
        put(l, o, 6, 3, 1, s(WARNING_LAMP));
        // piso de chapa com faixa de perigo e tambores
        for (int x = 1; x <= 5; x++) {
            put(l, o, x, -1, 2, s(HAZARD_STRIPES));
            put(l, o, x, -1, 1, s(TREAD_PLATE));
        }
        put(l, o, 1, 0, 3, s(OIL_DRUM));
        put(l, o, 1, 0, 4, s(OIL_DRUM));
        put(l, o, 1, 1, 4, s(OIL_DRUM));
        put(l, o, 2, 0, 4, s(RIVETED_STEEL));
        put(l, o, 2, 1, 4, stairs(RIVETED_STEEL_STAIRS, Direction.SOUTH));
        put(l, o, 5, 0, 4, s(RUSTY_STEEL));
        put(l, o, 4, 0, 4, s(COPPER_SHEET));
        put(l, o, 4, 1, 4, slab(PATINA_COPPER_SHEET_SLAB, SlabType.BOTTOM));
        // na rua, um carro de chapa pintada, grade cromada e banco estofado
        for (int z = 1; z <= 4; z++) {
            put(l, o, 8, 0, z, s(RED_PAINTED_SHEET));
            put(l, o, 10, 0, z, s(RED_PAINTED_SHEET));
            put(l, o, 9, 0, z, z == 1 ? s(RADIATOR_GRILLE).setValue(DecoFacingBlock.FACING, Direction.NORTH) : s(z == 4 ? RED_PAINTED_SHEET : UPHOLSTERY));
        }
        put(l, o, 8, 1, 1, slab(CHROME_BLOCK_SLAB, SlabType.BOTTOM));
        put(l, o, 9, 1, 1, slab(CHROME_BLOCK_SLAB, SlabType.BOTTOM));
        put(l, o, 10, 1, 1, slab(CHROME_BLOCK_SLAB, SlabType.BOTTOM));
        for (int x = 8; x <= 10; x++) {
            put(l, o, x, 1, 3, s(REINFORCED_GLASS_PANE));
            put(l, o, x, 2, 4, slab(RED_PAINTED_SHEET_SLAB, SlabType.BOTTOM));
            put(l, o, x, 1, 4, s(RED_PAINTED_SHEET));
        }
        // celeiro de tabua vermelha com telhado de zinco, cerca e caixotes
        for (int y = 0; y <= 2; y++) {
            for (int x = 13; x <= 18; x++) {
                put(l, o, x, y, 7, s(BARN_PLANKS));
            }
            for (int z = 3; z <= 6; z++) {
                put(l, o, 18, y, z, s(BARN_PLANKS));
            }
        }
        for (int x = 13; x <= 18; x++) {
            for (int z = 3; z <= 7; z++) {
                put(l, o, x, 3, z, z == 7 || z == 3 ? stairs(CORRUGATED_IRON_STAIRS, z == 7 ? Direction.SOUTH : Direction.NORTH) : s(CORRUGATED_IRON));
            }
        }
        for (int x = 12; x <= 18; x++) {
            put(l, o, x, 0, -2, s(STEEL_FENCE));
        }
        for (int z = -2; z <= 2; z++) {
            put(l, o, 12, 0, z, s(STEEL_FENCE));
        }
        put(l, o, 14, 0, 5, s(WOODEN_CRATE));
        put(l, o, 15, 0, 5, s(WOODEN_CRATE));
        put(l, o, 14, 1, 5, s(WOODEN_CRATE));
        put(l, o, 16, 0, 6, s(FEED_SACKS));
        put(l, o, 17, 0, 6, s(FEED_SACKS));
        put(l, o, 13, 0, 0, stairs(REINFORCED_PLANKS_STAIRS, Direction.EAST));
        // todas as dezesseis chapas pintadas na frente
        List<DeferredBlock<? extends Block>> colors = List.of(WHITE_PAINTED_SHEET, ORANGE_PAINTED_SHEET, MAGENTA_PAINTED_SHEET, LIGHT_BLUE_PAINTED_SHEET,
                YELLOW_PAINTED_SHEET, LIME_PAINTED_SHEET, PINK_PAINTED_SHEET, GRAY_PAINTED_SHEET, LIGHT_GRAY_PAINTED_SHEET, CYAN_PAINTED_SHEET,
                PURPLE_PAINTED_SHEET, BLUE_PAINTED_SHEET, BROWN_PAINTED_SHEET, GREEN_PAINTED_SHEET, RED_PAINTED_SHEET, BLACK_PAINTED_SHEET);
        for (int i = 0; i < colors.size(); i++) {
            put(l, o, 1 + i, 0, -4, s(colors.get(i)));
        }
        // um muro de cada pedra
        for (int x = -1; x <= 5; x++) {
            put(l, o, x, 0, -3, s(x < 2 ? CONCRETE_BLOCK_WALL : SOOTY_BRICKS_WALL));
        }
        put(l, o, 6, 0, -3, s(ASPHALT_SLAB));
        put(l, o, 6, 0, -2, s(WARNING_STRIPES));
    }
}
