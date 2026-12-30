package com.mechanica.gametest;

import static com.mechanica.gametest.MachineGameTests.at;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.AirfoilBlock;
import com.mechanica.structures.minecraft.VehiclePart;
import com.mechanica.structures.vehicle.VehicleBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Asas que se inclinam: diedro e cauda em V a partir dos blocos do mundo. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AviationGameTests {
    private AviationGameTests() {}

    /** Agachado com a mao vazia: reta, esquerda 22,5 e 45, direita 22,5 e 45, em pe, e volta; a superficie movel tambem. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void wingsTiltLeftRightAndStandUp(GameTestHelper helper) {
        for (var block : List.of(ModBlocks.WING.get(), ModBlocks.CONTROL_SURFACE.get())) {
            BlockState s = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            List<Double> seen = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                helper.setBlock(at(2), s);
                BlockState placed = helper.getBlockState(at(2));
                VehicleBlock part = ((VehiclePart) placed.getBlock()).vehicleBlock(placed);
                seen.add(part.upright() ? 90.0 : Math.round(Math.toDegrees(part.tilt()) * 10.0) / 10.0);
                helper.assertTrue(part.tilt() == 0.0 || part.facing() != null, "asa inclinada sem frente");
                s = AirfoilBlock.next(placed);
            }
            helper.assertTrue(seen.equals(List.of(0.0, 22.5, 45.0, -22.5, -45.0, 90.0)), block + ": " + seen);
            helper.assertTrue(!AirfoilBlock.next(s).getValue(AirfoilBlock.UPRIGHT) && AirfoilBlock.next(s).getValue(AirfoilBlock.TILT) == 1, "depois de em pe volta a reta");
        }
        helper.succeed();
    }
}
