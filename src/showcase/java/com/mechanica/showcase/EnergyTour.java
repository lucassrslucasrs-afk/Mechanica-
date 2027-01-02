package com.mechanica.showcase;

import com.mechanica.electrical.minecraft.BatteryBankBlockEntity;
import com.mechanica.electrical.minecraft.BatteryBankNetwork;
import com.mechanica.electrical.minecraft.LevelWires;
import com.mechanica.electrical.minecraft.WindTurbineBlock;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.industrial.minecraft.WindmillBlock;
import com.mechanica.registry.ModBlocks;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * Com [energia] na mensagem: moinho de vento com cauda, turbina eolica na torre, campo de paineis com rastreadores, postes com
 * cabo aereo ate uma casa de lampadas, central de baterias, cabos novos e um cabo de sinal. Fotos de varios lados e a tela da
 * central.
 */
final class EnergyTour {
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int shot;
    private int since;
    private BlockPos o;
    private List<Vec3> eyes;
    private List<Vec3> looks;
    private List<String> names;

    EnergyTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static void set(ServerLevel l, BlockPos p, net.minecraft.world.level.block.state.BlockState s) {
        l.setBlockAndUpdate(p, s);
    }

    private void build(ServerLevel l) {
        l.setDayTime(5000);
        l.setWeatherParameters(12000, 0, false, false);
        // moinho de vento numa torre de tabuas, com anemometro ao lado
        for (int y = 0; y < 6; y++) {
            set(l, o.offset(-10, y, 0), Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        }
        set(l, o.offset(-10, 6, 0), ModBlocks.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH).setValue(WindmillBlock.SAILS, 4).setValue(WindmillBlock.TAIL, true));
        set(l, o.offset(-10, 0, -2), Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        set(l, o.offset(-10, 1, -2), ModBlocks.ANEMOMETER.get().defaultBlockState());
        // turbina eolica
        for (int y = 0; y < 9; y++) {
            set(l, o.offset(0, y, 6), ModBlocks.WIND_TOWER.get().defaultBlockState());
        }
        set(l, o.offset(0, 9, 6), ModBlocks.WIND_TURBINE.get().defaultBlockState().setValue(WindTurbineBlock.FACING, Direction.NORTH).setValue(WindTurbineBlock.BLADES, 3).setValue(WindTurbineBlock.BLADE, 1));
        // campo de paineis e rastreadores
        for (int x = 4; x < 8; x++) {
            for (int z = 0; z < 3; z++) {
                set(l, o.offset(x, 0, z), ModBlocks.SOLAR_PANEL.get().defaultBlockState());
            }
        }
        set(l, o.offset(8, 0, 0), ModBlocks.SOLAR_TRACKER.get().defaultBlockState());
        set(l, o.offset(8, 0, 2), ModBlocks.SOLAR_TRACKER.get().defaultBlockState());
        set(l, o.offset(8, 0, 1), ModBlocks.SOLAR_PANEL.get().defaultBlockState());
        // poste no campo e poste na casa de lampadas, com cabo aereo
        set(l, o.offset(4, 0, 3), ModBlocks.WOODEN_POLE.get().defaultBlockState());
        set(l, o.offset(4, 1, 3), ModBlocks.WOODEN_POLE.get().defaultBlockState());
        set(l, o.offset(4, 2, 3), ModBlocks.WOODEN_POLE.get().defaultBlockState());
        set(l, o.offset(14, 0, 3), ModBlocks.STEEL_POLE.get().defaultBlockState());
        set(l, o.offset(14, 1, 3), ModBlocks.STEEL_POLE.get().defaultBlockState());
        set(l, o.offset(14, 2, 3), ModBlocks.STEEL_POLE.get().defaultBlockState());
        for (int x = 14; x < 17; x++) {
            set(l, o.offset(x, 0, 4), ModBlocks.ELECTRIC_LAMP.get().defaultBlockState());
        }
        LevelWires.get(l).span(l, o.offset(4, 2, 3), o.offset(14, 2, 3), 10.5);
        // central de baterias
        set(l, o.offset(-4, 0, 3), ModBlocks.BATTERY_BANK.get().defaultBlockState().setValue(com.mechanica.electrical.minecraft.BatteryBankBlock.FACING, Direction.NORTH));
        set(l, o.offset(-3, 0, 3), ModBlocks.BATTERIES.get(BatteryTier.BASIC).get().defaultBlockState());
        set(l, o.offset(-2, 0, 3), ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get().defaultBlockState());
        set(l, o.offset(-3, 1, 3), ModBlocks.BATTERIES.get(BatteryTier.BASIC).get().defaultBlockState());
        // cabos novos lado a lado e o cabo de sinal
        for (int x = -6; x < -1; x++) {
            set(l, o.offset(x, 0, -3), ModBlocks.THIN_CABLE.get().defaultBlockState());
            set(l, o.offset(x, 0, -4), ModBlocks.ELECTRIC_CABLE.get().defaultBlockState());
            set(l, o.offset(x, 0, -5), ModBlocks.ARMORED_CABLE.get().defaultBlockState());
            set(l, o.offset(x, 0, -6), ModBlocks.HIGH_VOLTAGE_CABLE.get().defaultBlockState());
        }
        set(l, o.offset(-7, 0, -8), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.EAST).setValue(LeverBlock.POWERED, true));
        for (int x = -6; x < -1; x++) {
            set(l, o.offset(x, 0, -8), ModBlocks.SIGNAL_CABLE.get().defaultBlockState());
        }
        set(l, o.offset(-1, 0, -8), Blocks.REDSTONE_LAMP.defaultBlockState());
        set(l, o.offset(-1, 0, -7), ModBlocks.ENERGY_METER.get().defaultBlockState());
    }

    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(0, 0, 12);
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld()));
            eyes = List.of(Vec3.atCenterOf(o.offset(2, 8, -14)), Vec3.atCenterOf(o.offset(-16, 7, -6)), Vec3.atCenterOf(o.offset(6, 4, -6)), Vec3.atCenterOf(o.offset(9, 5, 12)),
                    Vec3.atCenterOf(o.offset(-4, 3, -12)), Vec3.atCenterOf(o.offset(-4, 2, 0)));
            looks = List.of(Vec3.atCenterOf(o.offset(0, 4, 3)), Vec3.atCenterOf(o.offset(-10, 5, 0)), Vec3.atCenterOf(o.offset(6, 0, 1)), Vec3.atCenterOf(o.offset(9, 2, 3)),
                    Vec3.atCenterOf(o.offset(-4, 0, -6)), Vec3.atCenterOf(o.offset(-4, 0, 3)));
            names = List.of("energia_geral", "energia_moinho", "energia_paineis", "energia_postes", "energia_cabos", "energia_central");
            return true;
        }
        if (tick < 160) {
            return true;
        }
        if (shot >= eyes.size()) {
            if (since == 0) {
                BlockPos bank = o.offset(-4, 0, 3);
                game.getSingleplayerServer().execute(() -> {
                    if (game.getSingleplayerServer().overworld().getBlockEntity(bank) instanceof BatteryBankBlockEntity be) {
                        BatteryBankBlockEntity.Report r = be.reading();
                        game.execute(() -> com.mechanica.client.electrical.BatteryBankScreen.receive(new BatteryBankNetwork.View(bank, true, r)));
                    }
                });
            }
            since++;
            if (since == 20) {
                camera.accept(game, "energia_tela_central");
                return false;
            }
            return true;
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
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, looks.get(shot));
        }
        if (since == 16) {
            camera.accept(game, names.get(shot));
            shot++;
            since = 0;
        }
        return true;
    }
}
