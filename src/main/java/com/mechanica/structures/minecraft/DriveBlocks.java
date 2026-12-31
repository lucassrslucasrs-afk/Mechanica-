package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.automation.minecraft.ClutchBlock;
import com.mechanica.automation.minecraft.ShaftActuatorBlock;
import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.automation.minecraft.SpeedControllerBlock;
import com.mechanica.industrial.minecraft.DifferentialBlock;
import com.mechanica.industrial.minecraft.GearCaseBlock;
import com.mechanica.industrial.minecraft.TorqueRated;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.industrial.minecraft.ShaftParts;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Drivetrain;
import com.mechanica.structures.vehicle.TrackRole;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Acha o que passa a forca do motor as rodas e helices: as pecas de transmissao do mod, mais as pontas das pecas de veiculo. */
public final class DriveBlocks {
    private DriveBlocks() {}

    /** Nulo se o bloco nao passa rotacao num veiculo. */
    private static DriveTrace.Node node(BlockState state, CompoundTag data, GridPos pos) {
        if (state.getBlock() instanceof BuiltVehicleEngine) { // motor montado bloco a bloco: o eixo sai por um lado so
            Face out = BuiltVehicleEngine.out(data);
            return out == null ? null : DriveTrace.Node.of(Map.of(out, Transmission.DIRECT));
        }
        if (state.getBlock() instanceof VehicleEngineBlock engine) {
            if (!engine.complete(state) || engine.size().jet()) {
                return null;
            }
            Face front = LevelStructureView.toFace(state.getValue(VehicleEngineBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof AssembledMotorBlock motor) {
            return motor.vehicleBlock(state) == null ? null : DriveTrace.Node.of(Map.of(LevelStructureView.toFace(AssembledMotorBlock.shaftSide(state)), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof HydraulicBlock h) {
            return h.part().turns() ? DriveTrace.Node.of(Map.of(LevelStructureView.toFace(state.getValue(HydraulicBlock.FACING)), Transmission.DIRECT)) : null;
        }
        if (state.getBlock() instanceof JointBlock j && j.kind().needsOil()) {
            return null;
        }
        if (state.getBlock() instanceof JointBlock joint) { // o eixo passa pelo meio dela; num braco, ele acaba ali
            Face front = LevelStructureView.toFace(state.getValue(JointBlock.FACING));
            return DriveTrace.Node.of(joint.kind().passes() ? Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT) : Map.of(front.opposite(), Transmission.DIRECT));
        }
        if (WheelBlock.folds(state) || state.getBlock() instanceof TrackBlock t && t.role() != TrackRole.SPROCKET) { // so a motriz tem eixo
            return null;
        }
        if (state.getBlock() instanceof WheelBlock) {
            return DriveTrace.Node.of(Map.of(LevelStructureView.toFace(state.getValue(WheelBlock.FACING)).opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof PropellerBlock) { // o eixo atravessa o cubo: outra helice pode vir depois
            Face front = LevelStructureView.toFace(state.getValue(PropellerBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof RotorHubBlock) { // o eixo atravessa o cubo: um segundo rotor pode vir em cima (coaxial)
            Face front = LevelStructureView.toFace(state.getValue(RotorHubBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof ScrewBlock) {
            Face front = LevelStructureView.toFace(state.getValue(ScrewBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof ShaftActuatorBlock) { // num veiculo quem manda e o piloto: no mundo ela pode estar solta
            Face out = output(state);
            return DriveTrace.Node.of(Map.of(out, Transmission.DIRECT, out.opposite(), Transmission.DIRECT));
        }
        return ShaftParts.node(state, data, pos);
    }

    /** Lado de saida de uma embreagem ou caixa de marchas. */
    static Face output(BlockState state) {
        return LevelStructureView.toFace(state.getValue(ShaftActuatorBlock.FACING));
    }

    /** Se uma peca de veiculo tem ponta de eixo deste lado, para uma junta se virar para ela. */
    public static boolean hasEnd(BlockState state, Direction side) {
        DriveTrace.Node n = state.getBlock() instanceof VehiclePart ? node(state, null, new GridPos(0, 0, 0)) : null;
        return n != null && n.ends().containsKey(LevelStructureView.toFace(side));
    }

    static Drivetrain of(AssembledStructure<BlockSnapshot> structure) {
        Map<GridPos, DriveTrace.Node> out = new HashMap<>();
        Map<GridPos, Face> clutches = new HashMap<>();
        Map<GridPos, Face> gearboxes = new HashMap<>();
        Map<GridPos, GearboxKind> kinds = new HashMap<>();
        Map<GridPos, Drivetrain.Divider> dividers = new HashMap<>();
        Map<GridPos, Double> limits = new HashMap<>();
        Set<GridPos> cushions = new HashSet<>();
        structure.parts().forEach((pos, part) -> {
            BlockState state = part.block().state();
            if (state.getBlock() instanceof ShaftActuatorBlock) {
                (state.getBlock() instanceof ClutchBlock ? clutches : gearboxes).put(pos, output(state));
                if (state.getBlock() instanceof SpeedControllerBlock box) {
                    kinds.put(pos, box.kind());
                }
            }
            if (state.getBlock() instanceof TorqueRated rated && Double.isFinite(rated.inputNm())) {
                limits.put(pos, rated.inputNm());
            }
            if (state.getBlock() instanceof DifferentialBlock d) {
                Face left = LevelStructureView.toFace(d.left(state));
                dividers.put(pos, new Drivetrain.Divider(d.kind(), left, left.opposite(), d.share(state)));
            }
            if (state.getBlock() instanceof GearCaseBlock box && box.cushions()) {
                cushions.add(pos);
            }
            DriveTrace.Node n = node(state, part.block().data(), pos);
            if (n != null) {
                out.put(pos, n);
            }
        });
        return new Drivetrain(out, clutches, gearboxes, kinds, dividers, limits, cushions);
    }

    /**
     * Pecas ligadas a motores, rodas e helices.
     *
     * @param joints lados em que duas delas se encostam e se encaixam
     */
    record Linked(Set<Bond> joints, Set<GridPos> blocks) {}

    /**
     * Encaixes no mundo entre as pecas ligadas a motores, rodas e helices: elas vao com o veiculo mesmo sem cola. Basta uma delas
     * encostar numa peca de veiculo; eixos de uma fabrica, sem nada disso na linha, ficam.
     */
    static Linked links(Level level, Collection<GridPos> blocks, int maxBlocks) {
        Set<GridPos> starts = new LinkedHashSet<>();
        for (GridPos pos : blocks) {
            starts.add(pos);
            if (level.getBlockState(LevelStructureView.toBlockPos(pos)).is(StructureTags.FRAME)) {
                for (Face f : Face.values()) {
                    starts.add(pos.relative(f));
                }
            }
        }
        Set<Bond> joints = new HashSet<>();
        Set<GridPos> linked = new HashSet<>();
        Set<GridPos> seen = new HashSet<>();
        for (GridPos start : starts) {
            if (!seen.contains(start) && inWorld(level, start) != null) {
                DriveTrace.Cluster c = DriveTrace.from(start, p -> inWorld(level, p), maxBlocks);
                seen.addAll(c.turns().keySet());
                if (c.turns().keySet().stream().anyMatch(p -> level.getBlockState(LevelStructureView.toBlockPos(p)).getBlock() instanceof VehiclePart)) {
                    joints.addAll(c.joints());
                    linked.addAll(c.turns().keySet());
                }
            }
        }
        return new Linked(joints, linked);
    }

    private static DriveTrace.Node inWorld(Level level, GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        BlockEntity block = ShaftParts.is(state) ? level.getBlockEntity(pos) : null;
        return node(state, block == null ? null : block.saveWithoutMetadata(level.registryAccess()), p);
    }
}
