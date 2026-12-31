package com.mechanica.gametest;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.industrial.combustion.EngineLayout;
import com.mechanica.industrial.combustion.EnginePart;
import com.mechanica.industrial.combustion.Ignition;
import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.CombustionEngineBlockEntity;
import com.mechanica.industrial.minecraft.EnginePartBlock;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Motor montado bloco a bloco no mundo: reconhecimento, forca no eixo e desmontagem. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombustionEngineGameTests {
    private static final int Y = 4;
    private static final int Z = 4;

    private CombustionEngineGameTests() {}

    private static void part(GameTestHelper helper, BlockPos pos, EnginePart part, Direction facing) {
        helper.setBlock(pos, ModBlocks.ENGINE_PARTS.get(part).get().defaultBlockState().setValue(EnginePartBlock.FACING, facing));
    }

    /** Diesel em linha de 4: controlador em x = 2, virabrequim de x = 3 a 6 e o eixo de saida em x = 1. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void builtDieselTurnsTheShaftAndStopsWhenBroken(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, Y, Z);
        BlockPos output = new BlockPos(1, Y, Z);
        helper.setBlock(controller, ModBlocks.COMBUSTION_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(output, ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        for (int x = 3; x <= 6; x++) {
            part(helper, new BlockPos(x, Y, Z), EnginePart.CRANKSHAFT, Direction.EAST);
            part(helper, new BlockPos(x, Y + 1, Z), EnginePart.CYLINDER, Direction.UP);
            part(helper, new BlockPos(x, Y + 2, Z), EnginePart.DIESEL_HEAD, Direction.UP);
        }
        part(helper, new BlockPos(3, Y + 3, Z), EnginePart.INTAKE, Direction.UP);
        part(helper, new BlockPos(4, Y + 3, Z), EnginePart.EXHAUST, Direction.UP);
        part(helper, new BlockPos(2, Y - 1, Z), EnginePart.FUEL_TANK, Direction.DOWN);
        part(helper, new BlockPos(3, Y - 1, Z), EnginePart.STARTER, Direction.DOWN);
        part(helper, new BlockPos(5, Y - 1, Z), EnginePart.COOLER, Direction.DOWN);

        IItemHandler fuel = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(controller), Direction.UP);
        helper.assertTrue(fuel != null, "controlador sem inventario");
        helper.assertTrue(ItemHandlerHelper.insertItem(fuel, new ItemStack(ModItems.DIESEL.get(), 8), false).isEmpty(), "o diesel nao entrou");

        int[] phase = {0};
        helper.onEachTick(() -> {
            if (phase[0] == 0 && helper.getLevel().getBlockEntity(helper.absolutePos(controller)) instanceof CombustionEngineBlockEntity engine) {
                EngineLayout layout = engine.layout();
                if (layout != null && layout.valid() && omega(helper, output) > 5) {
                    helper.assertTrue(layout.cylinders() == 4, "esperava 4 cilindros, veio " + layout.cylinders());
                    helper.assertTrue(layout.ignition() == Ignition.DIESEL, "esperava diesel");
                    helper.setBlock(new BlockPos(4, Y + 1, Z), net.minecraft.world.level.block.Blocks.AIR); // tira um cilindro
                    phase[0] = 1;
                }
            } else if (phase[0] == 1 && helper.getLevel().getBlockEntity(helper.absolutePos(controller)) instanceof CombustionEngineBlockEntity engine
                    && engine.layout() != null && !engine.layout().valid()) {
                phase[0] = 2;
                helper.succeed();
            }
        });
    }

    /** Turbina hidraulica montada: a coluna de agua em cima da tomada gira o eixo; tirar as pas a para. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void builtHydraulicTurbineTurnsWithAWaterColumn(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, Y, Z);
        BlockPos output = new BlockPos(1, Y, Z);
        BlockPos rotor = new BlockPos(3, Y, Z);
        helper.setBlock(controller, ModBlocks.BUILT_TURBINE.get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.BuiltTurbineBlock.FACING, Direction.NORTH));
        helper.setBlock(output, ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(rotor, turbine(com.mechanica.industrial.turbine.TurbinePart.ROTOR));
        helper.setBlock(rotor.above(), turbine(com.mechanica.industrial.turbine.TurbinePart.BLADES));
        helper.setBlock(rotor.below(), turbine(com.mechanica.industrial.turbine.TurbinePart.BLADES));
        helper.setBlock(rotor.above(2), turbine(com.mechanica.industrial.turbine.TurbinePart.CASING));
        BlockPos intake = rotor.south();
        helper.setBlock(intake, turbine(com.mechanica.industrial.turbine.TurbinePart.WATER_INTAKE));
        for (int h = 1; h <= 4; h++) {
            helper.setBlock(intake.above(h), net.minecraft.world.level.block.Blocks.WATER);
        }
        boolean[] cut = {false};
        helper.onEachTick(() -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(controller)) instanceof com.mechanica.industrial.minecraft.BuiltTurbineBlockEntity turbine)) {
                return;
            }
            if (!cut[0] && turbine.layout().valid() && omega(helper, output) > 10) {
                helper.assertTrue(turbine.layout().kind() == com.mechanica.industrial.turbine.TurbineKind.HYDRAULIC, "esperava hidraulica: " + turbine.layout().kind());
                helper.assertTrue(turbine.head() >= 4, "queda de " + turbine.head());
                helper.setBlock(rotor.above(), net.minecraft.world.level.block.Blocks.AIR);
                helper.setBlock(rotor.below(), net.minecraft.world.level.block.Blocks.AIR);
                cut[0] = true;
            } else if (cut[0] && !turbine.layout().valid()) {
                helper.succeed();
            }
        });
    }

    private static BlockState turbine(com.mechanica.industrial.turbine.TurbinePart part) {
        return ModBlocks.TURBINE_PARTS.get(part).get().defaultBlockState();
    }

    /** Celula de hidrogenio montada: com cilindros, gira o eixo de tras; sem a camara, para. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 1200)
    public static void hydrogenCoreTurnsItsShaft(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, Y, Z);
        BlockPos output = controller.south();
        BlockPos cell = controller.east();
        helper.setBlock(controller, ModBlocks.ENERGY_CORE.get().defaultBlockState().setValue(com.mechanica.electrical.minecraft.EnergyCoreBlock.FACING, Direction.NORTH));
        helper.setBlock(output, ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        helper.setBlock(cell, core(com.mechanica.industrial.core.CorePart.HYDROGEN_CORE));
        helper.setBlock(cell.above(), core(com.mechanica.industrial.core.CorePart.CHAMBER));
        helper.setBlock(cell.below(), core(com.mechanica.industrial.core.CorePart.CONVERTER));
        helper.setBlock(cell.east(), core(com.mechanica.industrial.core.CorePart.FEED));
        helper.setBlock(cell.north(), core(com.mechanica.industrial.core.CorePart.COOLING));
        IItemHandler fuel = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(controller), Direction.UP);
        helper.assertTrue(fuel != null, "controlador sem inventario");
        helper.assertTrue(ItemHandlerHelper.insertItem(fuel, new ItemStack(ModItems.HYDROGEN_CYLINDER.get(), 4), false).isEmpty(), "o hidrogenio nao entrou");
        boolean[] cut = {false};
        helper.onEachTick(() -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(controller)) instanceof com.mechanica.electrical.minecraft.EnergyCoreBlockEntity core)) {
                return;
            }
            if (!cut[0] && core.layout().valid() && Math.abs(omega(helper, output)) > 10) {
                helper.assertTrue(core.layout().kind() == com.mechanica.industrial.core.CoreKind.HYDROGEN, "esperava hidrogenio");
                com.mechanica.industrial.minecraft.PanelView view = core.panel();
                helper.assertTrue(view.state() == com.mechanica.api.machine.MachineState.OPERATING, "painel diz " + view.state());
                helper.assertTrue(view.consumption() > 0 && view.available() > 0 && view.installed().size() >= 5, "painel vazio: " + view);
                core.command(com.mechanica.industrial.minecraft.IndustrialController.Command.POWER, 0.5);
                helper.assertTrue(Math.abs(core.panel().power() - 0.5F) < 1e-6, "nivel nao mudou");
                helper.setBlock(cell.above(), net.minecraft.world.level.block.Blocks.AIR);
                cut[0] = true;
            } else if (cut[0] && !core.layout().valid()) {
                helper.succeed();
            }
        });
    }

    private static BlockState core(com.mechanica.industrial.core.CorePart part) {
        return ModBlocks.CORE_PARTS.get(part).get().defaultBlockState();
    }

    /** O mesmo diesel montado vira o motor de um veiculo: a montagem reconhece a potencia que as pecas dao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void builtEngineIsAVehicleEngine(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, Y, Z);
        helper.setBlock(controller, ModBlocks.COMBUSTION_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        for (int x = 3; x <= 6; x++) {
            part(helper, new BlockPos(x, Y, Z), EnginePart.CRANKSHAFT, Direction.EAST);
            part(helper, new BlockPos(x, Y + 1, Z), EnginePart.CYLINDER, Direction.UP);
            part(helper, new BlockPos(x, Y + 2, Z), EnginePart.DIESEL_HEAD, Direction.UP);
        }
        part(helper, new BlockPos(3, Y + 3, Z), EnginePart.INTAKE, Direction.UP);
        part(helper, new BlockPos(4, Y + 3, Z), EnginePart.EXHAUST, Direction.UP);
        part(helper, new BlockPos(2, Y - 1, Z), EnginePart.FUEL_TANK, Direction.DOWN);
        part(helper, new BlockPos(3, Y - 1, Z), EnginePart.STARTER, Direction.DOWN);
        part(helper, new BlockPos(5, Y - 1, Z), EnginePart.COOLER, Direction.DOWN);
        // eixo na saida (lado oposto ao virabrequim) e uma roda na ponta: o veiculo tem que achar o caminho do motor a roda
        helper.setBlock(new BlockPos(1, Y, Z), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(new BlockPos(0, Y, Z), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(new BlockPos(2, Y, Z - 1), ModBlocks.VEHICLE_FRAME.get()); // sem banco de piloto nao e veiculo
        helper.setBlock(new BlockPos(2, Y + 1, Z - 1), ModBlocks.VEHICLE_SEAT.get());
        helper.setBlock(new BlockPos(1, Y + 1, Z - 1), ModBlocks.COCKPIT.get());
        helper.runAfterDelay(60, () -> {
            CombustionEngineBlockEntity engine = (CombustionEngineBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(controller));
            helper.assertTrue(engine.layout() != null && engine.layout().valid(), "motor nao reconhecido");
            net.neoforged.neoforge.items.IItemHandler input = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, helper.absolutePos(controller), null);
            helper.assertTrue(input != null && input.insertItem(0, new net.minecraft.world.item.ItemStack(com.mechanica.registry.ModItems.DIESEL.get(), 4), false).isEmpty(), "o diesel nao entrou");
            double expected = com.mechanica.industrial.combustion.EnginePerformance.watts(engine.layout());
            com.mechanica.structures.minecraft.StructureManager manager = com.mechanica.structures.minecraft.StructureManager.get(helper.getLevel());
            com.mechanica.structures.assembly.AssemblyResult<com.mechanica.structures.minecraft.BlockSnapshot> made = manager.assemble(
                    com.mechanica.structures.selection.SelectionRequest.of(com.mechanica.structures.minecraft.LevelStructureView.toGridPos(helper.absolutePos(controller)),
                            com.mechanica.structures.selection.SelectionMode.FRAME, // como o painel monta: so o chassi une os blocos
                            com.mechanica.structures.selection.StructureLimits.of(com.mechanica.config.MechanicaConfig.serverSettings())));
            helper.assertTrue(made.structure() != null, "montagem: " + made.status());
            long parts = made.structure().parts().values().stream().filter(q -> q.block().state().getBlock() instanceof EnginePartBlock).count();
            helper.assertTrue(parts == 17, "o motor tem 17 pecas, foram " + parts + " com o veiculo"); // cilindros e cabecotes nao podem ficar para tras
            double watts = manager.installedWatts(made.structure().id());
            double fuel = manager.fuelFraction(made.structure().id());
            com.mechanica.structures.vehicle.VehicleBuilder.Advice advice = manager.advice(made.structure().id());
            manager.disassemble(made.structure().id());
            helper.assertTrue(Math.abs(watts - expected) < 1.0, "o veiculo viu " + watts + " W, as pecas dao " + expected + " W");
            helper.assertTrue(advice != com.mechanica.structures.vehicle.VehicleBuilder.Advice.NO_DRIVE, "motor sem rodas com o eixo na saida: " + advice);
            helper.assertTrue(fuel > 0.99, "o veiculo nao viu o diesel do controlador: " + fuel); // galoes no motor = combustivel do veiculo
            net.neoforged.neoforge.items.IItemHandler back = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, helper.absolutePos(controller), null);
            int left = 0;
            for (int i = 0; back != null && i < back.getSlots(); i++) {
                left += back.getStackInSlot(i).getCount();
            }
            helper.assertTrue(left == 4, "parado, o veiculo nao gasta: deviam voltar 4 galoes, voltaram " + left);
            helper.succeed();
        });
    }

    private static double omega(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ShaftNodeBlockEntity part ? Math.abs(part.shaftState().omega()) : 0;
    }
}
