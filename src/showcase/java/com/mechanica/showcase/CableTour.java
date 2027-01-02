package com.mechanica.showcase;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Com [cabo] na mensagem: um portico de pedra com tres caixotes de tabua montados, um no cabo, um na mola e um no guincho; e um
 * cabo frouxo entre dois postes. Fotos antes e depois do guincho enrolar.
 */
final class CableTour {
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int shot;
    private int since;
    private BlockPos o;
    private List<Vec3> eyes;
    private List<String> names;

    CableTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static void crate(ServerLevel l, BlockPos corner) {
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 2; z++) {
                    l.setBlockAndUpdate(corner.offset(x, y, z), Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
        }
        l.setBlockAndUpdate(corner.offset(0, 2, 0), ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    private static Tether.End w(BlockPos p) {
        return Tether.End.world(LevelStructureView.toGridPos(p));
    }

    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(0, 0, 10);
            BlockPos at = o;
            game.getSingleplayerServer().execute(() -> {
                ServerLevel l = game.getSingleplayerServer().overworld();
                StructureManager m = StructureManager.get(l);
                for (int x = -2; x <= 10; x++) {
                    l.setBlockAndUpdate(at.offset(x, 8, 0), Blocks.STONE_BRICKS.defaultBlockState());
                }
                for (int y = 0; y < 8; y++) {
                    l.setBlockAndUpdate(at.offset(-2, y, 0), Blocks.STONE_BRICKS.defaultBlockState());
                    l.setBlockAndUpdate(at.offset(10, y, 0), Blocks.STONE_BRICKS.defaultBlockState());
                }
                BlockPos[] tops = {at.offset(0, 7, 0), at.offset(4, 7, 0), at.offset(7, 8, 0)};
                l.setBlockAndUpdate(tops[0], ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
                l.setBlockAndUpdate(tops[1], ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
                l.setBlockAndUpdate(tops[2], ModBlocks.WINCH.get().defaultBlockState());
                crate(l, at.offset(0, 2, 0));
                crate(l, at.offset(4, 2, 0));
                crate(l, at.offset(7, 0, 0)); // longe do pilar: encostado, a montagem levaria o portico junto
                m.link(TetherKind.CABLE, w(tops[0]), w(at.offset(0, 4, 0)));
                m.link(TetherKind.SPRING, w(tops[1]), w(at.offset(4, 4, 0)));
                m.link(TetherKind.CABLE, w(tops[2]), w(at.offset(7, 2, 0)));
                for (int x : new int[] {0, 4, 7}) {
                    var r = m.assemble(SelectionRequest.of(LevelStructureView.toGridPos(at.offset(x, x == 7 ? 0 : 2, 0)), SelectionMode.CONNECTED,
                            StructureLimits.of(MechanicaConfig.serverSettings())));
                    com.mechanica.Mechanica.LOGGER.info("[vitrine] caixote {}: {}", x, r.status());
                }
                // cabo frouxo entre dois postes
                for (int y = 0; y < 3; y++) {
                    l.setBlockAndUpdate(at.offset(0, y, 7), Blocks.SPRUCE_LOG.defaultBlockState());
                    l.setBlockAndUpdate(at.offset(8, y, 7), Blocks.SPRUCE_LOG.defaultBlockState());
                }
                l.setBlockAndUpdate(at.offset(0, 3, 7), ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
                l.setBlockAndUpdate(at.offset(8, 3, 7), ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
                Tether sag = m.link(TetherKind.CABLE, w(at.offset(0, 3, 7)), w(at.offset(8, 3, 7)), 10.0);
                com.mechanica.Mechanica.LOGGER.info("[vitrine] cabo frouxo {}", sag != null);
            });
            eyes = List.of(Vec3.atCenterOf(o.offset(4, 5, -12)), Vec3.atCenterOf(o.offset(-6, 3, -7)), Vec3.atCenterOf(o.offset(4, 5, -12)), Vec3.atCenterOf(o.offset(13, 6, -5)),
                    Vec3.atCenterOf(o.offset(4, 6, 16)));
            names = List.of("cabos_frente", "cabos_lado", "cabos_guincho_depois", "cabos_mola", "cabos_frouxo");
            return true;
        }
        if (tick < 120) {
            return true;
        }
        if (shot == 2 && since == 0 && tick < 240) { // o guincho enrola 2 m
            BlockPos top = o.offset(7, 8, 0);
            int now = tick;
            game.getSingleplayerServer().execute(() -> {
                StructureManager m = StructureManager.get(game.getSingleplayerServer().overworld());
                double pull = m.winch(LevelStructureView.toGridPos(top), 10.0, 0.05);
                if (now % 20 == 0) {
                    com.mechanica.Mechanica.LOGGER.info("[vitrine] guincho {} N {}", pull, m.debugTethers());
                }
            });
            return true;
        }
        if (shot >= eyes.size()) {
            return false;
        }
        Vec3 eye = eyes.get(shot);
        if (since == 0) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 0.0F);
            });
        }
        since++;
        if (since == 4) {
            Vec3 look = switch (shot) {
                case 3 -> Vec3.atCenterOf(o.offset(4, 4, 0));
                case 4 -> Vec3.atCenterOf(o.offset(4, 2, 7));
                default -> Vec3.atCenterOf(o.offset(4, 4, 0));
            };
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, look);
        }
        if (since == 14) {
            camera.accept(game, names.get(shot));
            shot++;
            since = 0;
        }
        return true;
    }
}
