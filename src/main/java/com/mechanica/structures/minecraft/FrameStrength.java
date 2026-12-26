package com.mechanica.structures.minecraft;

import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.ChassisGrade;
import com.mechanica.structures.vehicle.FrameLoad;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Quanto cada bloco de um veiculo segura de peso, e quais sao chassi. */
final class FrameStrength {
    /** N m por ponto de dureza do bloco: tabuas seguram 32 mil, um bloco de ferro, 80 mil. */
    private static final double PER_HARDNESS = 16_000.0;
    private static final double LEAST = 6000.0;
    private static final double MOST = 120_000.0;

    private FrameStrength() {}

    static Map<GridPos, FrameLoad.Piece> of(AssembledStructure<BlockSnapshot> structure) {
        Map<GridPos, FrameLoad.Piece> out = new HashMap<>();
        structure.parts().forEach((pos, part) -> out.put(pos, piece(part.block().state(), part.traits().massKg())));
        return out;
    }

    private static FrameLoad.Piece piece(BlockState state, double massKg) {
        if (state.getBlock() instanceof ChassisBlock c) {
            ChassisGrade grade = c.grade(state);
            return new FrameLoad.Piece(massKg, grade.strengthNm(state.getValue(ChassisBlock.BENT)), grade.toughness());
        }
        double hardness = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return new FrameLoad.Piece(massKg, Math.clamp(PER_HARDNESS * hardness, LEAST, MOST), 0.0);
    }

    /** Verdadeiro se ha chassi torto. */
    static boolean anyBent(AssembledStructure<BlockSnapshot> structure) {
        return structure.parts().values().stream().anyMatch(p -> p.block().state().getBlock() instanceof ChassisBlock && p.block().state().getValue(ChassisBlock.BENT));
    }
}
