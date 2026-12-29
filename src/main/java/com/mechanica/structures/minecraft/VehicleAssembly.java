package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.ElectricMotorBlock;
import com.mechanica.industrial.minecraft.FuelEngineBlock;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionIssue;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.structures.selection.StructureView;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.world.access.AccessControl;
import com.mechanica.world.effect.Effects;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Montar e desmontar veiculos sem comandos: pelo painel no chao e pela tecla do piloto. */
final class VehicleAssembly {
    private static final String KEY = "command.mechanica.structure.";
    /** Mais depressa que isto (m/s) nao desmonta. */
    private static final double MAX_SPEED = 1.0;

    private VehicleAssembly() {}

    static Component assemble(ServerPlayer player, BlockPos cockpit) {
        ServerLevel level = player.serverLevel();
        if (!seatNearby(level, cockpit)) {
            return Component.translatable("vehicle.mechanica.no_seat");
        }
        StructureManager manager = StructureManager.get(level);
        SelectionRequest request = wanted(level, cockpit);
        StructureSelection selection = StructureSelector.select(manager.view(), request);
        for (SelectionIssue issue : selection.issues()) {
            if (issue.kind().blocking()) {
                return Component.translatable(issue.kind().translationKey());
            }
        }
        for (GridPos p : selection.blocks().keySet()) {
            BlockEntity block = level.getBlockEntity(LevelStructureView.toBlockPos(p));
            if (block != null && !AccessControl.allowed(player, block)) {
                return Component.translatable("vehicle.mechanica.not_yours");
            }
        }
        if (!LandPermit.take(player, selection.blocks().keySet().stream().map(LevelStructureView::toBlockPos).toList())) {
            return Component.translatable("vehicle.mechanica.protected");
        }
        AssemblyResult<BlockSnapshot> r = manager.assemble(request);
        if (r.status() != AssemblyResult.Status.ASSEMBLED) {
            return Component.translatable(KEY + (r.status() == AssemblyResult.Status.PARTIAL ? "partial" : "failed"));
        }
        Effects.play(level, cockpit, ModSounds.HOLD, 0.7F, 1.0F);
        manager.boardWhenReady(r.structure().id(), player);
        VehicleBuilder.Advice advice = manager.advice(r.structure().id());
        boolean machine = r.structure().parts().values().stream().anyMatch(p -> p.block().state().getBlock() instanceof FuelEngineBlock || p.block().state().getBlock() instanceof ElectricMotorBlock);
        boolean engine = r.structure().parts().values().stream().anyMatch(p -> VehicleBlocks.engine(p.block().state()) != null);
        if (!engine && r.structure().parts().values().stream().anyMatch(p -> p.block().state().getBlock() instanceof VehicleEngineBlock || p.block().state().getBlock() instanceof AssembledMotorBlock)) {
            return Component.translatable("vehicle.mechanica.advice.unfinished_engine");
        }
        if (machine && !engine) {
            return Component.translatable("vehicle.mechanica.advice.machine_engine");
        }
        if (advice != VehicleBuilder.Advice.NONE) {
            return Component.translatable("vehicle.mechanica.advice." + advice.name().toLowerCase(Locale.ROOT));
        }
        String text = manager.fuelled(r.structure().id()) ? "vehicle.mechanica.assembled" : manager.electricOnly(r.structure().id()) ? "vehicle.mechanica.assembled.no_charge" : "vehicle.mechanica.assembled.empty";
        return Component.translatable(text, r.structure().parts().size(), Math.round(r.structure().massKg()));
    }

    /** O que iria junto com este painel, agora. */
    static StructureSelection select(ServerLevel level, BlockPos cockpit) {
        return StructureSelector.select(StructureManager.get(level).view(), wanted(level, cockpit));
    }

