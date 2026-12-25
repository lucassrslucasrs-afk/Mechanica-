package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.DriveBar;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Carda, com a barra dele. */
public final class DriveJointBlockEntity extends LinkedShaftBlockEntity {
    private static final NodeSpec SPEC = NodeSpec.passive().withInertia(3.0).withFriction(new Friction(1.0, 0.02));

    public DriveJointBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRIVE_JOINT.get(), pos, state);
    }

    /** Para onde a barra sai. */
    public Direction front() {
        return getBlockState().getValue(DriveJointBlock.FACING);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return SPEC;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(LevelStructureView.toFace(front().getOpposite()));
    }

    @Override
    protected double ratioTo(LinkedShaftBlockEntity other) {
        return other instanceof DriveJointBlockEntity joint ? DriveBar.ratio(LevelStructureView.toFace(front()), LevelStructureView.toFace(joint.front())) : 1.0;
    }
}
