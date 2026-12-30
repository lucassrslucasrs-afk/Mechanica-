package com.mechanica.structures.minecraft;

import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.FrameLoad;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.Vehicle;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mechanica.structures.vehicle.VehicleSheet;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import net.minecraft.nbt.CompoundTag;

/** Faz as contas de um veiculo como ao monta-lo, sem tirar nada do lugar. */
final class VehicleInspection {
    private VehicleInspection() {}

    /** Nulo sem assento perto do painel: nao da para saber para onde ele anda. */
    static VehicleSheet of(AssembledStructure<BlockSnapshot> structure) {
        Cabin cabin = VehicleBlocks.cabinOf(structure);
        if (!cabin.hasPilotSeat()) {
            return null;
        }
        SortedMap<GridPos, VehicleBlock> blocks = VehicleBlocks.partsOf(structure);
        MassProperties mass = StructureBody.massOf(structure);
        BodyDrag drag = new BodyDrag(VehicleBlocks.windyBlocks(structure), VehicleBlocks.slopedBlocks(structure));
        VehicleBuilder.Built built = VehicleBuilder.build(blocks, DriveBlocks.of(structure), structure.parts().keySet(), mass, cabin.axes(), new VehicleStores(structure).gasKg());
        Vehicle vehicle = new Vehicle(built.parts(), cabin.axes());
        List<GridPos> wheels = blocks.entrySet().stream().filter(e -> e.getValue().kind() == VehicleBlock.Kind.WHEEL).map(Map.Entry::getKey).toList();
        for (int i = 0; i < wheels.size(); i++) {
            CompoundTag tag = structure.parts().get(wheels.get(i)).block().data();
            vehicle.setWear(i, VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.WEAR), VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.SPRING_WEAR), VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.DAMPER_WEAR));
            vehicle.setBrakeWear(i, VehiclePartBlockEntity.read(tag, VehiclePartBlockEntity.BRAKE_WEAR));
        }
        if (vehicle.kind() == VehicleKind.GROUND) {
            vehicle.setFrame(FrameLoad.of(FrameStrength.of(structure), vehicle, mass), FrameStrength.anyBent(structure));
        }
        Limbs limbs = VehicleLimbs.of(structure, blocks, cabin);
        return VehicleSheet.of(vehicle, mass, drag, VehicleBuilder.problems(vehicle, mass, drag, VehicleBuilder.joints(built, limbs, null)));
    }

    /** Desgaste da peca mais gasta deste bloco, de 0 a 1; um chassi torto conta como gasto de todo. */
    static double wear(BlockSnapshot block) {
        if (block.state().getBlock() instanceof ChassisBlock) {
            return block.state().getValue(ChassisBlock.BENT) ? 1.0 : 0.0;
        }
        if (block.state().getBlock() instanceof AirfoilBlock) {
            return block.state().getValue(AirfoilBlock.TORN) ? 1.0 : 0.0; // asa rasgada: so a troca conserta
        }
        double worst = 0.0;
        for (String key : List.of(VehiclePartBlockEntity.WEAR, VehiclePartBlockEntity.SPRING_WEAR, VehiclePartBlockEntity.DAMPER_WEAR, VehiclePartBlockEntity.BRAKE_WEAR)) {
            worst = Math.max(worst, block.state().getBlock() instanceof WheelBlock ? VehiclePartBlockEntity.read(block.data(), key) : 0.0);
        }
        return worst;
    }
}
