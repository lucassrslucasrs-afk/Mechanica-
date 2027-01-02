package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.BatteryBankBlockEntity;
import com.mechanica.electrical.minecraft.BatteryBlockEntity;
import com.mechanica.electrical.minecraft.ElectricLampBlock;
import com.mechanica.electrical.minecraft.LevelWires;
import com.mechanica.electrical.storage.BatteryPolicy;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.industrial.minecraft.WindmillBlock;
import com.mechanica.industrial.minecraft.WindmillBlockEntity;
import com.mechanica.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Vento, sol, cabo aereo, cabo de sinal e central de baterias dentro do jogo. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RenewableGameTests {
    private RenewableGameTests() {}

    private static void noon(GameTestHelper helper) {
        helper.getLevel().setDayTime(6000);
        helper.getLevel().setWeatherParameters(6000, 0, false, false);
    }

    /** Painel ao sol do meio-dia acende uma lampada de 100 W encostada nele, e nunca da mais que 250 W. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void solarPanelLightsALampAtNoon(GameTestHelper helper) {
        noon(helper);
        BlockPos panel = new BlockPos(2, 1, 2);
        BlockPos lamp = new BlockPos(3, 1, 2);
        helper.setBlock(panel, ModBlocks.SOLAR_PANEL.get());
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        helper.runAfterDelay(80, () -> {
            LevelWires w = LevelWires.get(helper.getLevel());
            double watts = w.loadWatts(helper.absolutePos(lamp));
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 8, "a lampada nao acendeu: " + helper.getBlockState(lamp));
            helper.assertTrue(w.loadWatts(helper.absolutePos(lamp)) <= 260.0, "passou de 250 W: " + watts);
            helper.succeed();
        });
    }

    /** De noite o mesmo painel nao da nada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void solarPanelIsDarkAtNight(GameTestHelper helper) {
        BlockPos panel = new BlockPos(2, 1, 6);
        BlockPos lamp = new BlockPos(3, 1, 6);
        helper.setBlock(panel, ModBlocks.SOLAR_PANEL.get());
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        helper.runAfterDelay(5, () -> helper.getLevel().setDayTime(18000));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) == 0, "acesa de noite: " + helper.getBlockState(lamp));
            helper.getLevel().setDayTime(6000);
            helper.succeed();
        });
    }

    /** Dois postes longe, ligados por cabo aereo: o painel de um lado acende a lampada do outro. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void aerialCableCarriesPowerBetweenPoles(GameTestHelper helper) {
        noon(helper);
        BlockPos poleA = new BlockPos(1, 1, 1);
        BlockPos poleB = new BlockPos(7, 1, 7);
        BlockPos panel = new BlockPos(1, 1, 2);
        BlockPos lamp = new BlockPos(7, 1, 6);
        helper.setBlock(poleA, ModBlocks.WOODEN_POLE.get());
        helper.setBlock(poleB, ModBlocks.WOODEN_POLE.get());
        helper.setBlock(panel, ModBlocks.SOLAR_PANEL.get());
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        helper.runAfterDelay(40, () -> helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) == 0, "acendeu sem o cabo"));
        helper.runAfterDelay(41, () -> LevelWires.get(helper.getLevel()).span(helper.getLevel(), helper.absolutePos(poleA), helper.absolutePos(poleB), 8.8));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 8, "o cabo aereo nao levou: " + helper.getBlockState(lamp));
            LevelWires.get(helper.getLevel()).unspan(helper.getLevel(), helper.absolutePos(poleA));
            helper.succeed();
        });
    }

    /** Alavanca, cinco cabos de sinal e uma lampada de redstone: liga e desliga sem perder forca. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void signalCableCarriesALever(GameTestHelper helper) {
        BlockPos lever = new BlockPos(1, 1, 4);
        BlockPos lamp = new BlockPos(7, 1, 4);
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        for (int x = 2; x <= 6; x++) {
            helper.setBlock(new BlockPos(x, 1, 4), ModBlocks.SIGNAL_CABLE.get());
        }
        helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.EAST).setValue(LeverBlock.POWERED, true));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(helper.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "a lampada nao acendeu");
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 4)).getValue(BlockStateProperties.POWER) == 15, "perdeu forca no caminho");
            helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.EAST).setValue(LeverBlock.POWERED, false));
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(!helper.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "nao apagou");
            helper.succeed();
        });
    }

    /** A central acha as baterias encostadas e manda nelas; um sinal de redstone desliga o banco todo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void batteryBankCommandsItsBatteries(GameTestHelper helper) {
        BlockPos bank = new BlockPos(4, 1, 4);
        helper.setBlock(bank, ModBlocks.BATTERY_BANK.get());
        helper.setBlock(new BlockPos(5, 1, 4), ModBlocks.BATTERIES.get(BatteryTier.BASIC).get());
        helper.setBlock(new BlockPos(6, 1, 4), ModBlocks.BATTERIES.get(BatteryTier.BASIC).get());
        helper.setBlock(new BlockPos(6, 2, 4), ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get());
        helper.runAfterDelay(25, () -> {
            BatteryBankBlockEntity be = (BatteryBankBlockEntity) helper.getBlockEntity(bank);
            helper.assertTrue(be.reading().batteries() == 3, "achou " + be.reading().batteries() + " baterias");
            helper.assertTrue(be.reading().capacityJoules() > 0.0, "sem capacidade");
            helper.setBlock(new BlockPos(3, 1, 4), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(50, () -> {
            BatteryBankBlockEntity be = (BatteryBankBlockEntity) helper.getBlockEntity(bank);
            BatteryBlockEntity far = (BatteryBlockEntity) helper.getBlockEntity(new BlockPos(6, 2, 4));
            helper.assertTrue(be.reading().redstoneOff(), "o sinal nao desligou");
            helper.assertTrue(far.policy().mode() == BatteryPolicy.Mode.OFF, "a bateria do canto nao recebeu a ordem: " + far.policy());
            helper.succeed();
        });
    }

    /** Moinho com as velas batendo numa pedra nao gira; tirando a pedra, gira (se estiver ventando). */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void windmillSailsNeedRoom(GameTestHelper helper) {
        helper.getLevel().setWeatherParameters(0, 6000, true, true); // tempestade: vento forte, quase sempre acima da partida
        BlockPos mill = new BlockPos(4, 5, 4); // a sala tem chao em 1 e teto de barreira em 9: o disco de 3 blocos cabe entre eles
        for (int y = 2; y < 5; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.OAK_PLANKS);
        }
        helper.setBlock(mill, ModBlocks.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH).setValue(WindmillBlock.SAILS, 4));
        helper.setBlock(new BlockPos(6, 5, 3), Blocks.STONE); // no disco das velas, na frente
        helper.runAfterDelay(45, () -> {
            WindmillBlockEntity be = (WindmillBlockEntity) helper.getBlockEntity(mill);
            helper.assertTrue(be.blocked() && be.watts() == 0.0, "girou com a pedra no caminho: " + be.watts());
            helper.setBlock(new BlockPos(6, 5, 3), Blocks.AIR);
        });
        helper.runAfterDelay(90, () -> {
            WindmillBlockEntity be = (WindmillBlockEntity) helper.getBlockEntity(mill);
            boolean calm = be.air().speed() < 2.5;
            helper.assertTrue(!be.blocked(), "ainda bloqueado em " + be.blockedAt() + " (moinho em " + helper.absolutePos(mill) + ") por " + (be.blockedAt() == null ? "" : helper.getLevel().getBlockState(be.blockedAt())));
            helper.assertTrue(calm || be.watts() > 0.0, "ventando " + be.air().speed() + " m/s e sem potencia");
            helper.getLevel().setWeatherParameters(6000, 0, false, false);
            helper.succeed();
        });
    }
}
