package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.Owner;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionIssue;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.world.access.AccessControl;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3d;

/** Solta e recolhe o que esta colado num nucleo de fisica. */
final class CoreAssembly {
    private static final String KEY = "core.mechanica.";
    /** Distancia maxima (m) para clicar no nucleo de uma estrutura solta. */
    private static final double REACH = 8.0;

    private CoreAssembly() {}

    private static SelectionRequest request(ServerLevel level, BlockPos core) {
        return StructureManager.get(level).glued(SelectionRequest.of(LevelStructureView.toGridPos(core), SelectionMode.GLUED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
    }

    /** O que impede, ou nulo. */
    private static Component problem(StructureSelection selection) {
        for (SelectionIssue issue : selection.issues()) {
            if (issue.kind().blocking()) {
                return Component.translatable(issue.kind().translationKey());
            }
        }
        return selection.blocks().size() < 2 ? Component.translatable(KEY + "nothing") : null;
    }

    /** O que iria junto agora. */
    static Component preview(ServerLevel level, BlockPos core) {
        StructureSelection selection = StructureSelector.select(StructureManager.get(level).view(), request(level, core));
        Component problem = problem(selection);
        return problem != null ? problem : Component.translatable(KEY + "ready", selection.blocks().size(), Math.round(selection.massKg()));
    }

    /** @param allowed se quem ativa pode mexer num bloco com dono */
    static Component activate(ServerLevel level, BlockPos core, Predicate<BlockEntity> allowed) {
        StructureManager manager = StructureManager.get(level);
        SelectionRequest request = request(level, core);
        StructureSelection selection = StructureSelector.select(manager.view(), request);
        Component problem = problem(selection);
        for (GridPos p : selection.blocks().keySet()) {
            BlockEntity block = level.getBlockEntity(LevelStructureView.toBlockPos(p));
            if (problem == null && block != null && !allowed.test(block)) {
                problem = Component.translatable("vehicle.mechanica.not_yours");
            }
        }
        if (problem != null) {
            sound(level, core, SoundEvents.DISPENSER_FAIL);
            return problem;
        }
        AssemblyResult<BlockSnapshot> r = manager.assemble(request);
        if (r.status() != AssemblyResult.Status.ASSEMBLED) {
            return Component.translatable("command.mechanica.structure." + (r.status() == AssemblyResult.Status.PARTIAL ? "partial" : "failed"));
        }
        sound(level, core, SoundEvents.BEACON_ACTIVATE);
        return Component.translatable(KEY + "active", r.structure().parts().size(), Math.round(r.structure().massKg()));
    }

    /** Clique no nucleo de uma estrutura solta. Se ela tombou, o primeiro clique a poe de pe. */
    static Component deactivate(ServerPlayer player, StructureEntity entity) {
        StructureManager manager = StructureManager.get(player.serverLevel());
        Optional<StructureRecord<BlockSnapshot>> record = manager.record(entity.structureId());
        GridPos core = record.isEmpty() ? null : reachable(player, entity);
        if (core == null) {
            return null;
        }
        if (!owns(player, record.get().structure().parts().get(core).block())) {
            return Component.translatable("vehicle.mechanica.not_yours");
        }
        BlockPos at = player.blockPosition();
        Component answer = VehicleAssembly.disassemble(manager, entity.structureId(), null);
        sound(player.serverLevel(), at, manager.record(entity.structureId()).filter(StructureRecord::owned).isPresent() ? SoundEvents.DISPENSER_FAIL : SoundEvents.BEACON_DEACTIVATE);
        return answer;
    }

    private static GridPos reachable(ServerPlayer player, StructureEntity entity) {
        if (entity.replica() == null) {
            return null;
        }
        Vector3d eye = new Vector3d(player.getX(), player.getEyeY(), player.getZ());
        for (GridPos p : entity.cores()) {
            if (entity.replica().current().toWorld(new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), new Vector3d()).distance(eye) <= REACH) {
                return p;
            }
        }
        return null;
    }

    private static boolean owns(ServerPlayer player, BlockSnapshot core) {
        return core.data() == null || AccessControl.allowed(player, Owner.read(core.data()));
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.6F, 1.2F);
    }
}