    private static SelectionRequest wanted(ServerLevel level, BlockPos cockpit) {
        StructureManager manager = StructureManager.get(level);
        StructureLimits limits = StructureLimits.of(MechanicaConfig.serverSettings());
        SelectionRequest request = manager.glued(request(level, LevelStructureView.toGridPos(cockpit), limits));
        // o que esta encaixado num motor, numa roda ou numa helice vai junto, ate o fim da linha
        DriveBlocks.Linked shafts = DriveBlocks.links(level, StructureSelector.select(manager.view(), request).blocks().keySet(), limits.maxBlocks());
        request = request.withLinks(shafts.joints()).withAlong(shafts.blocks());
        Set<GridPos> along = new HashSet<>(shafts.blocks());
        along.addAll(VehicleWiring.inside(level, StructureSelector.select(manager.view(), request).blocks().keySet()));
        return request.withAlong(along);
    }

    private static boolean seatNearby(ServerLevel level, BlockPos cockpit) {
        for (BlockPos p : BlockPos.withinManhattan(cockpit, Cabin.REACH, Cabin.REACH, Cabin.REACH)) {
            if (p.distManhattan(cockpit) <= Cabin.REACH && level.getBlockState(p).is(StructureTags.SEAT)) {
                return true;
            }
        }
        return false;
    }

    /** Tudo que encosta em peca de veiculo vai junto, menos o que esta abaixo da peca mais baixa: e o piso onde ele esta parado. */
    private static SelectionRequest request(ServerLevel level, GridPos seed, StructureLimits limits) {
        int floor = floor(level, seed, limits);
        int reach = limits.maxExtent();
        GridBox region = new GridBox(new GridPos(seed.x() - reach, floor, seed.z() - reach), new GridPos(seed.x() + reach, floor + 2 * reach, seed.z() + reach));
        return new SelectionRequest(seed, SelectionMode.FRAME, Set.of(), Set.of(), region, limits, Set.of());
    }

    /** Altura da peca mais baixa. Os eixos tambem levam a pecas, que por sua vez levam a outros eixos. */
    private static int floor(ServerLevel level, GridPos seed, StructureLimits limits) {
        StructureView all = StructureManager.get(level).view();
        Set<GridPos> linked = new HashSet<>();
        StructureView parts = new StructureView() {
            @Override
            public boolean isLoaded(GridPos pos) {
                return all.isLoaded(pos);
            }

            @Override
            public BlockTraits traits(GridPos pos) {
                return linked.contains(pos) || level.getBlockState(LevelStructureView.toBlockPos(pos)).is(StructureTags.FRAME) ? all.traits(pos) : BlockTraits.AIR;
            }
        };
        StructureSelection found;
        do {
            found = StructureSelector.select(parts, SelectionRequest.of(seed, SelectionMode.CONNECTED, limits).withAlong(linked));
        } while (linked.addAll(DriveBlocks.links(level, found.blocks().keySet(), limits.maxBlocks()).blocks()));
        return found.bounds() == null ? seed.y() : found.bounds().min().y();
    }

    /**
     * @param actor quem pediu
     * @param pilot quem volta a sentar se ela estiver tombada, ou nulo
     */
    static Component disassemble(StructureManager manager, UUID id, ServerPlayer actor, ServerPlayer pilot) {
        Optional<Double> speed = manager.speed(id);
        if (speed.isEmpty()) {
            return Component.translatable(KEY + "none");
        }
        if (speed.get() > MAX_SPEED) {
            return Component.translatable("vehicle.mechanica.moving");
        }
        if (manager.upright(id, pilot)) {
            return Component.translatable("vehicle.mechanica.righted");
        }
        if (!LandPermit.place(actor, manager.landing(id))) {
            return Component.translatable("vehicle.mechanica.protected");
        }
        StructureManager.Disassembly d = manager.disassemble(id);
        return describe(d);
    }

    static Component describe(StructureManager.Disassembly d) {
        if (d.result() == null) {
            return Component.translatable(KEY + "tilted");
        }
        return switch (d.result().status()) {
            case PLACED -> Component.translatable(KEY + "placed");
            case BLOCKED -> Component.translatable(KEY + "blocked", d.result().positions().size());
            case ROLLED_BACK -> Component.translatable(KEY + "failed");
            case PARTIAL -> Component.translatable(KEY + "partial");
        };
    }
}
