package com.mechanica.showcase;

import com.mechanica.client.industrial.IndustrialPanelScreen;
import com.mechanica.electrical.minecraft.EnergyCoreBlock;
import com.mechanica.electrical.minecraft.EnergyCoreBlockEntity;
import com.mechanica.industrial.core.CorePart;
import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.IndustrialController;
import com.mechanica.industrial.minecraft.IndustrialPanelBlock;
import com.mechanica.industrial.minecraft.IndustrialPanelNetwork;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Com [painel] na mensagem do envio: monta uma celula de hidrogenio com painel, abre a tela e fotografa. */
final class PanelTour {
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private BlockPos controller;

    PanelTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            controller = game.player.blockPosition().offset(4, 0, 0);
            BlockPos at = controller;
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), at));
        }
        if (tick == 20) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(controller.east()));
        }
        if (tick == 160) {
            camera.accept(game, "painel_mundo");
        }
        if (tick == 170) {
            open(game);
        }
        if (tick == 230) {
            camera.accept(game, "painel_1");
            BlockPos at = controller;
            game.getSingleplayerServer().execute(() -> {
                if (game.getSingleplayerServer().overworld().getBlockEntity(at) instanceof IndustrialController c) {
                    c.command(IndustrialController.Command.POWER, 0.5);
                }
            });
        }
        if (tick == 330) {
            camera.accept(game, "painel_2");
            BlockPos at = controller;
            game.getSingleplayerServer().execute(() -> {
                if (game.getSingleplayerServer().overworld().getBlockEntity(at) instanceof IndustrialController c) {
                    c.command(IndustrialController.Command.OFF, 0.0);
                }
            });
        }
        if (tick == 420) {
            camera.accept(game, "painel_3");
            game.setScreen(null);
            return false;
        }
        return true;
    }

    private void open(Minecraft game) {
        BlockPos at = controller;
        game.getSingleplayerServer().execute(() -> {
            if (game.getSingleplayerServer().overworld().getBlockEntity(at) instanceof IndustrialController c) {
                IndustrialPanelNetwork.View view = new IndustrialPanelNetwork.View(at, true, c.panel());
                game.execute(() -> IndustrialPanelScreen.receive(view));
            }
        });
    }

    private static void build(ServerLevel level, BlockPos c) {
        level.setBlockAndUpdate(c, ModBlocks.ENERGY_CORE.get().defaultBlockState().setValue(EnergyCoreBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(c.south(), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(c.south(2), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(c.above(), ModBlocks.INDUSTRIAL_PANEL.get().defaultBlockState().setValue(IndustrialPanelBlock.FACING, Direction.WEST));
        for (int i = 1; i <= 2; i++) {
            BlockPos cell = c.east(i);
            level.setBlockAndUpdate(cell, part(CorePart.HYDROGEN_CORE));
            level.setBlockAndUpdate(cell.above(), part(CorePart.CHAMBER));
            level.setBlockAndUpdate(cell.below(), part(i == 1 ? CorePart.CONVERTER : CorePart.MONITOR));
            level.setBlockAndUpdate(cell.north(), part(CorePart.COOLING));
        }
        level.setBlockAndUpdate(c.east(3), part(CorePart.FEED));
        if (level.getBlockEntity(c) instanceof EnergyCoreBlockEntity core) {
            core.fuel().insertItem(0, new ItemStack(ModItems.HYDROGEN_CYLINDER.get(), 16), false);
        }
    }

    private static net.minecraft.world.level.block.state.BlockState part(CorePart p) {
        return ModBlocks.CORE_PARTS.get(p).get().defaultBlockState();
    }
}
