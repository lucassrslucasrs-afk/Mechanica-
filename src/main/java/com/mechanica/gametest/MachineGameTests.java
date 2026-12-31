package com.mechanica.gametest;

import com.mojang.authlib.GameProfile;
import com.mechanica.structures.minecraft.BucketBlock;
import com.mechanica.structures.vehicle.OilReading;
import com.mechanica.structures.vehicle.HydraulicPart;
import net.minecraft.world.entity.animal.Pig;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.JointKind;
import com.mechanica.structures.minecraft.JointBlock;
import com.mechanica.structures.vehicle.TrackRole;
import com.mechanica.structures.minecraft.TrackBlock;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.electrical.grid.CableFlow;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.ElectricCableBlock;
import com.mechanica.electrical.minecraft.ElectricCableBlockEntity;
import com.mechanica.electrical.minecraft.ElectricLampBlock;
import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.fluid.minecraft.FluidPumpBlock;
import com.mechanica.industrial.minecraft.AxisPartBlock;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.industrial.minecraft.DriveJointBlock;
import com.mechanica.industrial.minecraft.HandCrankBlock;
import com.mechanica.industrial.minecraft.HandCrankBlockEntity;
import com.mechanica.industrial.minecraft.MachineBlock;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ReverserBlock;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.minecraft.SteamTurbineBlock;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModItems;
import com.mechanica.storage.bulk.StorageKind;
import com.mechanica.storage.minecraft.TransportBlock;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.assembly.DisassemblyResult;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.BlockSnapshot;
import com.mechanica.structures.minecraft.BodyPanelBlock;
import com.mechanica.structures.minecraft.HeadlightBlock;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.minecraft.PhysicsCoreBlock;
import com.mechanica.structures.minecraft.ScrewPistonBlock;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.minecraft.SwivelBearingBlock;
import com.mechanica.structures.minecraft.ChassisBlock;
import com.mechanica.structures.minecraft.ModularChassisBlock;
import com.mechanica.structures.minecraft.SpringItem;
import com.mechanica.structures.minecraft.SuspensionBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.structures.vehicle.Suspension;
import com.mechanica.structures.vehicle.VehicleState;
import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.industrial.minecraft.GearCaseBlock;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.structures.minecraft.VehiclePartBlockEntity;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.GearReading;
import com.mechanica.structures.entity.StructureEntity;
import org.joml.Vector3d;
import com.mechanica.structures.vehicle.Damper;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.WheelSize;
import com.mechanica.structures.vehicle.WheelSpec;
import com.mojang.logging.LogUtils;
import java.util.EnumSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** As maquinas funcionam no mundo: motor, eixo, prensa, esteira, armazenamento e estruturas. */
@GameTestHolder(MechanicaConstants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private static final int Y = 4;
    private static final int Z = 4;
    private static final int ONE_MINUTE = 1200;

    private MachineGameTests() {}

    static BlockPos at(int x) {
        return new BlockPos(x, Y, Z);
    }

    private static IItemHandler inventory(GameTestHelper helper, BlockPos pos, Direction side) {
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), side);
        helper.assertTrue(handler != null, "sem inventario em " + pos);
        return handler;
    }

    private static void put(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        helper.assertTrue(ItemHandlerHelper.insertItem(inventory(helper, pos, Direction.UP), stack, false).isEmpty(), "nao coube em " + pos);
    }

    private static int count(IItemHandler handler, Item item) {
        int sum = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            sum += handler.getStackInSlot(i).is(item) ? handler.getStackInSlot(i).getCount() : 0;
        }
        return sum;
    }

    /** Motor em x = 1 com o eixo para o leste, ja com carvao. */
    private static void engine(GameTestHelper helper) {
        helper.setBlock(at(1), ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        put(helper, at(1), new ItemStack(Items.COAL, 16));
    }

    /** Carvao, motor, dois eixos e prensa: um lingote vira uma chapa. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 3 * ONE_MINUTE)
    public static void enginePressesAPlate(GameTestHelper helper) {
        engine(helper);
        for (int x = 2; x <= 3; x++) {
            helper.setBlock(at(x), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        }
        helper.setBlock(at(4), ModBlocks.PROCESSING.get(ProcessKind.PRESS).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        put(helper, at(4), new ItemStack(Items.IRON_INGOT, 1));
        helper.succeedWhen(() -> helper.assertTrue(count(inventory(helper, at(4), Direction.DOWN), ModItems.IRON_PLATE.get()) == 1, "sem chapa ainda"));
    }

    /** O motor move uma esteira que enche um bau. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void conveyorFillsAChest(GameTestHelper helper) {
        engine(helper);
        for (int x = 2; x <= 4; x++) {
            helper.setBlock(at(x), ModBlocks.TRANSPORTS.get(TransportKind.CONVEYOR).get().defaultBlockState().setValue(TransportBlock.FACING, Direction.EAST));
        }
        helper.setBlock(at(5), Blocks.CHEST);
        put(helper, at(2), new ItemStack(Items.COBBLESTONE, 4));
        helper.succeedWhen(() -> helper.assertTrue(count(inventory(helper, at(5), Direction.UP), Items.COBBLESTONE) == 4, "o bau ainda nao recebeu tudo"));
    }

    private static double omega(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ShaftNodeBlockEntity part ? part.shaftState().omega() : Double.NaN;
    }

    private static void assertRatio(GameTestHelper helper, BlockPos pos, double ratio) {
        double reference = omega(helper, at(1));
        helper.assertTrue(Math.abs(omega(helper, pos) - ratio * reference) < 1.0e-6 * reference, pos + ": " + omega(helper, pos) + " de " + reference);
    }

    /** Motor, inversor, engrenagens, correia e junta cardan, um depois do outro; quebrar a polia solta o resto. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void transmissionsPassTheRotationOn(GameTestHelper helper) {
        BlockPos small = at(3);
        BlockPos large = small.offset(0, 1, 1);
        BlockPos pulley = large.east();
        BlockPos far = pulley.north(3);
        BlockPos corner = far.east();
        BlockPos top = corner.above();
        engine(helper);
        helper.setBlock(at(2), ModBlocks.REVERSER.get().defaultBlockState().setValue(ReverserBlock.FACING, Direction.EAST));
        helper.setBlock(small, ModBlocks.COGWHEEL.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(large, ModBlocks.LARGE_COGWHEEL.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(pulley, ModBlocks.PULLEY.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(far, ModBlocks.PULLEY.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(corner, ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.UP));
        helper.setBlock(top, ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Y));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRIVE_BELT.get()));
        helper.useBlock(pulley, player);
        helper.useBlock(far, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a correia nao foi usada");
        helper.runAfterDelay(ONE_MINUTE / 4, () -> {
            helper.assertTrue(omega(helper, at(1)) > 10.0, "o motor nao gira");
            assertRatio(helper, small, -1.0);
            assertRatio(helper, large, 0.5);
            assertRatio(helper, far, 0.5);
            assertRatio(helper, top, 0.5);
            helper.getLevel().destroyBlock(helper.absolutePos(pulley), true);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pulley)).inflate(2.0)).stream()
                    .mapToInt(e -> e.getItem().is(ModItems.DRIVE_BELT.get()) ? e.getItem().getCount() : 0).sum() == 1, "a correia nao caiu");
            helper.runAfterDelay(ONE_MINUTE / 2, () -> {
                helper.assertTrue(omega(helper, large) > 1.0 && omega(helper, far) == 0.0, "sem correia a segunda polia deveria parar");
                helper.succeed();
            });
        });
    }

    private static BlockState joint(Direction front) {
        return ModBlocks.DRIVE_JOINT.get().defaultBlockState().setValue(DriveJointBlock.FACING, front);
    }

    private static Player link(GameTestHelper helper, BeltKind bar, int count, BlockPos... joints) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRIVESHAFTS.get(bar).get(), count));
        for (BlockPos p : joints) {
            helper.useBlock(p, player);
        }
        return player;
    }

    /** Na diagonal pelas tres direcoes, e depois virando para outro lado: a rotacao passa inteira, no sentido certo; quebrado, devolve a barra. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void cardanCarriesRotationDiagonally(GameTestHelper helper) {
        BlockPos first = at(2);
        BlockPos second = at(4).offset(0, 1, 2);
        BlockPos third = second.east();
        BlockPos last = third.offset(2, 1, -2);
        engine(helper);
        helper.setBlock(first, joint(Direction.EAST));
        helper.setBlock(second, joint(Direction.WEST));
        helper.setBlock(third, joint(Direction.EAST)); // de costas um para o outro
        helper.setBlock(last, joint(Direction.SOUTH));
        helper.setBlock(last.north(), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        Player player = link(helper, BeltKind.BAR, 3, first, last);
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "ligou dois que nao se olham");
        player = link(helper, BeltKind.BAR, 3, first, second);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "a primeira barra nao foi posta");
        helper.setBlock(third.offset(1, 1, -1), Blocks.STONE);
        helper.setBlock(third.offset(0, 1, -1), Blocks.STONE);
        helper.setBlock(third.offset(1, 0, -1), Blocks.STONE);
        helper.setBlock(third.offset(0, 0, -1), Blocks.STONE);
        player = link(helper, BeltKind.BAR, 1, third, last);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a barra atravessou a pedra");
        for (BlockPos p : List.of(third.offset(1, 1, -1), third.offset(0, 1, -1), third.offset(1, 0, -1), third.offset(0, 0, -1))) {
            helper.setBlock(p, Blocks.AIR);
        }
        player = link(helper, BeltKind.BAR, 1, third, last);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a segunda barra nao foi posta");
        helper.runAfterDelay(ONE_MINUTE / 4, () -> {
            helper.assertTrue(omega(helper, at(1)) > 10.0, "o motor nao gira");
            assertRatio(helper, second, 1.0);
            assertRatio(helper, last.north(), -1.0);
            helper.getLevel().destroyBlock(helper.absolutePos(second), true);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(second)).inflate(2.0)).stream()
                    .anyMatch(e -> e.getItem().is(ModItems.DRIVESHAFTS.get(BeltKind.BAR).get())), "a barra nao caiu");
            helper.runAfterDelay(ONE_MINUTE / 4, () -> {
                helper.assertTrue(omega(helper, last) == 0.0 && omega(helper, first) > 10.0, "sem a barra, a outra ponta deveria parar");
                helper.succeed();
            });
        });
    }

    private static BlockState pipe(Block block, Direction... sides) {
        BlockState out = block.defaultBlockState();
        for (Direction d : sides) {
            out = out.setValue(ConnectedPipeBlock.SIDES.get(d), true);
        }
        return out;
    }

    private static BlockState cable(Direction... sides) {
        BlockState out = ModBlocks.ELECTRIC_CABLE.get().defaultBlockState();
        for (Direction d : sides) {
            out = out.setValue(ElectricCableBlock.SIDES.get(d), ElectricCableBlock.Link.CABLE);
        }
        return out;
    }

    private static int fluid(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP).getFluidInTank(0).getAmount();
    }

    /** Uma bomba movida pelo motor leva agua do reservatorio de baixo para o de cima, sem perder nada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void pumpLiftsWater(GameTestHelper helper) {
        BlockPos low = at(2).below();
        BlockPos high = at(2).above(2);
        helper.setBlock(low, ModBlocks.STORAGES.get(StorageKind.TANK).get());
        helper.setBlock(high, ModBlocks.STORAGES.get(StorageKind.TANK).get());
        helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(low), Direction.UP)
                .fill(new FluidStack(Fluids.WATER, 5000), IFluidHandler.FluidAction.EXECUTE);
        helper.setBlock(at(2), ModBlocks.FLUID_PUMP.get().defaultBlockState().setValue(FluidPumpBlock.FACING, Direction.UP));
        helper.setBlock(at(2).above(), pipe(ModBlocks.FLUID_PIPE.get(), Direction.UP, Direction.DOWN));
        engine(helper);
        helper.succeedWhen(() -> {
            helper.assertTrue(fluid(helper, high) > 2000, "subiram so " + fluid(helper, high) + " mB");
            helper.assertTrue(Math.abs(fluid(helper, high) + fluid(helper, low) - 5000) < 100, "sumiu agua");
        });
    }

    /** Balde de agua, carvao, cano de vapor, turbina e condensador: o eixo gira e a agua volta. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 5 * ONE_MINUTE)
    public static void steamTurnsAShaft(GameTestHelper helper) {
        BlockPos boiler = at(2);
        BlockPos turbine = at(3);
        BlockPos condenser = turbine.below();
        helper.setBlock(boiler, ModBlocks.BOILER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(turbine, ModBlocks.STEAM_TURBINE.get().defaultBlockState().setValue(SteamTurbineBlock.FACING, Direction.NORTH));
        helper.setBlock(condenser, ModBlocks.CONDENSER.get());
        helper.setBlock(boiler.above(), pipe(ModBlocks.STEAM_PIPE.get(), Direction.DOWN, Direction.EAST));
        helper.setBlock(turbine.above(), pipe(ModBlocks.STEAM_PIPE.get(), Direction.DOWN, Direction.WEST));
        helper.setBlock(turbine.south(), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        put(helper, boiler, new ItemStack(Items.COAL, 64));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(boiler, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a agua nao entrou na caldeira");
        helper.succeedWhen(() -> {
            helper.assertTrue(omega(helper, turbine.south()) > 20.0, "eixo a " + omega(helper, turbine.south()) + " rad/s");
            helper.assertTrue(fluid(helper, condenser) > 0, "o vapor nao virou agua");
        });
    }

    private static double read(GameTestHelper helper, BlockPos pos, Quantity quantity) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof IMeasurable part ? part.measurements().get(quantity) : Double.NaN;
    }

    private static BlockState rotary(Block block, Direction front) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front);
    }

    /** Carvao vira giro, giro vira eletricidade, e ela gira outro eixo do outro lado do cabo e acende uma lampada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void electricityTurnsAnotherShaft(GameTestHelper helper) {
        BlockPos lamp = at(3).above();
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST, Direction.UP));
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        helper.setBlock(at(4), rotary(ModBlocks.ELECTRIC_MOTOR.get(), Direction.WEST));
        helper.setBlock(at(5), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.succeedWhen(() -> {
            helper.assertTrue(omega(helper, at(5)) > 20.0, "segundo eixo a " + omega(helper, at(5)) + " rad/s");
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) >= 12, "lampada fraca a " + read(helper, lamp, Quantity.VOLTAGE) + " V");
        });
    }

    /** Motor eletrico montado bloco a bloco: reconhecido, alimentado por cabo, gira o eixo da saida extra e para ao perder o estator. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void builtElectricMotorDrivesItsExtraOutput(GameTestHelper helper) {
        BlockPos controller = at(4);
        BlockPos rotor = at(5);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST));
        helper.setBlock(controller, rotary(ModBlocks.BUILT_MOTOR.get(), Direction.NORTH));
        helper.setBlock(rotor, motorPart(com.mechanica.industrial.electric.MotorPart.ROTOR));
        helper.setBlock(rotor.above(), motorPart(com.mechanica.industrial.electric.MotorPart.STATOR));
        helper.setBlock(rotor.above(2), motorPart(com.mechanica.industrial.electric.MotorPart.COIL));
        helper.setBlock(rotor.above().south(), motorPart(com.mechanica.industrial.electric.MotorPart.COIL));
        helper.setBlock(rotor.above().north(), motorPart(com.mechanica.industrial.electric.MotorPart.CASING));
        helper.setBlock(rotor.below(), motorPart(com.mechanica.industrial.electric.MotorPart.BEARING));
        helper.setBlock(at(6), ModBlocks.MOTOR_OUTPUT.get());
        helper.setBlock(at(7), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        boolean[] cut = {false};
        helper.onEachTick(() -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(controller)) instanceof com.mechanica.electrical.minecraft.BuiltMotorBlockEntity motor)) {
                return;
            }
            if (!cut[0] && motor.layout().valid() && Math.abs(omega(helper, at(7))) > 10.0) {
                helper.assertTrue(motor.layout().coils() == 2 && motor.layout().outputs().size() == 1, "motor errado: " + motor.layout());
                helper.setBlock(rotor.above(), net.minecraft.world.level.block.Blocks.AIR); // tira o estator
                cut[0] = true;
            } else if (cut[0] && !motor.layout().valid()) {
                helper.succeed();
            }
        });
    }

    private static BlockState motorPart(com.mechanica.industrial.electric.MotorPart part) {
        return ModBlocks.MOTOR_PARTS.get(part).get().defaultBlockState();
    }

    /** O motor eletrico por pecas: ordem, os dois rotores, tirar e guardar pecas, ligar, girar um eixo pelo cabo e parar com redstone. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void electricMotorIsBuiltPartByPart(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos motor = at(4);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST));
        helper.setBlock(motor, rotary(ModBlocks.MOTOR_HOUSING.get(), Direction.WEST));
        helper.setBlock(at(5), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.assertTrue(click(helper, motor, player, ModItems.STATOR.get()) == 1, "aceitou o estator antes dos rolamentos");
        helper.assertTrue(click(helper, motor, player, ModItems.BEARING.get()) == 1, "aceitou um rolamento so");
        ItemStack bearings = new ItemStack(ModItems.BEARING.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, bearings);
        helper.useBlock(motor, player);
        helper.assertTrue(bearings.isEmpty(), "recusou os rolamentos");
        click(helper, motor, player, ModItems.STATOR.get());
        click(helper, motor, player, ModItems.COPPER_ROTOR.get());
        helper.assertBlockProperty(motor, AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.COPPER);
        player.setShiftKeyDown(true);
        helper.useBlock(motor, player);
        player.setShiftKeyDown(false);
        helper.assertBlockProperty(motor, AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.NONE);
        helper.assertTrue(player.getInventory().countItem(ModItems.COPPER_ROTOR.get()) == 1, "o rotor nao voltou");
        click(helper, motor, player, ModItems.MAGNET_ROTOR.get());
        click(helper, motor, player, ModItems.MOTOR_CONTROLLER.get());
        helper.assertBlockProperty(motor, AssembledMotorBlock.PARTS, 4);
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(motor), helper.getLevel(), helper.absolutePos(motor), helper.getBlockEntity(motor));
        helper.assertTrue(drops.size() == 1 && AssembledMotorBlock.look(drops.get(0)) == 14, "caiu " + drops);
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(omega(helper, at(5)) == 0.0, "girou desligado");
            helper.useBlock(motor, player);
        });
        helper.runAfterDelay(1000, () -> {
            helper.assertTrue(Math.abs(omega(helper, at(5))) > 20.0, "eixo a " + omega(helper, at(5)) + " rad/s com " + read(helper, motor, Quantity.VOLTAGE) + " V");
            helper.setBlock(motor.above(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(1300, () -> {
            helper.assertTrue(Math.abs(omega(helper, at(5))) < 1.0, "redstone nao parou: " + omega(helper, at(5)));
            helper.succeed();
        });
    }

    private static void turnOff(GameTestHelper helper, BlockPos pos) {
        ((Operable) helper.getLevel().getBlockEntity(helper.absolutePos(pos))).useSneaking(helper.makeMockPlayer(GameType.SURVIVAL));
    }

    /** Desligado o motor, tudo para em poucos segundos; o que for ligado depois nao gira; religado, volta. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void everythingStopsWithTheEngine(GameTestHelper helper) {
        engine(helper);
        BlockState shaft = ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X);
        helper.setBlock(at(2), shaft);
        helper.setBlock(at(3), shaft);
        helper.setBlock(at(4), ModBlocks.PROCESSING.get(ProcessKind.PRESS).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(omega(helper, at(4)) > 20.0, "nao chegou a rotacao: " + omega(helper, at(4)));
            turnOff(helper, at(1));
        });
        helper.runAfterDelay(380, () -> {
            helper.assertTrue(omega(helper, at(1)) == 0.0 && omega(helper, at(4)) == 0.0, "4 s depois ainda gira a " + omega(helper, at(4)) + " rad/s");
            helper.setBlock(at(4), shaft);
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(omega(helper, at(4)) == 0.0, "o eixo novo gira sozinho");
            turnOff(helper, at(1)); // liga de novo
        });
        helper.runAfterDelay(700, () -> {
            helper.assertTrue(omega(helper, at(4)) > 20.0, "nao voltou a girar");
            helper.setBlock(at(1), Blocks.AIR); // tirado do lugar, tambem para
        });
        helper.runAfterDelay(780, () -> {
            helper.assertTrue(omega(helper, at(4)) == 0.0, "sem motor, ainda gira a " + omega(helper, at(4)));
            helper.succeed();
        });
    }

    /** Motor eletrico e gerador no mesmo eixo, um alimentando o outro: sem o motor a carvao, o circulo morre. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void thereIsNoPerpetualMotion(GameTestHelper helper) {
        BlockState cog = ModBlocks.COGWHEEL.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X);
        BlockPos engine = at(2).south(2);
        helper.setBlock(engine, ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        put(helper, engine, new ItemStack(Items.COAL, 16));
        for (int i = 0; i <= 2; i++) {
            helper.setBlock(at(3).south(i), cog);
        }
        helper.setBlock(at(2), rotary(ModBlocks.ELECTRIC_MOTOR.get(), Direction.WEST));
        helper.setBlock(at(4), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(2).above(), cable(Direction.DOWN, Direction.EAST));
        helper.setBlock(at(3).above(), cable(Direction.WEST, Direction.EAST));
        helper.setBlock(at(4).above(), cable(Direction.DOWN, Direction.WEST));
        helper.runAfterDelay(500, () -> {
            helper.assertTrue(Math.abs(omega(helper, at(3))) > 15.0 && read(helper, at(2).above(), Quantity.VOLTAGE) > 50.0,
                    "nao partiu: " + omega(helper, at(3)) + " rad/s, " + read(helper, at(2).above(), Quantity.VOLTAGE) + " V");
            turnOff(helper, engine);
        });
        helper.runAfterDelay(800, () -> {
            helper.assertTrue(omega(helper, at(3)) == 0.0, "15 s depois ainda gira a " + omega(helper, at(3)) + " rad/s");
            helper.succeed();
        });
    }

    /** A bateria carrega, segura a lampada sem o gerador, e o disjuntor a apaga. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 3 * ONE_MINUTE)
    public static void batteryKeepsTheLampOn(GameTestHelper helper) {
        BlockPos battery = at(3).above();
        BlockPos breaker = at(4);
        BlockPos lamp = at(5);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST, Direction.UP));
        helper.setBlock(battery, battery(Direction.DOWN));
        helper.setBlock(breaker, ModBlocks.CIRCUIT_BREAKER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        helper.runAfterDelay(ONE_MINUTE, () -> {
            double stored = read(helper, battery, Quantity.ENERGY);
            helper.assertTrue(stored > 10_000.0, "a bateria so guardou " + stored + " J");
            helper.setBlock(at(2), Blocks.AIR);
            helper.runAfterDelay(ONE_MINUTE / 6, () -> {
                helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 0, "a bateria nao segurou a lampada");
                helper.assertTrue(read(helper, battery, Quantity.ENERGY) < stored, "a bateria nao gastou nada");
                helper.useBlock(breaker, helper.makeMockPlayer(GameType.SURVIVAL));
                helper.runAfterDelay(5, () -> {
                    helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) == 0, "o disjuntor nao cortou");
                    helper.succeed();
                });
            });
        });
    }

    /** Reator de plasma no chao: com po de blaze acende a lampada e carrega uma bateria; vazio, apaga; quebrado, devolve o po. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void aReactorPowersTheGrid(GameTestHelper helper) {
        BlockPos reactor = at(2);
        BlockPos battery = at(3).above();
        BlockPos lamp = at(4);
        helper.setBlock(reactor, ModBlocks.PLASMA_REACTOR.get());
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST, Direction.UP));
        helper.setBlock(battery, battery(Direction.DOWN));
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        ItemStack powder = new ItemStack(Items.BLAZE_POWDER, 3);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) == 0, "acesa sem combustivel");
            ((Operable) helper.getLevel().getBlockEntity(helper.absolutePos(reactor))).useItem(powder, helper.makeMockPlayer(GameType.SURVIVAL));
        });
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(powder.isEmpty() && helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) >= 12, "lampada a " + read(helper, lamp, Quantity.VOLTAGE) + " V");
            helper.assertTrue(read(helper, battery, Quantity.ENERGY) > 10_000.0, "a bateria so guardou " + read(helper, battery, Quantity.ENERGY));
            helper.getLevel().destroyBlock(helper.absolutePos(reactor), true);
        });
        helper.runAfterDelay(310, () -> {
            helper.assertItemEntityCountIs(Items.BLAZE_POWDER, reactor, 3.0, 2);
            helper.succeed();
        });
    }

    private static void crank(GameTestHelper helper, BlockPos at, boolean back) {
        ((HandCrankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at))).turn(back);
    }

    /** Manivela, gerador e lampada, sem combustivel nenhum: acende girando para qualquer lado e apaga ao soltar. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void crankLightsALamp(GameTestHelper helper) {
        BlockPos crank = at(2);
        BlockPos lamp = at(4);
        helper.setBlock(crank, ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.WEST));
        helper.setBlock(at(3), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(crank, player);
        helper.onEachTick(() -> {
            if (helper.getTick() < 500) {
                crank(helper, crank, helper.getTick() >= 200);
            }
        });
        helper.runAtTickTime(198, () -> {
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 0, "nao acendeu a " + omega(helper, crank) + " rad/s");
            helper.assertTrue(omega(helper, crank) > 15.0, "girou a " + omega(helper, crank));
        });
        helper.runAtTickTime(498, () -> {
            helper.assertTrue(omega(helper, crank) < -15.0, "ao contrario, girou a " + omega(helper, crank));
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 0, "ao contrario nao acendeu");
        });
        helper.runAtTickTime(600, () -> {
            helper.assertTrue(omega(helper, crank) == 0.0 && helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) == 0, "continuou sozinha");
            helper.succeed();
        });
    }

    /** A forca de um braco move uma maquina leve. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void crankDrivesASeparator(GameTestHelper helper) {
        helper.setBlock(at(2), ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.WEST));
        helper.setBlock(at(3), ModBlocks.PROCESSING.get(ProcessKind.SEPARATOR).get().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        put(helper, at(3), new ItemStack(Items.GRAVEL, 8));
        helper.onEachTick(() -> crank(helper, at(2), false));
        helper.succeedWhen(() -> helper.assertTrue(count(inventory(helper, at(3), Direction.DOWN), Items.FLINT) > 0, "nao peneirou nada a " + omega(helper, at(2)) + " rad/s"));
    }

    /** Uma queda de agua gira a roda, o gerador e a lampada; um bloco no caminho a trava; sem agua, para. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void waterfallTurnsAWheel(GameTestHelper helper) {
        BlockPos wheel = at(2);
        BlockPos lamp = at(4);
        BlockPos pool = wheel.south().below(2);
        for (BlockPos p : List.of(pool.below(), pool.north(), pool.south(), pool.east(), pool.west())) {
            helper.setBlock(p, Blocks.GLASS);
        }
        helper.setBlock(wheel, ModBlocks.WATER_WHEEL.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(at(3), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(lamp, ModBlocks.ELECTRIC_LAMP.get());
        BlockPos spring = wheel.south(2).above(2); // canal de um bloco, que despeja a agua na borda da roda
        for (BlockPos p : List.of(spring.below(), spring.south(), spring.east(), spring.west())) {
            helper.setBlock(p, Blocks.GLASS);
        }
        helper.setBlock(spring, Blocks.WATER);
        helper.runAtTickTime(ONE_MINUTE / 4, () -> {
            helper.assertTrue(omega(helper, wheel) > 15.0, "a roda gira a " + omega(helper, wheel) + " rad/s");
            helper.assertTrue(helper.getBlockState(lamp).getValue(ElectricLampBlock.LEVEL) > 0, "nao acendeu");
            helper.setBlock(wheel.north(), Blocks.STONE);
        });
        helper.runAtTickTime(ONE_MINUTE / 2, () -> {
            helper.assertTrue(omega(helper, wheel) == 0.0, "atravessou a pedra a " + omega(helper, wheel));
            helper.setBlock(wheel.north(), Blocks.AIR);
        });
        helper.runAtTickTime(3 * ONE_MINUTE / 4, () -> {
            helper.assertTrue(omega(helper, wheel) > 15.0, "nao voltou a girar");
            helper.setBlock(spring, Blocks.AIR);
        });
        helper.runAtTickTime(ONE_MINUTE + ONE_MINUTE / 4, () -> {
            helper.assertTrue(omega(helper, wheel) == 0.0, "girou sem agua a " + omega(helper, wheel));
            helper.succeed();
        });
    }

    private static BlockState battery(Direction terminals) {
        return ModBlocks.BATTERIES.get(BatteryTier.BASIC).get().defaultBlockState().setValue(BatteryBlock.TERMINALS, terminals);
    }

    /** Terminais encostados no gerador, ou um cabo encostado num lado sem terminais: nada passa. Cabo nos terminais: carrega. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void batteryOnlyTakesACableOnItsTerminals(GameTestHelper helper) {
        BlockPos battery = at(3);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(battery, battery(Direction.WEST));
        helper.setBlock(at(2).above(), cable(Direction.EAST, Direction.DOWN));
        helper.setBlock(battery.above(), cable(Direction.WEST, Direction.DOWN));
        helper.runAfterDelay(ONE_MINUTE / 4, () -> {
            helper.assertTrue(read(helper, battery.above(), Quantity.VOLTAGE) > 80.0, "o cabo nem tem tensao");
            helper.assertTrue(read(helper, battery, Quantity.ENERGY) == 0.0, "carregou sem cabo nos terminais: " + read(helper, battery, Quantity.ENERGY) + " J");
            helper.setBlock(battery, battery(Direction.UP));
            helper.runAfterDelay(ONE_MINUTE / 4, () -> {
                helper.assertTrue(read(helper, battery, Quantity.ENERGY) > 1000.0, "nao carregou pelo cabo");
                helper.succeed();
            });
        });
    }

    /** Entre cabos, liso; num aparelho, plugue; num lado sem contato, nada. E a corrente mostrada vai do gerador para a lampada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void cablePlugsIntoMachinesAndShowsTheFlow(GameTestHelper helper) {
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(5), ModBlocks.ELECTRIC_LAMP.get());
        for (BlockPos p : List.of(at(3), at(4))) {
            BlockPos there = helper.absolutePos(p);
            helper.getLevel().setBlock(there, Block.updateFromNeighbourShapes(cable(), helper.getLevel(), there), Block.UPDATE_ALL);
        }
        helper.setBlock(at(4).above(), battery(Direction.UP)); // os terminais dela estao do outro lado
        BlockState first = helper.getBlockState(at(3));
        BlockState second = helper.getBlockState(at(4));
        helper.assertTrue(first.getValue(ElectricCableBlock.SIDES.get(Direction.WEST)) == ElectricCableBlock.Link.PLUG
                && first.getValue(ElectricCableBlock.SIDES.get(Direction.EAST)) == ElectricCableBlock.Link.CABLE, "primeiro cabo: " + first);
        helper.assertTrue(second.getValue(ElectricCableBlock.SIDES.get(Direction.EAST)) == ElectricCableBlock.Link.PLUG
                && second.getValue(ElectricCableBlock.SIDES.get(Direction.UP)) == ElectricCableBlock.Link.NONE, "segundo cabo: " + second);
        helper.runAfterDelay(ONE_MINUTE / 6, () -> {
            for (BlockPos p : List.of(at(3), at(4))) {
                int flow = helper.getLevel().getBlockEntity(helper.absolutePos(p)) instanceof ElectricCableBlockEntity c ? c.flow() : 0;
                helper.assertTrue(CableFlow.level(flow, Face.EAST) > 0 && CableFlow.outward(flow, Face.EAST) && CableFlow.level(flow, Face.WEST) > 0
                        && !CableFlow.outward(flow, Face.WEST), "corrente em " + p + ": " + Integer.toHexString(flow));
            }
            helper.setBlock(at(5), Blocks.AIR);
            helper.assertTrue(!ElectricCableBlock.linked(helper.getBlockState(at(4)), Direction.EAST), "o plugue ficou no ar");
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(at(3))) instanceof ElectricCableBlockEntity c && c.flow() == 0, "corrente sem aparelho");
                helper.succeed();
            });
        });
    }

    /** Colocada olhando para qualquer lado, os terminais apontam para onde apontaria a cabeca de um pistao. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void batteryPointsLikeAPiston(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(ModBlocks.BATTERIES.get(BatteryTier.BASIC).get());
        BlockPos there = helper.absolutePos(at(4));
        Set<Direction> seen = EnumSet.noneOf(Direction.class);
        for (float pitch : new float[] {-90.0F, -50.0F, 0.0F, 30.0F, 50.0F, 90.0F}) {
            for (float yaw = 0.0F; yaw < 360.0F; yaw += 30.0F) {
                player.setXRot(pitch);
                player.setYRot(yaw);
                player.setYHeadRot(yaw);
                BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(there), Direction.UP, there, false));
                Direction piston = Blocks.PISTON.getStateForPlacement(context).getValue(BlockStateProperties.FACING);
                Direction battery = ModBlocks.BATTERIES.get(BatteryTier.BASIC).get().getStateForPlacement(context).getValue(BatteryBlock.TERMINALS);
                helper.assertTrue(battery == piston, "olhando para " + yaw + ", " + pitch + ": bateria " + battery + ", pistao " + piston);
                seen.add(battery);
            }
        }
        helper.assertTrue(seen.size() == 6, "so apontou para " + seen);
        helper.succeed();
    }

    /** Quebrada, em pe de novo ou num veiculo, a carga e a mesma. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 2 * ONE_MINUTE)
    public static void batteryKeepsItsChargeWhenMoved(GameTestHelper helper) {
        BlockPos battery = at(4);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), cable(Direction.WEST, Direction.EAST));
        helper.setBlock(battery, battery(Direction.WEST));
        helper.runAfterDelay(ONE_MINUTE, () -> {
            helper.assertTrue(helper.getBlockState(battery).toString().contains("light=charging"), "luz errada: " + helper.getBlockState(battery));
            helper.setBlock(at(2), Blocks.AIR);
            double stored = read(helper, battery, Quantity.ENERGY);
            helper.assertTrue(stored > 10_000.0, "so guardou " + stored + " J");
            helper.getLevel().destroyBlock(helper.absolutePos(battery), true);
            helper.runAfterDelay(2, () -> {
                List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(battery)).inflate(3.0));
                helper.assertTrue(dropped.size() == 1 && dropped.get(0).getItem().has(ModDataComponents.BATTERY.get()), "a carga nao veio no item");
                ItemStack stack = dropped.get(0).getItem().copy();
                dropped.get(0).discard();
                helper.assertTrue(stack.isBarVisible() && stack.getBarWidth() >= 0, "sem barra de carga");
                Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                BlockPos there = helper.absolutePos(battery);
                stack.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                        new BlockHitResult(Vec3.atCenterOf(there), Direction.UP, there, false)));
                helper.assertTrue(helper.getBlockState(battery).is(ModBlocks.BATTERIES.get(BatteryTier.BASIC).get()), "nao foi colocada");
                helper.assertTrue(helper.getBlockState(battery).toString().contains("charge=1"), "barras erradas: " + helper.getBlockState(battery));
                double placed = read(helper, battery, Quantity.ENERGY);
                helper.assertTrue(Math.abs(placed - stored) < 0.001 * stored, stored + " J viraram " + placed + " J");
                StructureManager manager = StructureManager.get(helper.getLevel());
                AssemblyResult<BlockSnapshot> made = manager.assemble(SelectionRequest.of(LevelStructureView.toGridPos(there), SelectionMode.CONNECTED,
                        StructureLimits.of(MechanicaConfig.serverSettings())));
                helper.assertTrue(made.structure() != null, "montagem: " + made.status());
                manager.disassemble(made.structure().id());
                double carried = read(helper, battery, Quantity.ENERGY);
                helper.assertTrue(Math.abs(carried - placed) < 0.001 * placed, "no veiculo, " + placed + " J viraram " + carried + " J");
                helper.succeed();
            });
        });
    }

    /** Bateria nunca usada volta igual a uma nova, e se empilha com elas. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void unusedBatteryStaysNew(GameTestHelper helper) {
        BlockPos pos = at(4);
        helper.setBlock(pos, ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get());
        helper.runAfterDelay(20, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
            helper.runAfterDelay(2, () -> {
                List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3.0));
                helper.assertTrue(dropped.size() == 1 && ItemStack.isSameItemSameComponents(dropped.get(0).getItem(),
                        new ItemStack(ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get())), "nao voltou nova");
                helper.succeed();
            });
        });
    }

    /** Transformador, aquecedor em alta tensao e condutor de calor: a caldeira esquenta sem fogo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 3 * ONE_MINUTE)
    public static void electricHeatReachesABoiler(GameTestHelper helper) {
        BlockPos heater = at(4);
        BlockPos boiler = at(6);
        engine(helper);
        helper.setBlock(at(2), rotary(ModBlocks.GENERATOR.get(), Direction.EAST));
        helper.setBlock(at(3), ModBlocks.TRANSFORMER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(heater, ModBlocks.ELECTRIC_HEATER.get());
        helper.setBlock(boiler, ModBlocks.BOILER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(at(5), pipe(ModBlocks.HEAT_CONDUCTOR.get(), Direction.WEST, Direction.EAST));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(boiler, player); // seca, ela nao aceita calor
        double cold = read(helper, boiler, Quantity.TEMPERATURE);
        helper.succeedWhen(() -> {
            helper.assertTrue(read(helper, heater, Quantity.VOLTAGE) > 300.0, "aquecedor a " + read(helper, heater, Quantity.VOLTAGE) + " V");
            helper.assertTrue(read(helper, boiler, Quantity.TEMPERATURE) > cold + 3.0, "caldeira a " + read(helper, boiler, Quantity.TEMPERATURE) + " K");
        });
    }

    /** Quebrar um contêiner cheio solta um item so, com tudo dentro. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void brokenContainerKeepsItsContents(GameTestHelper helper) {
        BlockPos pos = at(4);
        helper.setBlock(pos, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get());
        put(helper, pos, new ItemStack(Items.DIAMOND, 5));
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3.0));
            helper.assertTrue(dropped.size() == 1, dropped.size() + " itens no chao");
            helper.assertTrue(dropped.get(0).getItem().has(ModDataComponents.STORED.get()), "o conteudo se perdeu");
            helper.succeed();
        });
    }

    /** Dados estragados: nada sai do bloco, e o original continua guardado, sem duplicar. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void unreadableContainerIsPreserved(GameTestHelper helper) {
        BlockPos pos = at(4);
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        helper.setBlock(pos, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get());
        put(helper, pos, new ItemStack(Items.DIAMOND, 5));
        PersistentBlockEntity block = (PersistentBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        CompoundTag broken = block.saveWithFullMetadata(registries);
        broken.getCompound("items").putInt("Size", 3);
        block.loadWithComponents(broken, registries);
        helper.assertTrue(block.hasUnreadableData(), "aceitou um inventario do tamanho errado");
        helper.assertTrue(count(inventory(helper, pos, Direction.UP), Items.DIAMOND) == 0, "da para tirar itens que tambem estao na copia");
        helper.assertTrue(broken.getCompound("items").equals(block.saveWithFullMetadata(registries).getCompound("items")), "a copia mudou");
        helper.succeed();
    }

    private static void glue(GameTestHelper helper, Player player, BlockPos pos) {
        ItemStack stack = player.getMainHandItem();
        BlockPos real = helper.absolutePos(pos);
        stack.onItemUseFirst(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(real), Direction.UP, real, false)));
    }

    /** Nucleo, tabua e bau com diamantes colados, e uma pedra encostada sem cola; retorna o jogador, ja de mao vazia. */
    private static Player gluedCore(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.setBlock(at(3), ModBlocks.PHYSICS_CORE.get());
        helper.setBlock(at(4), Blocks.OAK_PLANKS);
        helper.setBlock(at(5), Blocks.CHEST);
        helper.setBlock(at(6), Blocks.STONE);
        put(helper, at(5), new ItemStack(Items.DIAMOND, 5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRONG_GLUE.get()));
        glue(helper, player, at(3));
        glue(helper, player, at(5));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return player;
    }

    /** A estrutura solta que tem o bau do teste; nulo se nenhuma. */
    static UUID loose(GameTestHelper helper) {
        Vec3 near = Vec3.atCenterOf(helper.absolutePos(at(4)));
        return StructureManager.get(helper.getLevel()).nearest(near.x, near.y, near.z, 6.0).orElse(null);
    }

    /** So o colado vai junto; ele cai, e desmontado volta a ser bloco, com o conteudo e ainda colado. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void theCoreReleasesOnlyWhatIsGlued(GameTestHelper helper) {
        Player player = gluedCore(helper);
        helper.useBlock(at(3), player);
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.records().get(id).structure().parts().size() == 3, "nao soltou os tres blocos");
        double top = manager.records().get(id).state().position().y();
        helper.assertBlockPresent(Blocks.AIR, at(5));
        helper.assertBlockPresent(Blocks.STONE, at(6));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(manager.records().get(id).state().position().y() < top - 1.0, "nao caiu")).thenIdle(40).thenExecute(() -> {
            StructureManager.Disassembly d = manager.disassemble(id);
            helper.assertTrue(d.result() != null && d.result().status() == DisassemblyResult.Status.PLACED, "nao voltou: " + d);
            BlockPos chest = null;
            BlockPos core = null;
            for (GridPos p : d.result().positions()) {
                BlockPos pos = LevelStructureView.toBlockPos(p);
                chest = helper.getLevel().getBlockState(pos).is(Blocks.CHEST) ? pos : chest;
                core = helper.getLevel().getBlockState(pos).is(ModBlocks.PHYSICS_CORE.get()) ? pos : core;
            }
            helper.assertTrue(chest != null && core != null, "faltou bloco");
            helper.assertTrue(count(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, chest, Direction.UP), Items.DIAMOND) == 5, "o conteudo se perdeu");
            helper.assertTrue(!helper.getLevel().getBlockState(core).getValue(PhysicsCoreBlock.ACTIVE), "o nucleo ficou aceso");
            ((Operable) helper.getLevel().getBlockEntity(core)).useEmptyHand(player); // ainda colado: solta de novo sem mais cola
            UUID again = loose(helper);
            helper.assertTrue(again != null && manager.records().get(again).structure().parts().size() == 3, "a cola se perdeu");
            manager.disassemble(again);
        }).thenSucceed();
    }

    /** Uma helice presa so pelo eixo, embaixo de tudo, vai com o veiculo; o piso, nao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void whatHangsFromAShaftGoesWithTheVehicle(GameTestHelper helper) {
        BlockPos seat = at(3).above();
        helper.setBlock(at(2).above(), ModBlocks.COCKPIT.get());
        helper.setBlock(seat, ModBlocks.VEHICLE_SEAT.get());
        helper.setBlock(at(3), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(at(4), ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X)); // a armacao so encosta no eixo
        helper.setBlock(at(5), ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(6), ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.DOWN));
        helper.setBlock(at(6).below(), ModBlocks.PROPELLER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(at(6).below(2), Blocks.STONE);
        helper.useBlock(at(2).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao montou");
        int parts = manager.records().get(id).structure().parts().size();
        manager.disassemble(id);
        helper.assertTrue(parts == 7, "foram " + parts + " blocos");
        helper.succeed();
    }

    /** Clique troca a mola, agachado troca o tamanho; o motor pesado aceita varias pilhas de carvao, e o compacto, duas. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void wheelsAndEnginesComeInSizes(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(at(2), ModBlocks.VEHICLE_WHEEL.get());
        helper.useBlock(at(2), player);
        player.setShiftKeyDown(true);
        helper.useBlock(at(2), player);
        helper.useBlock(at(2), player);
        player.setShiftKeyDown(false);
        WheelSpec spec = WheelBlock.spec(helper.getBlockState(at(2)));
        helper.assertTrue(spec.equals(new WheelSpec(WheelSize.LARGE, Suspension.SOFT)), "virou " + spec);
        int x = 4;
        for (EngineSize size : new EngineSize[] {EngineSize.COMPACT, EngineSize.HEAVY}) {
            helper.setBlock(at(x), size == EngineSize.HEAVY ? ModBlocks.HEAVY_ENGINE.get() : ModBlocks.COMPACT_ENGINE.get());
            int used = 0;
            for (int i = 0; i < 12; i++) {
                ItemStack coal = new ItemStack(Items.CHARCOAL, 64);
                player.setItemInHand(InteractionHand.MAIN_HAND, coal);
                helper.useBlock(at(x), player);
                used += 64 - coal.getCount();
            }
            helper.assertTrue(used == size.tank(), size + " guardou " + used);
            x += 2;
        }
        helper.succeed();
    }

    /** Embreagem, mesmo solta no mundo, e correia levam junto o que vem depois delas. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void clutchAndBeltGoWithTheVehicle(GameTestHelper helper) {
        BlockPos far = at(7).above(2);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.setBlock(at(2).above(), ModBlocks.COCKPIT.get());
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get());
        helper.setBlock(at(3), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(at(4), ModBlocks.SPEED_CONTROLLER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(5), ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(6), ModBlocks.CLUTCH.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(7), ModBlocks.PULLEY.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(far, ModBlocks.PULLEY.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(far.east(), ModBlocks.PROPELLER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRIVE_BELT.get(), 8));
        helper.useBlock(at(7), player);
        helper.useBlock(far, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(at(6), player);
        player.setShiftKeyDown(false);
        helper.runAfterDelay(20, () -> {
            helper.useBlock(at(2).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
            StructureManager manager = StructureManager.get(helper.getLevel());
            UUID id = loose(helper);
            helper.assertTrue(id != null, "nao montou");
            int parts = manager.records().get(id).structure().parts().size();
            manager.disassemble(id);
            helper.assertTrue(parts == 9, "foram " + parts + " blocos");
            helper.succeed();
        });
    }

    /** Redstone tambem solta, e um bloco quebrado leva a cola dele embora. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void redstoneStartsTheCore(GameTestHelper helper) {
        gluedCore(helper);
        helper.destroyBlock(at(5));
        helper.setBlock(at(5), Blocks.COBBLESTONE);
        helper.setBlock(at(3).above(), Blocks.REDSTONE_BLOCK);
        StructureManager manager = StructureManager.get(helper.getLevel());
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(loose(helper) != null, "o sinal nao soltou")).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, at(5));
            helper.assertTrue(manager.records().get(loose(helper)).structure().parts().size() == 2, "a cola do bloco quebrado ficou");
            manager.disassemble(loose(helper));
        }).thenSucceed();
    }

    private static BlockState bearing(Direction front) {
        return ModBlocks.SWIVEL_BEARING.get().defaultBlockState().setValue(SwivelBearingBlock.FACING, front);
    }

    /** Uma vara de tres blocos em pe na frente do mancal, com um bau na ponta; retorna o jogador, ja de mao vazia. */
    private static Player gluedArm(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        engine(helper);
        helper.setBlock(at(2), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(at(3), bearing(Direction.EAST));
        helper.setBlock(at(4), Blocks.OAK_PLANKS);
        helper.setBlock(at(4).above(), Blocks.OAK_PLANKS);
        helper.setBlock(at(4).above(2), Blocks.CHEST);
        put(helper, at(4).above(2), new ItemStack(Items.DIAMOND, 5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRONG_GLUE.get()));
        glue(helper, player, at(4));
        glue(helper, player, at(4).above(2));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return player;
    }

    private static double angle(GameTestHelper helper, UUID id) {
        return StructureManager.get(helper.getLevel()).records().get(id).mount().value();
    }

    private static void assertArmIsBack(GameTestHelper helper) {
        helper.assertTrue(loose(helper) == null, "ainda girando");
        helper.assertBlockPresent(Blocks.OAK_PLANKS, at(4));
        helper.assertBlockPresent(Blocks.OAK_PLANKS, at(4).above());
        helper.assertTrue(count(inventory(helper, at(4).above(2), Direction.UP), Items.DIAMOND) == 5, "o conteudo se perdeu");
    }

    /** O motor gira a vara; outro clique a leva de volta ao lugar, com o conteudo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void theBearingTurnsWhatIsGlued(GameTestHelper helper) {
        Player player = gluedArm(helper);
        helper.useBlock(at(3), player);
        UUID id = loose(helper);
        helper.assertTrue(id != null && StructureManager.get(helper.getLevel()).records().get(id).structure().parts().size() == 3, "nao prendeu os tres blocos");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(Math.abs(angle(helper, id)) > 1.5, "girou so " + angle(helper, id))).thenExecute(() -> {
            Vec3 hub = Vec3.atCenterOf(helper.absolutePos(at(4)));
            double x = StructureManager.get(helper.getLevel()).records().get(id).state().position().x();
            helper.assertTrue(Math.abs(x - hub.x) < 0.01, "saiu do plano: " + (x - hub.x)); // nem cai nem escorrega
            helper.useBlock(at(3), player);
        }).thenWaitUntil(() -> assertArmIsBack(helper)).thenSucceed();
    }

    /** Um bloco no caminho para a vara, sem quebrar nada; quebrar o mancal devolve os blocos. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void aBlockInTheWayStopsTheBearing(GameTestHelper helper) {
        Player player = gluedArm(helper);
        for (int side : new int[] {-2, 2}) {
            helper.setBlock(at(4).offset(0, 1, side), Blocks.STONE);
        }
        helper.useBlock(at(3), player);
        UUID id = loose(helper);
        helper.startSequence().thenIdle(ONE_MINUTE / 4).thenExecute(() -> {
            double stopped = Math.abs(angle(helper, id));
            helper.assertTrue(stopped > 0.05 && stopped < 1.2, "parou em " + stopped);
            helper.getLevel().destroyBlock(helper.absolutePos(at(3)), false);
        }).thenWaitUntil(() -> assertArmIsBack(helper)).thenSucceed();
    }

    /** Com o curso de um quarto de volta a porta para aberta, e pode virar blocos assim. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void aDoorStopsAfterAQuarterTurn(GameTestHelper helper) {
        BlockPos hinge = at(3).above(2);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.setBlock(at(2), ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        put(helper, at(2), new ItemStack(Items.COAL, 16));
        helper.setBlock(at(3), ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.UP));
        helper.setBlock(hinge.below(), bearing(Direction.UP));
        helper.setBlock(hinge, Blocks.COPPER_BLOCK);
        helper.setBlock(hinge.east(), Blocks.OAK_PLANKS);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRONG_GLUE.get()));
        glue(helper, player, hinge);
        glue(helper, player, hinge.east());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(hinge.below(), player);
        player.setShiftKeyDown(false);
        helper.useBlock(hinge.below(), player);
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao prendeu");
        helper.startSequence().thenIdle(ONE_MINUTE / 2).thenExecute(() -> {
            helper.assertTrue(Math.abs(Math.abs(angle(helper, id)) - Math.PI / 2) < 1.0e-9, "parou em " + angle(helper, id));
            helper.useBlock(hinge.below(), player);
        }).thenWaitUntil(() -> {
            helper.assertTrue(loose(helper) == null, "nao virou blocos");
            helper.assertBlockPresent(Blocks.COPPER_BLOCK, hinge);
            helper.assertBlockPresent(Blocks.AIR, hinge.east());
            helper.assertTrue(helper.getBlockState(hinge.north()).is(Blocks.OAK_PLANKS) || helper.getBlockState(hinge.south()).is(Blocks.OAK_PLANKS), "a porta sumiu");
        }).thenSucceed();
    }

    private static final BlockPos PISTON = at(3).below();

    /** Pistao para cima com alcance de dois blocos, segurando um bau com diamantes e uma tabua colados. */
    private static Player pistonLift(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.setBlock(PISTON.offset(-1, -1, 0), ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        put(helper, PISTON.offset(-1, -1, 0), new ItemStack(Items.COAL, 16));
        helper.setBlock(PISTON.below(), ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.UP));
        helper.setBlock(PISTON, ModBlocks.SCREW_PISTON.get().defaultBlockState().setValue(ScrewPistonBlock.FACING, Direction.UP));
        helper.setBlock(at(3), Blocks.CHEST);
        helper.setBlock(at(4), Blocks.OAK_PLANKS);
        put(helper, at(3), new ItemStack(Items.DIAMOND, 5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRONG_GLUE.get()));
        glue(helper, player, at(3));
        glue(helper, player, at(4));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        for (int i = 0; i < 6; i++) { // 4 -> 8 -> 1 -> 2
            helper.useBlock(PISTON, player);
        }
        player.setShiftKeyDown(false);
        return player;
    }

    private static void assertLiftAt(GameTestHelper helper, int height) {
        helper.assertTrue(loose(helper) == null, "ainda presa");
        helper.assertBlockPresent(Blocks.OAK_PLANKS, at(4).above(height));
        helper.assertTrue(count(inventory(helper, at(3).above(height), Direction.UP), Items.DIAMOND) == 5, "o conteudo se perdeu");
    }

    /** Sobe com um porco em cima, vira blocos la, e com redstone desce de novo com ele. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void thePistonLiftsAndComesBack(GameTestHelper helper) {
        Player player = pistonLift(helper);
        helper.useBlock(PISTON, player);
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao prendeu");
        Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, at(4).above());
        double floor = pig.getY();
        helper.startSequence().thenIdle(ONE_MINUTE / 4).thenExecute(() -> {
            helper.assertTrue(Math.abs(angle(helper, id)) == 2.0, "parou em " + angle(helper, id));
            helper.assertTrue(Math.abs(pig.getY() - floor - 2.0) < 0.1, "o porco subiu " + (pig.getY() - floor));
            helper.useBlock(PISTON, player);
        }).thenWaitUntil(() -> assertLiftAt(helper, 2)).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.AIR, at(3));
            helper.setBlock(PISTON.north(), Blocks.REDSTONE_BLOCK);
            helper.useBlock(PISTON, player);
            helper.assertTrue(loose(helper) != null, "nao prendeu com a haste esticada");
        }).thenIdle(ONE_MINUTE / 6).thenExecute(() -> {
            helper.assertTrue(angle(helper, loose(helper)) == 0.0, "voltou ate " + angle(helper, loose(helper)));
            helper.assertTrue(Math.abs(pig.getY() - floor) < 0.1, "o porco ficou a " + (pig.getY() - floor));
            pig.discard();
            helper.useBlock(PISTON, player);
        }).thenWaitUntil(() -> assertLiftAt(helper, 0)).thenSucceed();
    }

    /** Um teto no caminho para o pistao; quebrado, ele deixa os blocos onde estao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = ONE_MINUTE)
    public static void aCeilingStopsThePiston(GameTestHelper helper) {
        Player player = pistonLift(helper);
        helper.setBlock(at(4).above(2), Blocks.STONE);
        helper.useBlock(PISTON, player);
        UUID id = loose(helper);
        helper.startSequence().thenIdle(ONE_MINUTE / 4).thenExecute(() -> {
            helper.assertTrue(Math.abs(Math.abs(angle(helper, id)) - 1.0) < 0.11, "parou em " + angle(helper, id));
            helper.getLevel().destroyBlock(helper.absolutePos(PISTON), false);
        }).thenWaitUntil(() -> assertLiftAt(helper, 1)).thenExecute(() -> helper.assertBlockPresent(Blocks.STONE, at(4).above(2))).thenSucceed();
    }

    /** Um veiculo pesa o que os blocos dele dizem, e carvao e gas voltam com eles ao desmontar. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void vehicleKeepsItsFuelAndGas(GameTestHelper helper) {
        BlockPos cockpit = at(3).above();
        BlockPos engine = at(5).above();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int x = 3; x <= 5; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(cockpit.east(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(engine, ModBlocks.VEHICLE_ENGINE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64));
        helper.useBlock(engine, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HYDROGEN_CYLINDER.get(), 16));
        helper.useBlock(cockpit, player);
        String fuel = report(helper, engine);
        String gas = report(helper, cockpit);
        StructureManager manager = StructureManager.get(helper.getLevel());
        AssemblyResult<BlockSnapshot> made = manager.assemble(SelectionRequest.of(LevelStructureView.toGridPos(helper.absolutePos(cockpit)), SelectionMode.CONNECTED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
        helper.assertTrue(made.structure() != null && made.structure().parts().size() == 6, "montagem: " + made.status());
        helper.assertTrue(Math.abs(made.structure().massKg() - (3 * 25 + 40 + 15 + 150)) < 1.0e-6, made.structure().massKg() + " kg");
        StructureManager.Disassembly back = manager.disassemble(made.structure().id());
        helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "desmontagem falhou");
        helper.assertTrue(report(helper, engine).equals(fuel) && report(helper, cockpit).equals(gas), report(helper, engine) + ", " + report(helper, cockpit));
        helper.getLevel().destroyBlock(helper.absolutePos(engine), true);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(engine)).inflate(3.0)).stream()
                    .mapToInt(e -> e.getItem().is(Items.CHARCOAL) ? e.getItem().getCount() : 0).sum() == 64, "o carvao nao voltou");
            helper.succeed();
        });
    }

    /** Sem carvao o motor nao pega e o painel diz por que; abastecido sem desmontar, pega e gasta o previsto. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void engineNeedsCoalToStart(GameTestHelper helper) {
        BlockPos cockpit = at(3).above();
        BlockPos engine = at(5).above();
        for (int x = 3; x <= 5; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(cockpit.east(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(engine, ModBlocks.VEHICLE_ENGINE.get());
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao montou");
        PilotActions key = new PilotActions(true, 0, false);
        ItemStack coal = new ItemStack(Items.COAL, 64);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double[] full = new double[1];
        helper.startSequence().thenExecute(() -> manager.control(id, PilotKeys.NONE, key)).thenIdle(5)
                .thenExecute(() -> assertPanel(helper, manager.panel(id), VehicleState.STARTING, false)).thenIdle(35)
                .thenExecute(() -> {
                    assertPanel(helper, manager.panel(id), VehicleState.OFF, true);
                    GridPos tank = LevelStructureView.toGridPos(helper.absolutePos(engine).subtract(helper.absolutePos(cockpit))); // contado a partir do painel
                    helper.assertTrue(manager.refuel(id, tank, new ItemStack(Items.STICK), player) == null, "aceitou graveto");
                    helper.assertTrue(manager.refuel(id, tank, coal, player) != null && coal.isEmpty(), "sobrou " + coal);
                    full[0] = manager.panel(id).fuel();
                    helper.assertTrue(Math.abs(full[0] - 0.25) < 1.0e-9, "tanque em " + full[0]);
                    manager.control(id, PilotKeys.NONE, key);
                }).thenIdle(100).thenExecute(() -> {
                    Instruments now = manager.panel(id);
                    assertPanel(helper, now, VehicleState.READY, false);
                    // 300 kW a 5% parado, com 15% de rendimento: 100 kW por uns 77 ticks
                    double burnt = (full[0] - now.fuel()) * EngineSize.STANDARD.tank() * 80_000 * 50.0;
                    helper.assertTrue(burnt > 0.7 * 100_000 * 77 / 20.0 && burnt < 1.3 * 100_000 * 77 / 20.0, "gastou " + burnt + " J");
                    helper.assertTrue(now.fuelMinutes() > 1.0, now.fuelMinutes() + " min");
                    manager.control(id, PilotKeys.NONE, key);
                }).thenIdle(2).thenExecute(() -> {
                    assertPanel(helper, manager.panel(id), VehicleState.OFF, false);
                    manager.disassemble(id);
                }).thenSucceed();
    }

    private static void assertPanel(GameTestHelper helper, Instruments panel, VehicleState state, boolean dry) {
        helper.assertTrue(panel.state() == state && panel.warnings().contains(VehicleState.Warning.NO_FUEL) == dry, panel.toString());
    }

    /** O caminho do aco inteiro, so com cliques: ferro e po de carvao na fundicao, molde na mesa, lingote na mao. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 12000)
    public static void steelFromTheFoundry(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos foundry = at(4);
        BlockPos table = foundry.south();
        helper.setBlock(foundry, ModBlocks.FOUNDRY.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        helper.setBlock(table, ModBlocks.CASTING_TABLE.get());
        for (ItemStack stack : List.of(new ItemStack(Items.COAL, 64), new ItemStack(Items.IRON_INGOT, 8), new ItemStack(ModItems.COAL_DUST.get(), 1))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.useBlock(foundry, player);
            helper.assertTrue(stack.isEmpty(), "a fundicao recusou " + stack);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INGOT_MOLD.get()));
        helper.useBlock(table, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.onEachTick(() -> helper.useBlock(table, player)); // tira o que estiver pronto
        helper.succeedWhen(() -> {
            int steel = player.getInventory().countItem(ModItems.STEEL_INGOT.get());
            helper.assertTrue(steel >= 8, steel + " de aco; fundicao: " + report(helper, foundry) + "; mesa: " + report(helper, table));
            LogUtils.getLogger().info("[aco] 8 lingotes em {} s", helper.getTick() / 20);
        });
    }

    /** Oito lingotes de aco viram um bloco de motor, com agua encostada na mesa. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 12000)
    public static void engineBlockIsCast(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos foundry = at(4);
        BlockPos table = foundry.south();
        helper.setBlock(foundry, ModBlocks.FOUNDRY.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        helper.setBlock(table, ModBlocks.CASTING_TABLE.get());
        helper.setBlock(table.east(), Blocks.WATER);
        for (ItemStack stack : List.of(new ItemStack(Items.COAL, 64), new ItemStack(ModItems.STEEL_INGOT.get(), 8))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.useBlock(foundry, player);
        }
        click(helper, table, player, ModItems.ENGINE_MOLD.get());
        helper.onEachTick(() -> helper.useBlock(table, player));
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getInventory().countItem(ModBlocks.ENGINE_BLOCK.asItem()) == 1, "fundicao: " + report(helper, foundry) + "; mesa: " + report(helper, table));
            LogUtils.getLogger().info("[aco] bloco de motor em {} s", helper.getTick() / 20);
        });
    }

    /** Pecas so na ordem; quebrado e recolocado, continua montado; ligado, gira o eixo dos dois lados e gasta; pronto, move um veiculo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 500)
    public static void engineIsBuiltPartByPart(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos engine = at(4).above();
        BlockState empty = ModBlocks.ENGINE_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        helper.setBlock(at(4), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(engine, empty);
        BlockState axle = ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        helper.setBlock(engine.west(), axle);
        helper.setBlock(engine.east(), axle);
        List<Item> parts = List.of(ModItems.CRANKSHAFT.get(), ModItems.ENGINE_PISTON.get(), ModItems.ENGINE_PISTON.get(), ModItems.FUEL_FEEDER.get(), ModItems.IGNITER.get());
        for (int i = 0; i < parts.size(); i++) {
            helper.assertTrue(click(helper, engine, player, ModItems.IGNITER.get()) == (i < 4 ? 1 : 0) || i == 4, "aceitou o magneto fora da ordem");
            if (i < 4) {
                helper.assertTrue(click(helper, engine, player, parts.get(i)) == 0, "recusou " + parts.get(i));
            }
            helper.assertBlockProperty(engine, AssembledEngineBlock.PARTS, i + 1);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(engine, player);
        helper.assertBlockProperty(engine, AssembledEngineBlock.LIT, false); // sem carvao
        player.setShiftKeyDown(true);
        helper.useBlock(engine, player);
        player.setShiftKeyDown(false);
        helper.assertBlockProperty(engine, AssembledEngineBlock.PARTS, 4);
        helper.assertTrue(player.getInventory().countItem(ModItems.IGNITER.get()) == 1, "o magneto nao voltou");
        click(helper, engine, player, ModItems.IGNITER.get());
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(engine), helper.getLevel(), helper.absolutePos(engine), null);
        helper.assertTrue(drops.size() == 1 && AssembledEngineBlock.parts(drops.get(0)) == 5, "caiu " + drops);
        helper.setBlock(engine, Blocks.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.get(0).copy());
        helper.placeAt(player, player.getMainHandItem(), engine.below(), Direction.UP);
        helper.assertBlockProperty(engine, AssembledEngineBlock.PARTS, 5);
        helper.setBlock(engine, helper.getBlockState(engine).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        ItemStack coal = new ItemStack(Items.COAL, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, coal);
        helper.useBlock(engine, player);
        helper.assertTrue(coal.isEmpty(), "nao aceitou carvao");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(2, () -> helper.useBlock(engine, player));
        // parado, 4% de 120 kW com 22% de rendimento: um carvao de 4 MJ dura uns 180 s sem carga
        helper.runAfterDelay(120, () -> {
            helper.assertBlockProperty(engine, AssembledEngineBlock.LIT, true);
            for (BlockPos p : List.of(engine.west(), engine, engine.east())) {
                double omega = ((ShaftNodeBlockEntity) helper.getBlockEntity(p)).shaftState().omega();
                helper.assertTrue(Math.abs(omega) > 20.0, p + " a " + omega + " rad/s; " + report(helper, engine));
            }
            helper.useBlock(engine, player);
            helper.assertBlockProperty(engine, AssembledEngineBlock.LIT, false);
        });
        helper.runAfterDelay(240, () -> {
            double omega = ((ShaftNodeBlockEntity) helper.getBlockEntity(engine)).shaftState().omega();
            helper.assertTrue(Math.abs(omega) < 1.0, "continuou girando a " + omega);
            helper.useBlock(engine, player); // sobe ligado para o veiculo, que precisa comecar desligado
            helper.setBlock(at(5), ModBlocks.VEHICLE_FRAME.get());
            helper.setBlock(at(6), ModBlocks.VEHICLE_FRAME.get());
            helper.setBlock(at(6).above(), ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            helper.setBlock(at(6).above().north(), ModBlocks.VEHICLE_SEAT.get());
            helper.useBlock(at(6).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
            UUID id = loose(helper);
            helper.assertTrue(id != null, "nao montou");
            StructureManager manager = StructureManager.get(helper.getLevel());
            helper.assertTrue(manager.records().get(id).structure().parts().values().stream().noneMatch(p -> p.block().state().getOptionalValue(AssembledEngineBlock.LIT).orElse(false)), "montou ligado");
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        });
        helper.runAfterDelay(320, () -> {
            StructureManager manager = StructureManager.get(helper.getLevel());
            UUID id = loose(helper);
            assertPanel(helper, manager.panel(id), VehicleState.READY, false);
            manager.disassemble(id);
            helper.succeed();
        });
    }

    /** O motor em V: etapas de mais de uma peca, radiadores em fila que esfriam, revisao com pistoes, e o desgaste que vai com o item e com o veiculo. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 300)
    public static void bigEngineNeedsCoolingAndCare(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos cooled = at(3).above();
        BlockPos alone = at(7).above();
        helper.setBlock(cooled, ModBlocks.V_ENGINE_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        click(helper, cooled, player, ModItems.HEAVY_CRANKSHAFT.get());
        helper.assertTrue(click(helper, cooled, player, ModItems.ENGINE_PISTON.get()) == 1, "aceitou um pistao so");
        for (int pair = 0; pair < 2; pair++) {
            ItemStack pistons = new ItemStack(ModItems.ENGINE_PISTON.get(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, pistons);
            helper.useBlock(cooled, player);
            helper.assertTrue(pistons.getCount() == 1, "gastou " + (3 - pistons.getCount()) + " pistoes");
        }
        List.of(ModItems.WATER_PUMP, ModItems.FUEL_FEEDER, ModItems.IGNITER).forEach(i -> click(helper, cooled, player, i.get()));
        helper.assertBlockProperty(cooled, AssembledEngineBlock.PARTS, 6);
        helper.setBlock(alone, helper.getBlockState(cooled));
        helper.setBlock(cooled.above(), ModBlocks.ENGINE_RADIATOR.get());
        helper.setBlock(cooled.above(2), ModBlocks.ENGINE_RADIATOR.get());
        for (BlockPos p : List.of(cooled, alone)) {
            BlockEntity block = helper.getBlockEntity(p);
            CompoundTag tag = block.saveWithoutMetadata(helper.getLevel().registryAccess());
            tag.putDouble("kelvin", 450.0);
            tag.putDouble("wear", 0.6);
            block.loadWithComponents(tag, helper.getLevel().registryAccess());
        }
        helper.runAfterDelay(200, () -> {
            double a = kelvin(helper, cooled);
            double b = kelvin(helper, alone);
            // 130 kJ/K: em 10 s, 1700 W/K tiram 12% da diferenca, e 6100 W/K, 37%
            helper.assertTrue(b - a > 25.0 && b < 445.0, "com radiador " + a + " K, sem " + b + " K");
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(alone), helper.getLevel(), helper.absolutePos(alone), helper.getBlockEntity(alone));
            helper.assertTrue(drops.size() == 1 && drops.get(0).getOrDefault(ModDataComponents.ENGINE_WEAR.get(), 0.0) > 0.59, "caiu " + drops);
            helper.assertTrue(click(helper, alone, player, ModItems.ENGINE_PISTON.get()) == 1, "revisao com um pistao so");
            ItemStack pistons = new ItemStack(ModItems.ENGINE_PISTON.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, pistons);
            helper.useBlock(alone, player);
            helper.assertTrue(pistons.isEmpty() && saved(helper, alone).getDouble("wear") == 0.0, "nao fez a revisao");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.setBlock(at(3), ModBlocks.VEHICLE_FRAME.get());
            helper.setBlock(at(4), ModBlocks.VEHICLE_FRAME.get());
            helper.setBlock(at(4).above(), ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            helper.setBlock(at(4).above().north(), ModBlocks.VEHICLE_SEAT.get());
            helper.useBlock(at(4).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
            StructureManager manager = StructureManager.get(helper.getLevel());
            UUID id = loose(helper);
            helper.assertTrue(id != null, "nao montou");
            helper.runAfterDelay(3, () -> {
                Instruments panel = manager.panel(id);
                helper.assertTrue(Math.abs(panel.engineCelsius() + 273.15 - a) < 4.0 && panel.warnings().contains(VehicleState.Warning.WORN_ENGINE), panel.toString());
                manager.disassemble(id);
                helper.succeed();
            });
        });
    }

    private static CompoundTag saved(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess());
    }

    private static double kelvin(GameTestHelper helper, BlockPos pos) {
        return saved(helper, pos).getDouble("kelvin");
    }

    /** Motor eletrico e bateria num veiculo: encostados nao bastam, pelo cabo sim; gasta, acende a luz, e a carga volta com o bloco. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void batteryMovesTheVehicle(GameTestHelper helper) {
        BlockPos motor = at(4).above();
        BlockPos cable = motor.above();
        BlockPos battery = at(5).above(2);
        for (int x = 4; x <= 7; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(at(6).above(), ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(7).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(5).above(), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(motor, rotary(ModBlocks.MOTOR_HOUSING.get(), Direction.EAST).setValue(AssembledMotorBlock.PARTS, 4).setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET));
        helper.setBlock(battery, ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get().defaultBlockState().setValue(BatteryBlock.TERMINALS, Direction.WEST));
        ItemStack charged = new ItemStack(ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get());
        charged.set(ModDataComponents.BATTERY.get(), new PackedBattery(4.0e6, 1.0, 0.0));
        helper.getBlockEntity(battery).applyComponentsFromItemStack(charged);
        StructureManager manager = StructureManager.get(helper.getLevel());
        PilotActions key = new PilotActions(true, 0, false);
        helper.useBlock(at(6).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
        UUID loose = loose(helper);
        helper.assertTrue(loose != null, "nao montou");
        double[] before = new double[1];
        helper.startSequence().thenExecute(() -> manager.control(loose, PilotKeys.NONE, key)).thenIdle(5).thenExecute(() -> {
            Instruments now = manager.panel(loose);
            helper.assertTrue(now.state() == VehicleState.OFF && now.warnings().contains(VehicleState.Warning.NO_CHARGE), "sem cabo: " + now);
            StructureManager.Disassembly back = manager.disassemble(loose);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou");
            helper.setBlock(cable, cable(Direction.DOWN, Direction.EAST));
        }).thenIdle(5).thenExecute(() -> {
            before[0] = read(helper, battery, Quantity.ENERGY);
            helper.useBlock(at(6).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
            manager.control(loose(helper), PilotKeys.NONE, key);
        }).thenIdle(100).thenExecute(() -> {
            UUID id = loose(helper);
            Instruments now = manager.panel(id);
            helper.assertTrue(now.state() == VehicleState.READY && Math.abs(now.charge() - 0.8) < 0.01 && Double.isNaN(now.fuel()) && now.chargeMinutes() > 10.0, "com cabo: " + now);
            BlockState shown = manager.records().get(id).structure().parts().values().stream().map(p -> p.block().state()).filter(s -> s.getBlock() instanceof BatteryBlock).findFirst().orElseThrow();
            helper.assertTrue(shown.toString().contains("light=giving"), "luz: " + shown);
            manager.disassemble(id);
            double spent = before[0] - 5.0e6 * now.charge();
            // 60 kW a 95%, 1% parado, e 93% da bateria: uns 680 W por 5 s
            helper.assertTrue(spent > 2_000.0 && spent < 5_000.0, "gastou " + spent + " J");
            helper.succeed();
        });
    }

    /** Lataria pintada, farois e porta-malas num veiculo: a cor cai com o bloco, a tecla acende, e o porta-malas aberto andando nao perde nem duplica nada. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void bodyworkGoesWithTheVehicle(GameTestHelper helper) {
        BlockPos cockpit = at(3).above();
        BlockPos trunk = at(5).above();
        BlockPos panel = at(5);
        BlockPos lamp = at(2);
        ServerLevel level = helper.getLevel();
        helper.setBlock(lamp, ModBlocks.HEADLIGHT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(3), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(at(4), ModBlocks.CAR_HORN.get());
        helper.setBlock(panel, ModBlocks.CAR_BODY.get());
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(cockpit.east(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(trunk, ModBlocks.CAR_TRUNK.get());
        Container chest = (Container) level.getBlockEntity(helper.absolutePos(trunk));
        chest.setItem(4, new ItemStack(Items.DIAMOND, 5));

        Player painter = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(click(helper, panel, painter, Items.RED_DYE) == 0, "nao gastou o corante");
        helper.assertBlockProperty(panel, BodyPanelBlock.COLOR, DyeColor.RED);
        helper.assertTrue(click(helper, panel, painter, Items.RED_DYE) == 1, "gastou corante na mesma cor");
        ItemStack drop = Block.getDrops(helper.getBlockState(panel), level, helper.absolutePos(panel), null).get(0);
        helper.assertTrue(BodyPanelBlock.tint(drop) == DyeColor.RED.getTextureDiffuseColor(), "a tinta nao caiu com o bloco");

        AbstractContainerMenu[] seen = new AbstractContainerMenu[2];
        FakePlayer[] people = new FakePlayer[2];
        for (int i = 0; i < 2; i++) {
            int n = i;
            people[i] = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(("mechanica:mala" + i).getBytes()), "mala" + i)) {
                @Override
                public OptionalInt openMenu(@Nullable MenuProvider menu) {
                    seen[n] = menu.createMenu(1, getInventory(), this);
                    return OptionalInt.of(1);
                }
            };
            people[i].moveTo(Vec3.atCenterOf(helper.absolutePos(trunk.above())));
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(level));
        StructureManager manager = StructureManager.get(level);
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.records().get(id).structure().parts().size() == 7, "nao montou inteiro");
        GridPos inside = LevelStructureView.toGridPos(helper.absolutePos(trunk).subtract(helper.absolutePos(cockpit)));
        PilotActions lights = new PilotActions(false, 0, false, true, true);
        helper.startSequence().thenExecute(() -> manager.control(id, PilotKeys.NONE, lights)).thenIdle(3).thenExecute(() -> {
            helper.assertTrue(shining(manager, id), "o farol nao acendeu");
            helper.assertTrue(!manager.openTrunk(id, new GridPos(0, 0, 0), people[0]), "abriu o painel como porta-malas");
            for (FakePlayer who : people) {
                helper.assertTrue(manager.openTrunk(id, inside, who), "nao abriu");
            }
            helper.assertTrue(seen[0].getSlot(4).getItem().is(Items.DIAMOND) && seen[0].stillValid(people[0]), "abriu vazio");
            seen[0].quickMoveStack(people[0], 4);
            helper.assertTrue(seen[1].getSlot(4).getItem().isEmpty() && people[0].getInventory().countItem(Items.DIAMOND) == 5, "o segundo ainda ve o que o primeiro tirou");
            seen[1].getSlot(0).set(new ItemStack(Items.EMERALD, 3));
            people[1].moveTo(people[1].position().add(40.0, 0.0, 0.0));
            helper.assertTrue(!seen[1].stillValid(people[1]), "alcanca de longe");
            manager.disassemble(id);
            helper.assertTrue(!seen[0].stillValid(people[0]), "a tela sobreviveu ao veiculo");
            Container back = (Container) level.getBlockEntity(helper.absolutePos(trunk));
            helper.assertTrue(back.countItem(Items.DIAMOND) == 0 && back.countItem(Items.EMERALD) == 3, "o porta-malas voltou errado");
            helper.assertBlockProperty(lamp, BlockStateProperties.LIT, true);
        }).thenSucceed();
    }

    /** O que esta nos depositos pesa: baus do jogo, contêiner, caixa a granel e reservatorio; o porta-malas nao. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void cargoWeighsOnTheVehicle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureManager manager = StructureManager.get(level);
        BlockPos cockpit = at(3).above();
        List<Block> stores = List.of(Blocks.CHEST, ModBlocks.STORAGES.get(StorageKind.CONTAINER).get(), ModBlocks.STORAGES.get(StorageKind.BIN).get(), ModBlocks.STORAGES.get(StorageKind.TANK).get(), ModBlocks.CAR_TRUNK.get());
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(cockpit.east(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        for (int i = 0; i < stores.size(); i++) {
            helper.setBlock(at(i + 2), ModBlocks.VEHICLE_FRAME.get());
            helper.setBlock(at(i + 2).north(), stores.get(i));
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(level));
        double empty = manager.records().get(loose(helper)).structure().massKg();
        int size = manager.records().get(loose(helper)).structure().parts().size();
        helper.assertTrue(size == 12, "montou com " + size);
        manager.disassemble(loose(helper));
        ((Container) helper.getBlockEntity(at(2).north())).setItem(0, new ItemStack(Items.IRON_INGOT, 32));
        ((Container) helper.getBlockEntity(at(6).north())).setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        put(helper, at(3).north(), new ItemStack(Items.COBBLESTONE, 64));
        put(helper, at(4).north(), new ItemStack(Items.COBBLESTONE, 64));
        put(helper, at(4).north(), new ItemStack(Items.COBBLESTONE, 64));
        level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at(5).north()), null).fill(new FluidStack(Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE);
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(level));
        double full = manager.records().get(loose(helper)).structure().massKg();
        manager.disassemble(loose(helper));
        double liquid = 4.0 * Fluids.WATER.getFluidType().getDensity() * MechanicaConfig.serverSettings().structureWeightPercent() / 100.0;
        helper.assertTrue(Math.abs(full - empty - (32 + 64 + 128 + liquid)) < 1.0e-6, "a carga pesou " + (full - empty) + " kg");
        helper.succeed();
    }

    /** Um motor a carvao que so gira um motor eletrico vira gerador: carrega a bateria a bordo e gasta carvao; sem bateria, liga e nao avisa de carga. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 500)
    public static void anEngineOnBoardMakesPower(GameTestHelper helper) {
        BlockPos engine = at(3).above();
        BlockPos dynamo = at(4).above();
        BlockPos cable = dynamo.above();
        BlockPos battery = at(5).above(2);
        for (int x = 3; x <= 7; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(at(5).above(), ModBlocks.VEHICLE_FRAME.get());
        helper.setBlock(at(6).above(), ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(7).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(engine, ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.assertTrue(click(helper, engine, helper.makeMockPlayer(GameType.SURVIVAL), Items.COAL) == 0, "o motor recusou carvao");
        helper.setBlock(dynamo, rotary(ModBlocks.MOTOR_HOUSING.get(), Direction.EAST).setValue(AssembledMotorBlock.PARTS, 4).setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET));
        helper.setBlock(cable, cable(Direction.DOWN, Direction.EAST));
        helper.setBlock(battery, ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get().defaultBlockState().setValue(BatteryBlock.TERMINALS, Direction.WEST));
        ItemStack charged = new ItemStack(ModBlocks.BATTERIES.get(BatteryTier.ADVANCED).get());
        charged.set(ModDataComponents.BATTERY.get(), new PackedBattery(1.0e6, 1.0, 0.0));
        helper.getBlockEntity(battery).applyComponentsFromItemStack(charged);
        double before = read(helper, battery, Quantity.ENERGY);
        StructureManager manager = StructureManager.get(helper.getLevel());
        PilotActions key = new PilotActions(true, 0, false);
        helper.useBlock(at(6).above(), FakePlayerFactory.getMinecraft(helper.getLevel()));
        double[] fuel = new double[1];
        helper.startSequence().thenExecute(() -> {
            manager.control(loose(helper), PilotKeys.NONE, key);
        }).thenIdle(100).thenExecute(() -> fuel[0] = manager.panel(loose(helper)).fuel()).thenIdle(200).thenExecute(() -> {
            UUID id = loose(helper);
            Instruments now = manager.panel(id);
            helper.assertTrue(now.state() == VehicleState.READY && now.fuel() < fuel[0], "ligado: " + now + ", antes " + fuel[0]);
            double gained = 5.0e6 * now.charge() - before;
            manager.disassemble(id);
            // a bateria aceita uns 6 kW, e guarda uns 90%: por 12 a 14 s
            helper.assertTrue(gained > 50_000.0 && gained < 90_000.0, "a bateria ganhou " + gained + " J");
        }).thenSucceed();
    }

    private static boolean shining(StructureManager manager, UUID id) {
        return manager.records().get(id).structure().parts().values().stream().map(p -> p.block().state()).anyMatch(s -> s.getBlock() instanceof HeadlightBlock && s.getValue(BlockStateProperties.LIT));
    }

    /** Pneu encaixado leva o desgaste junto: na roda, na mao, ao trocar e ao quebrar. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void tiresFitWearAndComeOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos wheel = at(3);
        helper.setBlock(wheel, ModBlocks.VEHICLE_WHEEL.get());
        ItemStack worn = new ItemStack(ModItems.TIRES.get(Tire.OFF_ROAD).get());
        worn.setDamageValue(400);
        player.setItemInHand(InteractionHand.MAIN_HAND, worn);
        helper.useBlock(wheel, player);
        helper.assertTrue(worn.isEmpty() && WheelBlock.spec(helper.getBlockState(wheel)).tire() == Tire.OFF_ROAD, "nao encaixou");
        helper.assertTrue(Math.abs(saved(helper, wheel).getDouble("tire_wear") - 0.4) < 1.0e-9, "perdeu o desgaste");
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(wheel), helper.getLevel(), helper.absolutePos(wheel), helper.getBlockEntity(wheel));
        helper.assertTrue(drops.size() == 2 && drops.get(1).is(ModItems.TIRES.get(Tire.OFF_ROAD).get()) && drops.get(1).getDamageValue() == 400, "caiu " + drops);
        player.getInventory().setItem(player.getInventory().selected, new ItemStack(ModItems.TIRES.get(Tire.EXTREME).get()));
        helper.useBlock(wheel, player);
        helper.assertTrue(WheelBlock.spec(helper.getBlockState(wheel)).tire() == Tire.EXTREME, "nao trocou");
        helper.assertTrue(player.getInventory().items.stream().anyMatch(s -> s.is(ModItems.TIRES.get(Tire.OFF_ROAD).get()) && s.getDamageValue() == 400), "o pneu velho nao voltou");
        helper.assertTrue(saved(helper, wheel).getDouble("tire_wear") == 0.0, "o novo veio gasto");
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        helper.useBlock(wheel, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(WheelBlock.spec(helper.getBlockState(wheel)).tire() == Tire.PLAIN_SMALL && player.getInventory().countItem(ModItems.TIRES.get(Tire.EXTREME).get()) == 1, "nao saiu");
        helper.setBlock(at(5), ModBlocks.LANDING_GEAR.get());
        helper.assertTrue(click(helper, at(5), player, ModItems.TIRES.get(Tire.ROAD).get()) == 1, "o trem de pouso aceitou um pneu");
        helper.succeed();
    }

    /** O chassi modular se liga aos vizinhos e aceita chapas; torto, uma haste o endireita. As chapas caem com ele. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void chassisIsStrengthenedAndStraightened(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos beam = at(3);
        helper.setBlock(at(4), ModBlocks.HEAVY_CHASSIS.get());
        helper.getLevel().setBlock(helper.absolutePos(beam), Block.updateFromNeighbourShapes(ModBlocks.MODULAR_CHASSIS.get().defaultBlockState(), helper.getLevel(), helper.absolutePos(beam)), Block.UPDATE_ALL);
        helper.assertBlockProperty(beam, BlockStateProperties.EAST, true);
        helper.assertBlockProperty(beam, BlockStateProperties.DOWN, false);
        helper.assertTrue(click(helper, beam, player, ModItems.IRON_PLATE.get()) == 0 && click(helper, beam, player, ModItems.IRON_PLATE.get()) == 1, "chapa de ferro");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STEEL_PLATE.get()));
        helper.useBlock(beam, player);
        helper.assertBlockProperty(beam, ModularChassisBlock.PLATES, 2);
        helper.assertTrue(player.getInventory().countItem(ModItems.IRON_PLATE.get()) == 1, "a chapa de ferro nao voltou");
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(beam), helper.getLevel(), helper.absolutePos(beam), null);
        helper.assertTrue(drops.size() == 2 && drops.stream().anyMatch(s -> s.is(ModItems.STEEL_PLATE.get())), "caiu " + drops);
        helper.assertTrue(click(helper, at(4), player, ModItems.STEEL_ROD.get()) == 1, "gastou a haste a toa");
        helper.setBlock(at(4), ModBlocks.HEAVY_CHASSIS.get().defaultBlockState().setValue(ChassisBlock.BENT, true));
        helper.assertTrue(click(helper, at(4), player, ModItems.STEEL_ROD.get()) == 0, "nao endireitou");
        helper.assertBlockProperty(at(4), ChassisBlock.BENT, false);
        helper.succeed();
    }

    /** Prancha de chassi leve com quatro pneus um quarto gastos, ja montada. @param load blocos pesados no meio do vao */
    private static UUID flatbed(GameTestHelper helper, boolean load) {
        BlockPos cockpit = at(2).above();
        for (int x = 2; x <= 7; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        for (int x : new int[] {2, 7}) {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
                BlockPos pos = at(x).relative(side);
                helper.setBlock(pos, ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side).setValue(WheelBlock.TIRE, Tire.ROAD.ordinal()));
                CompoundTag worn = saved(helper, pos);
                worn.putDouble("tire_wear", 0.25);
                helper.getBlockEntity(pos).loadWithComponents(worn, helper.getLevel().registryAccess());
            }
        }
        for (int x = 4; x <= 6 && load; x++) {
            for (int up = 1; up <= 2; up++) {
                helper.setBlock(at(x).above(up), Blocks.GOLD_BLOCK); // o mais pesado, e pouco duro
            }
        }
        if (load) {
            Player gluer = helper.makeMockPlayer(GameType.CREATIVE);
            gluer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRONG_GLUE.get()));
            glue(helper, gluer, at(4));
            glue(helper, gluer, at(6).above(2));
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        UUID id = loose(helper);
        helper.assertTrue(id != null && StructureManager.get(helper.getLevel()).records().get(id).structure().parts().size() == (load ? 18 : 12), "nao montou inteiro");
        return id;
    }

    /** O desgaste vai com o veiculo montado e volta para as rodas. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void wearGoesWithTheVehicle(GameTestHelper helper) {
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = flatbed(helper, false);
        helper.runAfterDelay(10, () -> {
            Instruments panel = manager.panel(id);
            helper.assertTrue(Math.abs(panel.tread() - 0.25) < 0.001 && panel.strain() > 0.001 && panel.strain() < 0.3, panel.toString());
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou");
            List<BlockPos> wheels = back.result().positions().stream().map(LevelStructureView::toBlockPos).filter(p -> helper.getLevel().getBlockState(p).getBlock() instanceof WheelBlock).toList();
            helper.assertTrue(wheels.size() == 4 && wheels.stream().allMatch(p -> Math.abs(helper.getLevel().getBlockEntity(p).saveWithoutMetadata(helper.getLevel().registryAccess()).getDouble("tire_wear") - 0.25) < 0.001), "o desgaste se perdeu: " + wheels);
            helper.succeed();
        });
    }

    /** Seis blocos de ouro no meio do vao: o painel mostra o esforco do chassi e os pneus alem do que aguentam. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void tooMuchWeightShowsOnThePanel(GameTestHelper helper) {
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = flatbed(helper, true);
        helper.runAfterDelay(10, () -> {
            Instruments panel = manager.panel(id);
            LogUtils.getLogger().info("[chassi] {} kg: {}", manager.records().get(id).structure().massKg(), panel);
            helper.assertTrue(panel.strain() > 0.2 && panel.warnings().contains(VehicleState.Warning.WEAK_TIRES), panel.toString());
            manager.disassemble(id);
            helper.succeed();
        });
    }

    /** Mola errada nao entra; a certa, o amortecedor e o pneu entram, saem um por vez e caem com o desgaste de cada um. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void suspensionPartsFitAndComeOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos hub = at(3);
        SuspensionBlock block = ModBlocks.SUSPENSIONS.get(SuspensionKind.INDEPENDENT).get();
        helper.setBlock(hub, block);
        helper.assertTrue(click(helper, hub, player, ModItems.SPRINGS.get(Spring.LEAF_PACK).get()) == 1, "aceitou o feixe de molas");
        ItemStack worn = new ItemStack(ModItems.SPRINGS.get(Spring.PROGRESSIVE_COIL).get());
        worn.setDamageValue(300);
        player.setItemInHand(InteractionHand.MAIN_HAND, worn);
        helper.useBlock(hub, player);
        helper.assertTrue(worn.isEmpty() && block.spring(helper.getBlockState(hub)) == Spring.PROGRESSIVE_COIL, "nao encaixou a mola");
        helper.assertTrue(click(helper, hub, player, ModItems.DAMPERS.get(Damper.ADJUSTABLE).get()) == 0 && click(helper, hub, player, ModItems.TIRES.get(Tire.OFF_ROAD).get()) == 0, "nao encaixou o resto");
        helper.useBlock(hub, player); // ajusta
        helper.assertTrue(saved(helper, hub).getInt("damper_setting") == 2 && Math.abs(saved(helper, hub).getDouble("spring_wear") - 0.3) < 1.0e-9, "" + saved(helper, hub));
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(hub), helper.getLevel(), helper.absolutePos(hub), helper.getBlockEntity(hub));
        helper.assertTrue(drops.size() == 4 && drops.stream().anyMatch(s -> s.is(ModItems.SPRINGS.get(Spring.PROGRESSIVE_COIL).get()) && s.getDamageValue() == 300)
                && drops.stream().anyMatch(s -> s.is(ModItems.DAMPERS.get(Damper.ADJUSTABLE).get())), "caiu " + drops);
        player.setShiftKeyDown(true);
        for (Item item : new Item[] {ModItems.TIRES.get(Tire.OFF_ROAD).get(), ModItems.DAMPERS.get(Damper.ADJUSTABLE).get(), ModItems.SPRINGS.get(Spring.PROGRESSIVE_COIL).get()}) {
            helper.useBlock(hub, player);
            helper.assertTrue(player.getMainHandItem().is(item), "saiu " + player.getMainHandItem());
            helper.assertTrue(!(item instanceof SpringItem) || player.getMainHandItem().getDamageValue() == 300, "a mola voltou nova");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        player.setShiftKeyDown(false);
        helper.assertTrue(helper.getBlockState(hub) == block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, helper.getBlockState(hub).getValue(BlockStateProperties.HORIZONTAL_FACING)), "sobrou " + helper.getBlockState(hub));
        helper.succeed();
    }

    /** Suspensao a ar: o compressor enche com o motor ligado, a tecla levanta, e a pressao volta com o bloco. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 700)
    public static void theCompressorFillsTheAirSuspension(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        for (int x = 2; x <= 7; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(5).above(), ModBlocks.AIR_COMPRESSOR.get());
        helper.setBlock(at(6).above(), ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64));
        helper.useBlock(at(6).above(), player);
        for (int x : new int[] {2, 7}) {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
                helper.setBlock(at(x).relative(side), ModBlocks.SUSPENSIONS.get(SuspensionKind.AIR).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
                click(helper, at(x).relative(side), player, ModItems.DAMPERS.get(Damper.INDUSTRIAL).get());
            }
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao montou");
        double[] height = new double[1];
        helper.startSequence().thenIdle(60).thenExecute(() -> {
            helper.assertTrue(manager.panel(id).warnings().contains(VehicleState.Warning.NO_PRESSURE), manager.panel(id).toString());
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(400).thenExecute(() -> {
            helper.assertTrue(manager.panel(id).air() > 0.7 && manager.panel(id).warnings().stream().noneMatch(w -> w == VehicleState.Warning.NO_PRESSURE), manager.panel(id).toString());
            height[0] = manager.records().get(id).state().position().y();
            manager.control(id, PilotKeys.NONE, new PilotActions(false, 0, false, false, false, false, false, false, true, false, false, false));
        }).thenIdle(100).thenExecute(() -> {
            double up = manager.records().get(id).state().position().y() - height[0];
            helper.assertTrue(up > 0.12 && up < 0.28, "subiu " + up);
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou");
            BlockPos box = back.result().positions().stream().map(LevelStructureView::toBlockPos).filter(p -> helper.getLevel().getBlockState(p).is(ModBlocks.AIR_COMPRESSOR.get())).findFirst().orElseThrow();
            helper.assertTrue(helper.getLevel().getBlockEntity(box).saveWithoutMetadata(helper.getLevel().registryAccess()).getDouble("air") > 0.4, "a pressao se perdeu");
        }).thenSucceed();
    }

    /** Freio e freio de estacionamento entram em qualquer roda, saem um por vez e caem com o desgaste. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void brakesFitAnyWheel(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int x = 2;
        for (Block wheel : new Block[] {ModBlocks.VEHICLE_WHEEL.get(), ModBlocks.SUSPENSIONS.get(SuspensionKind.INDEPENDENT).get()}) {
            BlockPos hub = at(x);
            x += 3;
            helper.setBlock(hub, wheel);
            ItemStack worn = new ItemStack(ModItems.BRAKES.get(Brake.DISC).get());
            worn.setDamageValue(400);
            player.setItemInHand(InteractionHand.MAIN_HAND, worn);
            helper.useBlock(hub, player);
            helper.assertTrue(worn.isEmpty() && click(helper, hub, player, ModItems.BRAKES.get(Brake.PARKING).get()) == 0, "nao encaixou");
            helper.assertTrue(saved(helper, hub).getString("brake").equals("DISC") && saved(helper, hub).getBoolean("parking_brake") && Math.abs(saved(helper, hub).getDouble("brake_wear") - 0.4) < 1.0e-9, "" + saved(helper, hub));
            helper.assertTrue(((VehiclePartBlockEntity) helper.getBlockEntity(hub)).getUpdateTag(helper.getLevel().registryAccess()).getString("brake").equals("DISC"), "o cliente nao ve o freio");
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(hub), helper.getLevel(), helper.absolutePos(hub), helper.getBlockEntity(hub));
            helper.assertTrue(drops.size() == 3 && drops.stream().anyMatch(s -> s.is(ModItems.BRAKES.get(Brake.DISC).get()) && s.getDamageValue() == 400), "caiu " + drops);
            player.setShiftKeyDown(true);
            for (Brake b : new Brake[] {Brake.PARKING, Brake.DISC}) {
                helper.useBlock(hub, player);
                helper.assertTrue(player.getMainHandItem().is(ModItems.BRAKES.get(b).get()), "saiu " + player.getMainHandItem());
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            player.setShiftKeyDown(false);
            helper.assertTrue(((VehiclePartBlockEntity) helper.getBlockEntity(hub)).brakes() == 0, "sobrou freio");
        }
        helper.succeed();
    }

    /** Motor, caixa manual e diferencial entre as rodas: o freio de estacionamento segura, a marcha sobe so pela tecla, e tudo volta com os blocos. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void theDrivetrainDrivesAndTheParkingBrakeHolds(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        for (int x = 3; x <= 4; x++) {
            helper.setBlock(at(x), ModBlocks.VEHICLE_FRAME.get());
        }
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(2), ModBlocks.STEERING_BOX.get());
        helper.setBlock(at(5), ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(6), ModBlocks.GEARBOXES.get(GearboxKind.MANUAL).get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(7), ModBlocks.DIFFERENTIALS.get(Differential.LOCKABLE).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64));
        helper.useBlock(at(5), player);
        for (int x : new int[] {2, 7}) {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
                helper.setBlock(at(x).relative(side), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
                click(helper, at(x).relative(side), player, ModItems.BRAKES.get(Brake.PARKING).get());
            }
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao montou");
        PilotKeys go = new PilotKeys(1, 0, 0);
        PilotActions park = new PilotActions(false, 0, false, false, false, false, false, false, false, false, true, false);
        double[] from = new double[1];
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            helper.getLevel().getEntitiesOfClass(StructureEntity.class, new AABB(helper.absolutePos(cockpit)).inflate(12.0)).stream().filter(e -> id.equals(e.structureId())).forEach(e -> {
                Vector3d seat = e.cabin().seatPoint(e.cabin().pilot(), e.replica().current());
                pilot.setPos(seat.x, seat.y, seat.z);
                e.sit(pilot, e.cabin().pilot());
            });
            helper.assertTrue(pilot.isPassenger(), "nao sentou");
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecute(() -> {
            manager.control(id, PilotKeys.NONE, park);
            from[0] = manager.records().get(id).state().position().x();
        }).thenExecuteFor(20, () -> manager.control(id, go, PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(manager.panel(id).gears().parked() && Math.abs(manager.records().get(id).state().position().x() - from[0]) < 0.05, "andou preso: " + manager.panel(id));
            manager.control(id, go, new PilotActions(false, 1, false, false, false, false, false, false, false, true, true, false));
        }).thenExecuteFor(30, () -> manager.control(id, go, PilotActions.NONE)).thenExecute(() -> {
            GearReading g = manager.panel(id).gears();
            helper.assertTrue(g.equals(new GearReading(2, false, false, true, false)), "" + g);
            helper.assertTrue(from[0] - manager.records().get(id).state().position().x() > 0.3, "nao andou: " + manager.panel(id)); // a frente e o oeste
            helper.assertTrue(manager.panel(id).warnings().stream().noneMatch(w -> w == VehicleState.Warning.NO_DRIVE || w == VehicleState.Warning.JAMMED), "" + manager.panel(id));
            manager.control(id, PilotKeys.NONE, park);
        }).thenIdle(40).thenExecute(() -> {
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou");
            CompoundTag wheel = back.result().positions().stream().map(LevelStructureView::toBlockPos).filter(p -> helper.getLevel().getBlockState(p).is(ModBlocks.VEHICLE_WHEEL.get())).findFirst()
                    .map(p -> helper.getLevel().getBlockEntity(p).saveWithoutMetadata(helper.getLevel().registryAccess())).orElseThrow();
            helper.assertTrue(wheel.getBoolean("parking_brake") && wheel.getDouble("parked") == 1.0, "" + wheel);
        }).thenSucceed();
    }

    /** Uma esteira serve na fila inteira, sai inteira, e quebrar uma roda solta so uma. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 100)
    public static void oneTrackFitsTheWholeRow(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        TrackRole[] roles = {TrackRole.TENSIONER, TrackRole.ROLLER, TrackRole.SPRUNG_ROLLER, TrackRole.ROLLER};
        for (int i = 0; i < roles.length; i++) {
            helper.setBlock(at(2 + i), ModBlocks.TRACK_WHEELS.get(roles[i]).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
        helper.assertTrue(click(helper, at(3), player, ModItems.TRACKS.get(Tire.STEEL_TRACK).get()) == 1, "aceitou uma ponta sem roda motriz nem guia");
        helper.setBlock(at(5), ModBlocks.TRACK_WHEELS.get(TrackRole.SPROCKET).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        ItemStack worn = new ItemStack(ModItems.TRACKS.get(Tire.STEEL_TRACK).get());
        worn.setDamageValue(400);
        player.setItemInHand(InteractionHand.MAIN_HAND, worn);
        helper.useBlock(at(3), player);
        helper.assertTrue(worn.isEmpty(), "nao encaixou");
        int ends = 0;
        for (int x = 2; x <= 5; x++) {
            BlockState wheel = helper.getBlockState(at(x));
            helper.assertTrue(TrackBlock.belt(wheel) == Tire.STEEL_TRACK && Math.abs(saved(helper, at(x)).getDouble("tire_wear") - 0.4) < 1.0e-9, x + " ficou sem: " + wheel);
            ends += (wheel.getValue(TrackBlock.LEFT) ? 0 : 1) + (wheel.getValue(TrackBlock.RIGHT) ? 0 : 1);
        }
        helper.assertTrue(ends == 2, "a esteira tem " + ends + " pontas");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TRACKS.get(Tire.MINING_TRACK).get()));
        helper.useBlock(at(4), player);
        helper.assertTrue(TrackBlock.belt(helper.getBlockState(at(2))) == Tire.MINING_TRACK && player.getInventory().countItem(ModItems.TRACKS.get(Tire.STEEL_TRACK).get()) == 1, "nao trocou");
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        helper.useBlock(at(5), player);
        player.setShiftKeyDown(false);
        helper.assertTrue(TrackBlock.belt(helper.getBlockState(at(2))) == null && player.getInventory().countItem(ModItems.TRACKS.get(Tire.MINING_TRACK).get()) == 1, "nao saiu inteira");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TRACKS.get(Tire.WIDE_TRACK).get()));
        helper.useBlock(at(3), player);
        BlockPos middle = helper.absolutePos(at(3));
        BlockState broken = helper.getBlockState(at(3)).getBlock().playerWillDestroy(helper.getLevel(), middle, helper.getBlockState(at(3)), player);
        helper.getLevel().removeBlock(middle, false);
        helper.assertTrue(TrackBlock.belt(broken) == null && TrackBlock.belt(helper.getBlockState(at(5))) == null, "a esteira ficou nas outras");
        long dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(3.0)).stream().filter(e -> e.getItem().is(ModItems.TRACKS.get(Tire.WIDE_TRACK).get())).count();
        helper.assertTrue(dropped == 1, "cairam " + dropped);
        helper.succeed();
    }

    /** Duas esteiras, um diferencial e barras ate ele: gira no lugar, anda, e volta a ser bloco com as esteiras inteiras. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void tracksTurnOnTheSpot(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        for (int x = 2; x <= 5; x++) {
            helper.setBlock(at(x), ModBlocks.STEERING_ROD.get());
        }
        helper.setBlock(at(5).above(), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(6).above(), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(6), ModBlocks.DIFFERENTIALS.get(Differential.TRACK).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(7), ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64));
        helper.useBlock(at(7), player);
        TrackRole[] roles = {TrackRole.TENSIONER, TrackRole.SPRUNG_ROLLER, TrackRole.CARRIER, TrackRole.SPRUNG_ROLLER, TrackRole.SPROCKET};
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            for (int i = 0; i < roles.length; i++) {
                helper.setBlock(at(2 + i).relative(side), ModBlocks.TRACK_WHEELS.get(roles[i]).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
            }
            helper.assertTrue(click(helper, at(4).relative(side), player, ModItems.TRACKS.get(Tire.STEEL_TRACK).get()) == 0, "nao encaixou");
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null, "nao montou");
        double[] from = new double[3];
        int[] right = new int[1];
        DoubleSupplier off = () -> Math.IEEEremainder(manager.panel(id).headingDegrees() - from[2], 360.0);
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            helper.getLevel().getEntitiesOfClass(StructureEntity.class, new AABB(helper.absolutePos(cockpit)).inflate(12.0)).stream().filter(e -> id.equals(e.structureId())).forEach(e -> {
                Vector3d seat = e.cabin().seatPoint(e.cabin().pilot(), e.replica().current());
                pilot.setPos(seat.x, seat.y, seat.z);
                e.sit(pilot, e.cabin().pilot());
            });
            helper.assertTrue(pilot.isPassenger(), "nao sentou");
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecute(() -> {
            from[0] = manager.records().get(id).state().position().x();
            from[1] = manager.records().get(id).state().position().z();
            from[2] = manager.panel(id).headingDegrees();
        }).thenExecuteFor(20, () -> manager.control(id, new PilotKeys(0, 1, 0), PilotActions.NONE)).thenExecute(() -> {
            double turned = Math.abs(off.getAsDouble());
            right[0] = off.getAsDouble() > 0.0 ? 1 : -1;
            double moved = Math.hypot(manager.records().get(id).state().position().x() - from[0], manager.records().get(id).state().position().z() - from[1]);
            helper.assertTrue(turned > 8.0 && moved < 0.5, "girou " + turned + " graus e saiu " + moved + " m: " + manager.panel(id));
        }).thenExecuteFor(80, () -> manager.control(id, new PilotKeys(0, Math.abs(off.getAsDouble()) < 3.0 ? 0 : off.getAsDouble() > 0.0 ? -right[0] : right[0], 0), PilotActions.NONE)).thenIdle(20)
                .thenExecuteFor(30, () -> manager.control(id, new PilotKeys(1, 0, 0), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(from[0] - manager.records().get(id).state().position().x() > 0.3, "nao andou: " + manager.panel(id)); // a frente e o oeste
            helper.assertTrue(manager.panel(id).warnings().stream().noneMatch(w -> w == VehicleState.Warning.NO_TRACK || w == VehicleState.Warning.WEAK_TRACK || w == VehicleState.Warning.NO_DRIVE), "" + manager.panel(id));
        }).thenIdle(60).thenExecute(() -> {
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou: " + back);
            List<BlockState> wheels = back.result().positions().stream().map(p -> helper.getLevel().getBlockState(LevelStructureView.toBlockPos(p))).filter(b -> b.getBlock() instanceof TrackBlock).toList();
            helper.assertTrue(wheels.size() == 10 && wheels.stream().allMatch(b -> TrackBlock.belt(b) == Tire.STEEL_TRACK) && wheels.stream().filter(b -> !b.getValue(TrackBlock.LEFT)).count() == 2, "voltou " + wheels);
        }).thenSucceed();
    }

    /** Duas metades presas por uma articulacao: o volante a dobra, o angulo fica guardado, e desmontada ela volta reta e inteira. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 300)
    public static void anArticulatedVehicleBends(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(at(2), ModBlocks.MEDIUM_CHASSIS.get());
        helper.setBlock(at(3), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(2).above().south(), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(3).above().south(), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(3).south(), ModBlocks.STEERING_ROD.get());
        helper.setBlock(at(4), ModBlocks.JOINTS.get(JointKind.CHASSIS).get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(5), ModBlocks.MEDIUM_CHASSIS.get());
        engine(helper, at(6), Direction.NORTH);
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            helper.setBlock(at(2).relative(side), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
            helper.setBlock(at(6).relative(side), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
        }
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.bends(id).length == 1, "nao montou, ou nao dobra: " + manager.advice(id));
        helper.assertTrue(manager.advice(id) == VehicleBuilder.Advice.NONE, "falta algo: " + manager.advice(id));
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            seat(helper, id, cockpit);
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecuteFor(40, () -> manager.control(id, new PilotKeys(0, 1, 0), PilotActions.NONE)).thenExecute(() -> {
            double bent = manager.bends(id)[0];
            helper.assertTrue(bent > 0.4, "dobrou " + bent + ": " + manager.panel(id));
            double kept = manager.records().get(id).structure().parts().values().stream().filter(p -> p.block().state().getBlock() instanceof JointBlock).findFirst().orElseThrow().block().data().getDouble("joint_angle");
            helper.assertTrue(Math.abs(kept - bent) < 0.15, "guardou " + kept + " e nao " + bent);
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou: " + back);
            List<BlockState> blocks = back.result().positions().stream().map(p -> helper.getLevel().getBlockState(LevelStructureView.toBlockPos(p))).toList();
            helper.assertTrue(blocks.stream().filter(b -> b.getBlock() instanceof WheelBlock).count() == 4 && blocks.stream().filter(b -> b.getBlock() instanceof JointBlock).count() == 1, "voltou " + blocks);
        }).thenSucceed();
    }

    /** Um braco ligado ao motor e ao painel ergue com a tecla dele, segura o peso solto e leva quem esta em cima; sem o eixo, avisa. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void anArmLiftsWhatStandsOnIt(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(at(3).above(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        for (int x = 2; x <= 5; x++) {
            helper.setBlock(at(x), ModBlocks.STEERING_ROD.get());
        }
        for (int x : new int[] {2, 5}) {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
                helper.setBlock(at(x).relative(side), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
            }
        }
        engine(helper, at(4).above(), Direction.EAST);
        BlockPos joint = at(5).above();
        helper.setBlock(joint, ModBlocks.JOINTS.get(JointKind.ARM).get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(6).above(), ModBlocks.MEDIUM_CHASSIS.get());
        helper.setBlock(at(7).above(), ModBlocks.MEDIUM_CHASSIS.get());
        Player hand = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(joint, hand);
        helper.assertTrue(helper.getBlockState(joint).getValue(JointBlock.KEYS) == 1, "o clique nao escolheu as teclas");
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.bends(id).length == 1, "nao montou, ou nao dobra: " + manager.advice(id));
        VehicleBuilder.Advice advice = manager.advice(id);
        helper.assertTrue(advice != VehicleBuilder.Advice.STUCK_JOINT && advice != VehicleBuilder.Advice.NO_JOINT_CONTROL && advice != VehicleBuilder.Advice.NO_JOINT_POWER && advice != VehicleBuilder.Advice.HEAVY_ARM, "falta algo: " + advice);
        double[] pig = new double[2];
        Pig[] load = new Pig[1];
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            seat(helper, id, cockpit);
            load[0] = helper.spawnWithNoFreeWill(EntityType.PIG, at(7).above(3));
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecute(() -> pig[0] = load[0].getY()).thenExecuteFor(12, () -> manager.control(id, new PilotKeys(0, 0, 0, PilotKeys.arms(1, 0, 0, 0)), PilotActions.NONE)).thenExecute(() -> manager.control(id, PilotKeys.NONE, PilotActions.NONE)).thenIdle(20).thenExecute(() -> {
            pig[1] = manager.bends(id)[0];
            helper.assertTrue(pig[1] > 0.15 && pig[1] < 0.6, "ergueu " + pig[1] + ": " + manager.panel(id));
            helper.assertTrue(load[0].getY() - pig[0] > 0.25, "o porco subiu " + (load[0].getY() - pig[0]));
        }).thenIdle(40).thenExecute(() -> helper.assertTrue(Math.abs(manager.bends(id)[0] - pig[1]) < 1.0e-6, "o braco caiu sozinho")).thenSucceed();
    }

    /** Um bloco com esta frente. */
    private static void facing(GameTestHelper helper, BlockPos pos, Block block, Direction front) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, front));
    }

    private static Vec3 vec(Vector3d v) {
        return new Vec3(v.x, v.y, v.z);
    }

    /** Enche um reservatorio com tantas latas. */
    private static void fill(GameTestHelper helper, BlockPos pos, int cans) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < cans; i++) {
            helper.assertTrue(click(helper, pos, player, ModItems.HYDRAULIC_OIL.get()) == 0, "nao aceitou o oleo");
        }
    }

    static void drivingPlace(GameTestHelper helper, BlockPos cockpit) {
        helper.setBlock(cockpit, ModBlocks.COCKPIT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(cockpit.east(), ModBlocks.VEHICLE_SEAT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
    }

    static void axle(GameTestHelper helper, BlockPos middle, int half) {
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            helper.setBlock(middle.relative(side, half), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side));
        }
    }

    /** Uma cacamba num braco a oleo quebra a pedra para onde vai, guarda o que ela da e a despeja num bau. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 400)
    public static void aBucketDigsStoneAndDumpsIt(GameTestHelper helper) {
        BlockPos cockpit = at(2).above();
        drivingPlace(helper, cockpit);
        for (int x = 2; x <= 6; x++) {
            helper.setBlock(at(x), ModBlocks.STEERING_ROD.get());
        }
        axle(helper, at(2), 1);
        axle(helper, at(6), 1);
        engine(helper, at(4).above(), Direction.EAST);
        helper.setBlock(at(5).above(2), ModBlocks.HYDRAULIC_HOSE.get());
        facing(helper, at(5).above(), ModBlocks.HYDRAULICS.get(HydraulicPart.PUMP).get(), Direction.WEST);
        helper.setBlock(at(4).above(2), ModBlocks.HYDRAULICS.get(HydraulicPart.RESERVOIR).get());
        fill(helper, at(4).above(2), 2);
        helper.setBlock(at(6).above(2), ModBlocks.HYDRAULIC_HOSE.get());
        facing(helper, at(6).above(), ModBlocks.JOINTS.get(JointKind.ARM).get(), Direction.EAST);
        BlockPos bucket = at(7).above();
        facing(helper, bucket, ModBlocks.DIGGING_BUCKET.get(), Direction.EAST);
        BlockState hose = helper.getBlockState(at(5).above(2));
        helper.assertTrue(hose.getValue(BlockStateProperties.EAST) && hose.getValue(BlockStateProperties.WEST) && hose.getValue(BlockStateProperties.DOWN) && !hose.getValue(BlockStateProperties.UP), "a mangueira nao se ligou: " + hose);
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.bends(id).length == 1, "nao montou, ou nao dobra: " + manager.advice(id));
        VehicleBuilder.Advice advice = manager.advice(id);
        helper.assertTrue(!Set.of(VehicleBuilder.Advice.NO_PUMP, VehicleBuilder.Advice.LOW_OIL, VehicleBuilder.Advice.NO_JOINT_CONTROL, VehicleBuilder.Advice.NO_JOINT_POWER, VehicleBuilder.Advice.HEAVY_ARM).contains(advice), "falta algo: " + advice);
        BlockPos rock = at(7).above(); // ele cai dois blocos ate o chao
        BlockPos chest = at(8).below(2);
        PilotKeys up = new PilotKeys(0, 0, 0, PilotKeys.arms(1, 0, 0, 0));
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            seat(helper, id, cockpit);
            helper.setBlock(rock, Blocks.STONE);
            helper.setBlock(chest, Blocks.BARREL); // embaixo da boca, conforme o braco parar
            helper.setBlock(chest.west(), Blocks.BARREL);
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecute(() -> {
            OilReading oil = manager.panel(id).oil();
            helper.assertTrue(oil.bar() > 240.0 && Math.abs(oil.liters() - 50.0) < 0.01, "oleo " + oil + ": " + manager.panel(id));
        }).thenExecuteFor(60, () -> manager.control(id, helper.getBlockState(rock).isAir() ? PilotKeys.NONE : up, PilotActions.NONE)).thenIdle(12).thenExecute(() -> {
            helper.assertTrue(helper.getBlockState(rock).isAir(), "nao quebrou: junta a " + manager.bends(id)[0] + ", cacamba em " + helper.relativeVec(vec(manager.where(id, manager.records().get(id).structure().parts().entrySet().stream().filter(e -> e.getValue().block().state().getBlock() instanceof BucketBlock).findFirst().orElseThrow().getKey()))) + ", " + manager.panel(id));
            BlockState now = manager.records().get(id).structure().parts().values().stream().map(p -> p.block().state()).filter(b -> b.getBlock() instanceof BucketBlock).findFirst().orElseThrow();
            helper.assertTrue(now.getValue(BucketBlock.FILLED), "nao se encheu: " + manager.panel(id));
            manager.control(id, PilotKeys.NONE, new PilotActions(false, 0, false, false, false, false, false, false, false, false, false, true));
        }).thenIdle(5).thenExecute(() -> helper.assertTrue(java.util.stream.Stream.of(chest, chest.west()).anyMatch(p -> ((net.minecraft.world.Container) helper.getBlockEntity(p)).countItem(Items.COBBLESTONE) == 1), "nao despejou no barril, com a junta a " + manager.bends(id)[0])).thenSucceed();
    }

    /** Motores hidraulicos nas rodas e um cilindro comandado so pelo distribuidor; desmontado, o oleo continua no reservatorio. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 500)
    public static void oilDrivesTheWheelsAndACylinder(GameTestHelper helper) {
        BlockPos cockpit = at(3).above();
        drivingPlace(helper, cockpit);
        for (int x = 3; x <= 4; x++) {
            helper.setBlock(at(x), ModBlocks.STEERING_ROD.get());
        }
        axle(helper, at(3), 1);
        helper.setBlock(at(5), ModBlocks.HYDRAULICS.get(HydraulicPart.DISTRIBUTOR).get());
        helper.setBlock(at(6), ModBlocks.HYDRAULIC_HOSE.get());
        helper.setBlock(at(7), ModBlocks.HYDRAULIC_HOSE.get());
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            facing(helper, at(6).relative(side), ModBlocks.HYDRAULICS.get(HydraulicPart.MOTOR).get(), side);
        }
        axle(helper, at(6), 2);
        engine(helper, at(5).above(), Direction.EAST);
        facing(helper, at(6).above(), ModBlocks.HYDRAULICS.get(HydraulicPart.PUMP).get(), Direction.WEST);
        facing(helper, at(7).above(), ModBlocks.JOINTS.get(JointKind.CYLINDER).get(), Direction.UP);
        helper.setBlock(at(7).above(2), ModBlocks.MEDIUM_CHASSIS.get());
        BlockPos tank = at(7).south();
        helper.setBlock(tank, ModBlocks.HYDRAULICS.get(HydraulicPart.RESERVOIR).get());
        fill(helper, tank, 4);
        Player hand = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(click(helper, tank, hand, ModItems.HYDRAULIC_OIL.get()) == 1, "aceitou mais do que cabe");
        helper.useBlock(cockpit, FakePlayerFactory.getMinecraft(helper.getLevel()));
        StructureManager manager = StructureManager.get(helper.getLevel());
        UUID id = loose(helper);
        helper.assertTrue(id != null && manager.bends(id).length == 1, "nao montou, ou nao se estica: " + manager.advice(id));
        VehicleBuilder.Advice advice = manager.advice(id);
        helper.assertTrue(!Set.of(VehicleBuilder.Advice.NO_PUMP, VehicleBuilder.Advice.LOW_OIL, VehicleBuilder.Advice.NO_HOSE, VehicleBuilder.Advice.NO_JOINT_CONTROL, VehicleBuilder.Advice.NO_DRIVE, VehicleBuilder.Advice.JAMMED, VehicleBuilder.Advice.STUCK_JOINT).contains(advice), "falta algo: " + advice);
        double[] from = new double[1];
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            seat(helper, id, cockpit);
            manager.control(id, PilotKeys.NONE, new PilotActions(true, 0, false));
        }).thenIdle(60).thenExecuteFor(30, () -> manager.control(id, new PilotKeys(0, 0, 0, PilotKeys.arms(1, 0, 0, 0)), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(manager.bends(id)[0] > 0.5, "esticou " + manager.bends(id)[0] + ": " + manager.panel(id));
            from[0] = manager.records().get(id).state().position().x();
        }).thenExecuteFor(60, () -> manager.control(id, new PilotKeys(0, 0, 0, PilotKeys.arms(-1, 0, 0, 0)), PilotActions.NONE))
                .thenExecuteFor(25, () -> manager.control(id, new PilotKeys(1, 0, 0), PilotActions.NONE)).thenExecute(() -> {
            helper.assertTrue(manager.bends(id)[0] == 0.0, "nao voltou: " + manager.bends(id)[0]);
            helper.assertTrue(from[0] - manager.records().get(id).state().position().x() > 0.3, "nao andou: " + manager.panel(id));
            manager.control(id, PilotKeys.NONE, PilotActions.NONE);
        }).thenIdle(60).thenExecute(() -> {
            StructureManager.Disassembly back = manager.disassemble(id);
            helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "nao desmontou: " + back);
            double left = back.result().positions().stream().map(LevelStructureView::toBlockPos).filter(p -> helper.getLevel().getBlockState(p).is(ModBlocks.HYDRAULICS.get(HydraulicPart.RESERVOIR).get()))
                    .mapToDouble(p -> helper.getLevel().getBlockEntity(p).saveWithoutMetadata(helper.getLevel().registryAccess()).getDouble("oil")).findFirst().orElse(-1.0);
            helper.assertTrue(Math.abs(left - 1.0) < 1.0e-6, "sobrou " + left);
        }).thenSucceed();
    }

    /** Motor com carvao. */
    static void engine(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, ModBlocks.VEHICLE_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64));
        helper.useBlock(pos, player);
    }

    /** Poe um piloto no lugar dele. */
    static void seat(GameTestHelper helper, UUID id, BlockPos near) {
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.getLevel().getEntitiesOfClass(StructureEntity.class, new AABB(helper.absolutePos(near)).inflate(12.0)).stream().filter(e -> id.equals(e.structureId())).forEach(e -> {
            Vector3d seat = e.cabin().seatPoint(e.cabin().pilot(), e.replica().current());
            pilot.setPos(seat.x, seat.y, seat.z);
            e.sit(pilot, e.cabin().pilot());
        });
        helper.assertTrue(pilot.isPassenger(), "nao sentou");
    }

    /** Numa fabrica: a redutora divide a rotacao por tres, e o diferencial gira os dois lados na metade. */
    @GameTest(template = ContentGameTests.ROOM, timeoutTicks = 200)
    public static void gearCasesTurnTheFactoryShaft(GameTestHelper helper) {
        helper.setBlock(at(2), ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        helper.setBlock(at(3), ModBlocks.GEAR_CASES.get(GearCaseBlock.Kind.REDUCTION).get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(at(4), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.X));
        helper.setBlock(at(5), ModBlocks.DIFFERENTIALS.get(Differential.OPEN).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            helper.setBlock(at(5).relative(side), ModBlocks.SHAFT.get().defaultBlockState().setValue(AxisPartBlock.AXIS, Direction.Axis.Z));
        }
        put(helper, at(2), new ItemStack(Items.COAL, 16));
        helper.succeedWhen(() -> {
            double in = rate(helper, at(2));
            double middle = rate(helper, at(4));
            helper.assertTrue(in > 5.0 && Math.abs(middle / in - 1.0 / 3.0) < 1.0e-6, in + " e " + middle);
            helper.assertTrue(Math.abs(rate(helper, at(5).north()) / middle - 0.5) < 1.0e-6 && Math.abs(rate(helper, at(5).south()) / middle - 0.5) < 1.0e-6, "os lados giram diferente");
        });
    }

    private static double rate(GameTestHelper helper, BlockPos pos) {
        return Math.abs(((ShaftNodeBlockEntity) helper.getBlockEntity(pos)).shaftState().omega());
    }

    /** Clica com um item; retorna quantos sobraram na mao. */
    private static int click(GameTestHelper helper, BlockPos pos, Player player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(pos, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return stack.getCount();
    }

    private static String report(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof Operable block ? block.report().toString() : "nada em " + pos;
    }

    /** Montar tira os blocos do mundo; desmontar devolve todos ao lugar. */
    @GameTest(template = ContentGameTests.ROOM)
    public static void structureComesApartAndBack(GameTestHelper helper) {
        List<BlockPos> blocks = List.of(at(3), at(4), at(5), at(4).above());
        blocks.forEach(p -> helper.setBlock(p, Blocks.OAK_PLANKS));
        StructureManager manager = StructureManager.get(helper.getLevel());
        AssemblyResult<BlockSnapshot> made = manager.assemble(SelectionRequest.of(LevelStructureView.toGridPos(helper.absolutePos(at(4))), SelectionMode.CONNECTED,
                StructureLimits.of(MechanicaConfig.serverSettings())));
        helper.assertTrue(made.structure() != null && made.structure().parts().size() == blocks.size(), "montagem: " + made.status());
        blocks.forEach(p -> helper.assertBlockPresent(Blocks.AIR, p));
        StructureManager.Disassembly back = manager.disassemble(made.structure().id());
        helper.assertTrue(back.result() != null && back.result().status() == DisassemblyResult.Status.PLACED, "desmontagem falhou");
        blocks.forEach(p -> helper.assertBlockPresent(Blocks.OAK_PLANKS, p));
        helper.succeed();
    }
}
