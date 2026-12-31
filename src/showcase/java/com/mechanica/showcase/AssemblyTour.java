package com.mechanica.showcase;

import com.mechanica.electrical.minecraft.BuiltMotorBlock;
import com.mechanica.electrical.minecraft.ElectricCableBlock;
import com.mechanica.electrical.minecraft.EnergyCoreBlock;
import com.mechanica.industrial.combustion.EnginePart;
import com.mechanica.industrial.core.CorePart;
import com.mechanica.industrial.electric.MotorPart;
import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.BuiltTurbineBlock;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.turbine.TurbinePart;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Com [motores] na mensagem do envio: monta um motor de cada familia, todos funcionando, e fotografa cada um quadro a quadro
 * para conferir os modelos e se as pecas andam como devem.
 */
final class AssemblyTour {
    private static final int SETTLE = 120;
    private static final int FRAMES = 16;
    private static final int GAP = 2;

    private record Stop(String name, Vec3 eye, Vec3 look) {}

    private final BiConsumer<Minecraft, String> camera;
    private List<Stop> stops;
    private int tick;
    private int stop;
    private int since;
    private int frame;

    AssemblyTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            BlockPos o = game.player.blockPosition().offset(0, 0, 8);
            stops = List.of(
                    new Stop("combustao", Vec3.atCenterOf(o.offset(-2, 4, -6)), Vec3.atCenterOf(o.offset(2, 0, 0))),
                    new Stop("combustao_lado", Vec3.atCenterOf(o.offset(7, 3, 7)), Vec3.atCenterOf(o.offset(2, 0, 1))),
                    new Stop("eletrico", Vec3.atCenterOf(o.offset(16, 4, -6)), Vec3.atCenterOf(o.offset(19, 0, 0))),
                    new Stop("hidraulica", Vec3.atCenterOf(o.offset(30, 4, -6)), Vec3.atCenterOf(o.offset(35, 0, 0))),
                    new Stop("gas", Vec3.atCenterOf(o.offset(42, 4, -6)), Vec3.atCenterOf(o.offset(47, 0, 0))),
                    new Stop("fluxo", Vec3.atCenterOf(o.offset(54, 4, -6)), Vec3.atCenterOf(o.offset(59, 0, 0))),
                    new Stop("eter", Vec3.atCenterOf(o.offset(66, 4, -6)), Vec3.atCenterOf(o.offset(71, 0, 0))));
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), o));
            return true;
        }
        if (tick < SETTLE) {
            return true;
        }
        if (stop >= stops.size()) {
            return false;
        }
        Stop s = stops.get(stop);
        if (since == 0) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.connection.teleport(s.eye().x, s.eye().y, s.eye().z, 0.0F, 20.0F);
            });
        }
        since++;
        if (since > 10) {
            game.player.lookAt(EntityAnchorArgument.Anchor.EYES, s.look());
        }
        if (since >= 60 && (since - 60) % GAP == 0) {
            camera.accept(game, String.format("motor_%s_%02d", s.name(), frame));
            if (++frame >= FRAMES) {
                frame = 0;
                since = 0;
                stop++;
            }
        }
        return true;
    }

    // ---------- montagem ----------

    private static BlockState engine(EnginePart p, Direction f) {
        return ModBlocks.ENGINE_PARTS.get(p).get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.EnginePartBlock.FACING, f);
    }

    private static BlockState motor(MotorPart p, Direction f) {
        return ModBlocks.MOTOR_PARTS.get(p).get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.MotorPartBlock.FACING, f);
    }

    private static BlockState turbine(TurbinePart p, Direction f) {
        return ModBlocks.TURBINE_PARTS.get(p).get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.TurbinePartBlock.FACING, f);
    }

    private static BlockState core(CorePart p, Direction f) {
        return ModBlocks.CORE_PARTS.get(p).get().defaultBlockState().setValue(com.mechanica.industrial.minecraft.CorePartBlock.FACING, f);
    }

    private static BlockState shaft(Direction.Axis axis) {
        return ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, axis);
    }

    private static void fuel(ServerLevel level, BlockPos pos, Item item, int count) {
        IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (h != null) {
            ItemHandlerHelper.insertItem(h, new ItemStack(item, count), false);
        }
    }

    private static void build(ServerLevel level, BlockPos o) {
        // diesel em V de 8, virabrequim de leste a oeste
        BlockPos e = o;
        level.setBlockAndUpdate(e, ModBlocks.COMBUSTION_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(e.west(), shaft(Direction.Axis.X));
        level.setBlockAndUpdate(e.west(2), shaft(Direction.Axis.X));
        for (int x = 1; x <= 4; x++) {
            BlockPos c = e.east(x);
            level.setBlockAndUpdate(c, engine(EnginePart.CRANKSHAFT, Direction.EAST));
            level.setBlockAndUpdate(c.above(), engine(EnginePart.CYLINDER, Direction.UP));
            level.setBlockAndUpdate(c.above(2), engine(EnginePart.DIESEL_HEAD, Direction.UP));
            level.setBlockAndUpdate(c.south(), engine(EnginePart.CYLINDER, Direction.SOUTH));
            level.setBlockAndUpdate(c.south(2), engine(EnginePart.DIESEL_HEAD, Direction.SOUTH));
        }
        level.setBlockAndUpdate(e.east(1).above(3), engine(EnginePart.INTAKE, Direction.UP));
        level.setBlockAndUpdate(e.east(2).above(3), engine(EnginePart.EXHAUST, Direction.UP));
        level.setBlockAndUpdate(e.east(1).south(3), engine(EnginePart.INTAKE, Direction.SOUTH));
        level.setBlockAndUpdate(e.east(2).south(3), engine(EnginePart.EXHAUST, Direction.SOUTH));
        level.setBlockAndUpdate(e.below(), engine(EnginePart.FUEL_TANK, Direction.DOWN));
        level.setBlockAndUpdate(e.east(2).below(), engine(EnginePart.STARTER, Direction.DOWN));
        level.setBlockAndUpdate(e.east(3).below(), engine(EnginePart.COOLER, Direction.DOWN));
        level.setBlockAndUpdate(e.east(4).below(), engine(EnginePart.COOLER, Direction.DOWN));
        level.setBlockAndUpdate(e.east(1).below(), engine(EnginePart.MOUNT, Direction.DOWN));
        fuel(level, e, ModItems.DIESEL.get(), 16);

        // motor eletrico alimentado por uma celula de hidrogenio com transmissor
        BlockPos m = o.offset(18, 0, 0);
        level.setBlockAndUpdate(m, ModBlocks.BUILT_MOTOR.get().defaultBlockState().setValue(BuiltMotorBlock.FACING, Direction.NORTH));
        for (int x = 1; x <= 3; x++) {
            BlockPos r = m.west(x);
            level.setBlockAndUpdate(r, motor(MotorPart.ROTOR, Direction.WEST));
            level.setBlockAndUpdate(r.above(), motor(MotorPart.STATOR, Direction.UP));
            level.setBlockAndUpdate(r.above(2), motor(MotorPart.COIL, Direction.UP));
            level.setBlockAndUpdate(r.above().south(), motor(MotorPart.COIL, Direction.SOUTH));
        }
        level.setBlockAndUpdate(m.west(1).above().north(), motor(MotorPart.CASING, Direction.NORTH));
        level.setBlockAndUpdate(m.west(1).below(), motor(MotorPart.BEARING, Direction.DOWN));
        level.setBlockAndUpdate(m.west(2).below(), motor(MotorPart.STARTER, Direction.DOWN));
        level.setBlockAndUpdate(m.west(3).below(), motor(MotorPart.FAN, Direction.DOWN));
        level.setBlockAndUpdate(m.west(2).north(), motor(MotorPart.EXCITER, Direction.NORTH));
        level.setBlockAndUpdate(m.west(4), ModBlocks.MOTOR_OUTPUT.get().defaultBlockState());
        level.setBlockAndUpdate(m.west(5), shaft(Direction.Axis.X));
        level.setBlockAndUpdate(m.west(6), shaft(Direction.Axis.X));
        BlockState cable = ModBlocks.ELECTRIC_CABLE.get().defaultBlockState().setValue(ElectricCableBlock.SIDES.get(Direction.EAST), ElectricCableBlock.Link.CABLE)
                .setValue(ElectricCableBlock.SIDES.get(Direction.WEST), ElectricCableBlock.Link.CABLE);
        level.setBlockAndUpdate(m.east(), cable);
        BlockPos c = m.east(2);
        level.setBlockAndUpdate(c, ModBlocks.ENERGY_CORE.get().defaultBlockState().setValue(EnergyCoreBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(c.above(), core(CorePart.TRANSMITTER, Direction.UP));
        for (int x = 1; x <= 2; x++) {
            BlockPos h = c.east(x);
            level.setBlockAndUpdate(h, core(CorePart.HYDROGEN_CORE, Direction.UP));
            level.setBlockAndUpdate(h.above(), core(CorePart.CHAMBER, Direction.UP));
            level.setBlockAndUpdate(h.north(), core(CorePart.COOLING, Direction.NORTH));
        }
        level.setBlockAndUpdate(c.east().below(), core(CorePart.CONVERTER, Direction.DOWN));
        level.setBlockAndUpdate(c.east(3), core(CorePart.FEED, Direction.EAST));
        fuel(level, c, ModItems.HYDROGEN_CYLINDER.get(), 16);

        turbineAt(level, o.offset(34, 0, 0), TurbinePart.WATER_INTAKE);
        turbineAt(level, o.offset(46, 0, 0), TurbinePart.COMBUSTOR);
        coreAt(level, o.offset(58, 0, 0), CorePart.FLUX_CORE, ModItems.FLUX_CELL.get());
        coreAt(level, o.offset(70, 0, 0), CorePart.AETHER_CORE, ModItems.AETHER_ROD.get());
    }

    private static void turbineAt(ServerLevel level, BlockPos t, TurbinePart feed) {
        level.setBlockAndUpdate(t, ModBlocks.BUILT_TURBINE.get().defaultBlockState().setValue(BuiltTurbineBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(t.west(), shaft(Direction.Axis.X));
        level.setBlockAndUpdate(t.west(2), shaft(Direction.Axis.X));
        for (int x = 1; x <= 3; x++) {
            BlockPos r = t.east(x);
            level.setBlockAndUpdate(r, turbine(TurbinePart.ROTOR, Direction.EAST));
            level.setBlockAndUpdate(r.above(), turbine(TurbinePart.BLADES, Direction.UP));
            level.setBlockAndUpdate(r.below(), turbine(TurbinePart.BLADES, Direction.DOWN));
        }
        level.setBlockAndUpdate(t.east(1).above(2), turbine(TurbinePart.CASING, Direction.UP));
        level.setBlockAndUpdate(t.east(3).above(2), turbine(TurbinePart.CASING, Direction.UP));
        BlockPos in = t.east(1).south();
        level.setBlockAndUpdate(in, turbine(feed, Direction.SOUTH));
        if (feed == TurbinePart.WATER_INTAKE) {
            for (int h = 1; h <= 6; h++) { // coluna de agua num tubo de vidro, para nao alagar tudo
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(in.above(h).relative(d)).isAir()) {
                        level.setBlockAndUpdate(in.above(h).relative(d), Blocks.GLASS.defaultBlockState());
                    }
                }
                level.setBlockAndUpdate(in.above(h), Blocks.WATER.defaultBlockState());
            }
            level.setBlockAndUpdate(in.above(7), Blocks.GLASS.defaultBlockState());
        } else {
            level.setBlockAndUpdate(t.east(2).south(), turbine(TurbinePart.COOLING, Direction.SOUTH));
            level.setBlockAndUpdate(t.east(3).south(), turbine(TurbinePart.COOLING, Direction.SOUTH));
            fuel(level, t, ModItems.GASOLINE.get(), 16);
        }
    }

    private static void coreAt(ServerLevel level, BlockPos c, CorePart kind, Item fuelItem) {
        level.setBlockAndUpdate(c, ModBlocks.ENERGY_CORE.get().defaultBlockState().setValue(EnergyCoreBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(c.south(), shaft(Direction.Axis.Z));
        level.setBlockAndUpdate(c.south(2), shaft(Direction.Axis.Z));
        for (int x = 1; x <= 2; x++) {
            BlockPos h = c.east(x);
            level.setBlockAndUpdate(h, core(kind, Direction.UP));
            level.setBlockAndUpdate(h.above(), core(CorePart.CHAMBER, Direction.UP));
            level.setBlockAndUpdate(h.below(), core(CorePart.CONVERTER, Direction.DOWN));
            level.setBlockAndUpdate(h.north(), core(CorePart.STABILIZER, Direction.NORTH));
            level.setBlockAndUpdate(h.south(), core(CorePart.COOLING, Direction.SOUTH));
            level.setBlockAndUpdate(h.south().below(), core(CorePart.COOLING, Direction.DOWN));
            level.setBlockAndUpdate(h.south().above(), core(CorePart.COOLING, Direction.UP));
        }
        level.setBlockAndUpdate(c.east().below(2), core(CorePart.CONVERTER, Direction.DOWN));
        level.setBlockAndUpdate(c.east(3), core(CorePart.SAFETY, Direction.EAST));
        level.setBlockAndUpdate(c.east().above(2), core(CorePart.MONITOR, Direction.UP));
        fuel(level, c, fuelItem, 4);
    }
}
