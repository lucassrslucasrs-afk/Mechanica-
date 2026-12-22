package com.mechanica.structures.minecraft;

import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Formas de colisao dos blocos do mundo e das estruturas, sem carregar chunks. */
public final class LevelTerrainView implements TerrainView {
    /** Deslizamento de um bloco comum no Minecraft. */
    private static final double DEFAULT_SLIPPERINESS = 0.6;
    private static final double SLIME_RESTITUTION = 0.8;

    private final Level level;

    public LevelTerrainView(Level level) {
        this.level = level;
    }

    @Override
    public boolean isLoaded(GridPos pos) {
        return level.isLoaded(LevelStructureView.toBlockPos(pos));
    }

    @Override
    public CellShape shape(GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        return shape(level.getBlockState(pos), level, pos);
    }

    /** Forma de uma estrutura montada. Refazer quando um bloco dela mudar. */
    public static BodyShape shapeOf(AssembledStructure<BlockSnapshot> structure) {
        Map<GridPos, CellShape> cells = new HashMap<>();
        structure.parts().forEach((pos, part) -> cells.put(pos, shape(part.block().state(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO)));
        return new BodyShape(cells);
    }

    private static CellShape shape(BlockState state, BlockGetter getter, BlockPos pos) {
        VoxelShape shape = state.getCollisionShape(getter, pos);
        if (shape.isEmpty()) {
            return CellShape.EMPTY;
        }
        Surface surface = surface(state);
        if (Block.isShapeFullBlock(shape)) {
            return CellShape.solid(surface);
        }
        List<CellBox> boxes = new ArrayList<>();
        for (AABB b : shape.toAabbs()) {
            boxes.add(new CellBox(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
        return CellShape.partial(boxes, surface);
    }

    /** Converte o "deslizamento" do jogo (0,6 normal, 0,98 gelo) em coeficiente de atrito. Valores de gameplay. */
    private static Surface surface(BlockState state) {
        double grip = Math.max(0.0, 1.0 - state.getBlock().getFriction()) / (1.0 - DEFAULT_SLIPPERINESS);
        return new Surface(Surface.DEFAULT.friction() * grip, state.is(Blocks.SLIME_BLOCK) ? SLIME_RESTITUTION : 0.0);
    }
}
