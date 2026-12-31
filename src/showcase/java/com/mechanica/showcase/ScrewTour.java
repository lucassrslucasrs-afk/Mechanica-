package com.mechanica.showcase;

import com.mechanica.registry.ModBlocks;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Com [helice] na mensagem do envio: a helice de navio fora d'agua, presa numa popa, fotografada de tres lados. */
final class ScrewTour {
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int shot;
    private int since;
    private BlockPos o;
    private List<Vec3> eyes;

    ScrewTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(0, 4, 12);
            BlockPos at = o;
            game.getSingleplayerServer().execute(() -> {
                var l = game.getSingleplayerServer().overworld();
                for (int x = -2; x <= 2; x++) {
                    for (int y = -1; y <= 1; y++) {
                        for (int z = 1; z <= 4; z++) {
                            l.setBlockAndUpdate(at.offset(x, y, z), Blocks.BLACK_CONCRETE.defaultBlockState());
                        }
                    }
                }
                l.setBlockAndUpdate(at, ModBlocks.SHIP_SCREW.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
                // rotor gigante parado no chao, ao lado
                l.setBlockAndUpdate(at.offset(16, -3, 6), ModBlocks.ROTOR_HUB.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP)
                        .setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADES, 6).setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADE, com.mechanica.structures.vehicle.RotorSpec.Blade.GIANT.ordinal()));
            });
            eyes = List.of(Vec3.atCenterOf(o.offset(-6, 1, -7)), Vec3.atCenterOf(o.offset(7, 0, -4)), Vec3.atCenterOf(o.offset(0, 0, -9)), Vec3.atCenterOf(o.offset(16, 10, -14)));
            return true;
        }
        if (tick < 100) {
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
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(shot == 3 ? o.offset(16, -3, 6) : o));
        }
        if (since == 14) {
            camera.accept(game, "helice_navio_" + shot);
            shot++;
            since = 0;
        }
        return true;
    }
}
