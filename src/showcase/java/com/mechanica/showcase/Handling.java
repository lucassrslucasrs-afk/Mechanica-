package com.mechanica.showcase;

import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.entity.StructureEntity;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Pega, ergue, arrasta e empurra corpos com o mouse, como um jogador; depois empurra um carro sem carvao. */
final class Handling {
    private static final int GROUND = -60;
    private static final int X = -74;
    private static final int Z = 60;
    private static final int FRAME_TICKS = 2;

    private final BiConsumer<Minecraft, String> camera;
    private int tick;

    Handling(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static void server(Minecraft game, java.util.function.BiConsumer<ServerLevel, ServerPlayer> task) {
        game.getSingleplayerServer().execute(() -> {
            ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            task.accept(player.serverLevel(), player);
        });
    }

    private static void glue(ServerLevel level, ServerPlayer player, BlockPos a, BlockPos b) {
        ItemStack glue = new ItemStack(ModItems.STRONG_GLUE.get());
        for (BlockPos p : List.of(a, b)) {
            glue.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        }
    }

    private static void click(ServerLevel level, ServerPlayer player, BlockPos p) {
        level.getBlockState(p).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), Block.UPDATE_ALL);
    }

    /** Uma caixa de madeira e um bloco de pedra, cada um com o nucleo dele. */
    private static void build(ServerLevel level, ServerPlayer player) {
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int i = 0; i < 2; i++) {
            BlockPos core = new BlockPos(X + 4 * i, GROUND, Z);
            set(level, core, ModBlocks.PHYSICS_CORE.get().defaultBlockState());
            set(level, core.above(), (i == 0 ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS).defaultBlockState());
            if (i == 1) {
                set(level, core.above(2), Blocks.STONE_BRICKS.defaultBlockState());
            }
            glue(level, player, core, core.above(1 + i));
            click(level, player, core);
        }
    }

    private static void stand(Minecraft game, double x, double z, float yaw, float pitch) {
        server(game, (level, player) -> {
            player.stopRiding();
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.connection.teleport(x, GROUND, z, yaw, pitch);
        });
    }

    private static void use(Minecraft game, boolean down) {
        if (down) {
            KeyMapping.click(game.options.keyUse.getKey());
        }
        game.options.keyUse.setDown(down);
    }

    private static void note(Minecraft game, String when) {
        for (var e : game.level.entitiesForRendering()) {
            if (e instanceof StructureEntity s && s.position().distanceTo(game.player.position()) < 12.0) {
                LogUtils.getLogger().info("[vitrine] mao, {}: corpo de {} kg em {}", when, s.replica() == null ? 0 : Math.round(s.replica().mass().massKg()), s.position());
            }
        }
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        tick++;
        game.options.setCameraType(CameraType.FIRST_PERSON);
        game.options.hideGui = false;
        if (tick == 1) {
            server(game, Handling::build);
        } else if (tick == 30) {
            stand(game, X + 0.5, Z + 3.0, 180.0F, 14.0F);
        } else if (tick == 80) {
            note(game, "caixa no chao");
            use(game, true);
        } else if (tick > 90 && tick <= 130) { // olha para cima devagar: a caixa sobe
            game.player.setXRot(14.0F - (tick - 90));
        } else if (tick > 130 && tick <= 170) { // e vira de lado com ela
            game.player.setYRot(180.0F - 1.5F * (tick - 130));
        } else if (tick == 175) {
            note(game, "caixa erguida");
            use(game, false);
        } else if (tick == 200) {
            stand(game, X + 4.5, Z + 3.0, 180.0F, 10.0F);
        } else if (tick == 240) {
            note(game, "pedra parada");
            use(game, true);
        } else if (tick > 250 && tick <= 310) {
            game.options.keyDown.setDown(true); // anda para tras puxando
        } else if (tick == 311) {
            game.options.keyDown.setDown(false);
            note(game, "pedra arrastada");
            use(game, false);
        } else if (tick == 330) {
            KeyMapping.click(game.options.keyAttack.getKey());
        } else if (tick == 350) {
            note(game, "pedra empurrada");
            server(game, (level, player) -> TestDrive.stalled(level, player, X + 14, Z));
        } else if (tick == 380) {
            server(game, (level, player) -> click(level, player, new BlockPos(X + 14, GROUND + 2, Z)));
        } else if (tick == 400) {
            stand(game, X + 14.5, Z - 6.2, 0.0F, 8.0F);
        } else if (tick == 440) {
            note(game, "carro sem carvao parado");
            use(game, true);
        } else if (tick > 445 && tick <= 560) {
            game.options.keyUp.setDown(true);
        } else if (tick == 561) {
            game.options.keyUp.setDown(false);
            use(game, false);
            note(game, "carro sem carvao empurrado");
        } else if (tick == 600) {
            note(game, "carro largado");
            game.options.hideGui = true;
            return false;
        }
        boolean filmed = tick > 80 && tick <= 180 || tick > 236 && tick <= 346 || tick > 440 && tick <= 570;
        if (filmed && tick % FRAME_TICKS == 0) {
            camera.accept(game, String.format("mao_%s_%02d", tick <= 180 ? "caixa" : tick <= 346 ? "pedra" : "carro", (tick <= 180 ? tick - 80 : tick <= 346 ? tick - 236 : tick - 440) / FRAME_TICKS));
        }
        return true;
    }
}
