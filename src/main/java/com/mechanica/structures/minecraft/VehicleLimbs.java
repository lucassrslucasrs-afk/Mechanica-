package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Articulation;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.Joint;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.VehicleBuilder;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import net.minecraft.nbt.CompoundTag;

/** As partes de um veiculo que se dobra, a partir dos blocos dele. */
final class VehicleLimbs {
    /** Quanto uma articulacao dobrou ou se esticou com o veiculo montado (rad ou m). De volta ao mundo ele esta reto, e isto some. */
    private static final String ANGLE = "joint_angle";

    private VehicleLimbs() {}

    /** Nulo se nao ha articulacoes, ou ninguem para mexer nelas. Igual no servidor e no cliente. */
    static Limbs of(AssembledStructure<BlockSnapshot> structure, SortedMap<GridPos, VehicleBlock> blocks, Cabin cabin) {
        // um envelope de gas cheio nao se parte
        if (!cabin.hasPilotSeat() || blocks.values().stream().anyMatch(b -> b.kind() == VehicleBlock.Kind.ENVELOPE)) {
            return null;
        }
        return Limbs.find(structure.parts().keySet(), blocks, cabin.seats().get(cabin.pilot()).pos(), cabin.axes());
    }

    /** Forma de cada parte. */
    static List<BodyShape> shapes(AssembledStructure<BlockSnapshot> structure, Limbs limbs) {
        List<BodyShape> out = new ArrayList<>();
        for (int i = 0; i < limbs.size(); i++) {
            out.add(LevelTerrainView.shapeOf(structure, limbs.cells(i)));
        }
        return out;
    }

    /** Poe as partes no mundo, nos angulos guardados. */
    static Articulation activate(AssembledStructure<BlockSnapshot> structure, Limbs limbs, List<BodyShape> shapes, VehicleBuilder.Built built, RigidBody body, CollisionWorld world, int id) {
        List<MassProperties> masses = new ArrayList<>();
        for (int i = 0; i < limbs.size(); i++) {
            MassProperties.Accumulator sum = new MassProperties.Accumulator();
            limbs.cells(i).forEach(p -> sum.addBlock(structure.parts().get(p).traits().massKg(), p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
            masses.add(sum.build());
        }
        for (int j = 0; j < limbs.joints().size(); j++) {
            Joint k = limbs.joints().get(j);
            CompoundTag data = structure.parts().get(k.blocks().get(0)).block().data();
            double angle = data == null ? 0.0 : data.getDouble(ANGLE);
            limbs.set(j, Double.isFinite(angle) ? Math.clamp(angle, k.kind().least(), k.kind().limit()) : 0.0, 0.0);
        }
        return new Articulation(limbs, body, world, id, masses, shapes, built.reached(limbs, false), built.reached(limbs, true), built.oil(), built.oiled(limbs));
    }

    static void save(Limbs limbs, VehicleStores stores) {
        Map<GridPos, Double> angles = new HashMap<>();
        for (int j = 0; j < limbs.joints().size(); j++) {
            for (GridPos p : limbs.joints().get(j).blocks()) {
                angles.put(p, limbs.angle(j));
            }
        }
        stores.write(ANGLE, angles);
    }
}
