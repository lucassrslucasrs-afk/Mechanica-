package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionIssue;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.selection.StructureSelection;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** O que esta colado num bloco, e se pode sair do lugar. */
final class GluedBlocks {
    private GluedBlocks() {}

    static SelectionRequest request(ServerLevel level, BlockPos seed) {
        return StructureManager.get(level).glued(SelectionRequest.of(LevelStructureView.toGridPos(seed), SelectionMode.GLUED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
    }

    /** O que impede, ou nulo. */
    static Component problem(StructureSelection selection) {
        for (SelectionIssue issue : selection.issues()) {
            if (issue.kind().blocking()) {
                return Component.translatable(issue.kind().translationKey());
            }
        }
        return null;
    }

    /** Como {@link #problem(StructureSelection)}, contando blocos de outros donos. @param allowed se quem pede pode mexer num bloco com dono */
    static Component problem(ServerLevel level, StructureSelection selection, Predicate<BlockEntity> allowed) {
        Component problem = problem(selection);
        for (GridPos p : selection.blocks().keySet()) {
            BlockEntity block = level.getBlockEntity(LevelStructureView.toBlockPos(p));
            if (problem == null && block != null && !allowed.test(block)) {
                problem = Component.translatable("vehicle.mechanica.not_yours");
            }
        }
        return problem;
    }
}
