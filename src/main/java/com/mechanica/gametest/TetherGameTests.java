package com.mechanica.gametest;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.minecraft.BlockSnapshot;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;

/** Cabo de aco entre um olhal do mundo e um caixote montado: segura o peso, e enrolando o caixote sobe. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TetherGameTests {
    private TetherGameTests() {}

    /** Caixote de tabuas com um olhal em cima, ligado por cabo a um olhal no teto; montado, fica pendurado. */
    private static UUID crate(GameTestHelper helper, int plankY, int ceilingY) {
        BlockPos plank = new BlockPos(4, plankY, 4);
        BlockPos eye = plank.above();
        BlockPos ceiling = new BlockPos(4, ceilingY, 4);
        helper.setBlock(plank, Blocks.OAK_PLANKS);
        helper.setBlock(eye, ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(ceiling, ModBlocks.ANCHOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        StructureManager manager = StructureManager.get(helper.getLevel());
        Tether link = manager.link(TetherKind.CABLE, Tether.End.world(grid(helper, ceiling)), Tether.End.world(grid(helper, eye)));
        helper.assertTrue(link != null, "o cabo nao ligou");
        AssemblyResult<BlockSnapshot> made = manager.assemble(SelectionRequest.of(grid(helper, plank), SelectionMode.CONNECTED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
        helper.assertTrue(made.structure() != null, "montagem: " + made.status());
        helper.assertTrue(made.structure().parts().size() == 2, "montou " + made.structure().parts().size() + " blocos");
        Tether moved = mine(manager, link.id());
        helper.assertTrue(!moved.b().inWorld() || !moved.a().inWorld(), "a ponta nao foi com o caixote");
        return link.id();
    }

    private static GridPos grid(GameTestHelper helper, BlockPos p) {
        return LevelStructureView.toGridPos(helper.absolutePos(p));
    }

    /** Os testes rodam juntos no mesmo mundo: cada um acha o seu cabo pelo id. */
    private static Tether mine(StructureManager manager, UUID id) {
        return manager.allTethers().stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    private static Tether.End crateEnd(StructureManager manager, UUID id) {
        Tether t = mine(manager, id);
        return t.a().inWorld() ? t.b() : t.a();
    }

    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void cableHoldsAHangingCrate(GameTestHelper helper) {
        UUID id = crate(helper, 4, 7);
        StructureManager manager = StructureManager.get(helper.getLevel());
        double start = helper.absolutePos(new BlockPos(4, 5, 4)).getY() + 0.5;
        helper.runAfterDelay(80, () -> {
            Vector3d at = manager.worldOf(crateEnd(manager, id));
            helper.assertTrue(at != null, "o caixote sumiu");
            helper.assertTrue(Math.abs(at.y - start) < 0.25, "caiu de " + start + " para " + at.y);
            helper.assertTrue(mine(manager, id) != null, "o cabo arrebentou");
            helper.succeed();
        });
    }

    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void windingLiftsTheCrate(GameTestHelper helper) {
        UUID id = crate(helper, 3, 7);
        StructureManager manager = StructureManager.get(helper.getLevel());
        GridPos top = grid(helper, new BlockPos(4, 7, 4));
        double[] start = new double[1];
        helper.runAfterDelay(20, () -> start[0] = manager.worldOf(crateEnd(manager, id)).y);
        for (int t = 21; t < 61; t++) {
            helper.runAfterDelay(t, () -> manager.winch(top, 10.0, 0.05));
        }
        helper.runAfterDelay(120, () -> {
            double now = manager.worldOf(crateEnd(manager, id)).y;
            Tether t = mine(manager, id);
            helper.assertTrue(now - start[0] > 1.5, "subiu so " + (now - start[0]) + " m; cabo " + t + " tracao " + manager.tension(t.id()) + " N; " + manager.debugTethers());
            helper.assertTrue(t.length() < 1.05, "o cabo nao enrolou: " + t.length());
            helper.succeed();
        });
    }
}
