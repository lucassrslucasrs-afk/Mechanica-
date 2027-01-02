package com.mechanica.showcase;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.electrical.minecraft.BatteryBlock;
import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.structures.minecraft.AirfoilBlock;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.BodyPanelBlock;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.HeadlightBlock;
import com.mechanica.structures.minecraft.ScrewBlock;
import com.mechanica.structures.minecraft.TrimBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.minecraft.Workshop;
import com.mechanica.structures.minecraft.WorkshopNetwork;
import com.mechanica.structures.minecraft.WorkshopView;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Damper;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.TrackRole;
import com.mechanica.gametest.ManualGameTests;
import com.mechanica.progression.manual.Lesson;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Monta os veiculos com blocos, como um jogador. A frente e o sul. Sem nada do cliente: serve tambem ao servidor de dois jogadores. */
final class Garage {
    static final int GROUND = -60;

    /** Coordenadas de um veiculo virado para o sul: para tras do painel, para a esquerda de quem pilota (leste) e altura do chao. */
    record Yard(ServerLevel level, ServerPlayer player, int x, int z) {
        BlockPos at(int back, int left, int up) {
            return new BlockPos(x + left, GROUND + up, z - back);
        }

        void put(String id, int back, int left, int up) {
            put(state(id), back, left, up);
        }

        void put(BlockState state, int back, int left, int up) {
            BlockPos pos = at(back, left, up);
            level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
        }

        void cabin() {
            put(state("cockpit").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 0, 0, 2);
            put(state("vehicle_seat").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 1, 0, 2);
        }

        void engine(int back, int up) {
            engine(Direction.NORTH, back, 0, up);
        }

        void engine(Direction facing, int back, int left, int up) {
            put(state("vehicle_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, facing), back, left, up);
            if (level.getBlockEntity(at(back, left, up)) instanceof Operable tank) {
                tank.useItem(new ItemStack(Items.COAL_BLOCK, 20), player);
            }
        }

        void wheel(int back, int left, int up) {
            put(state("vehicle_wheel").setValue(BlockStateProperties.HORIZONTAL_FACING, left < 0 ? Direction.WEST : Direction.EAST), back, left, up);
        }

        /** Eixo ou engrenagem atravessado no veiculo. */
        void across(String id, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.AXIS, Direction.Axis.X), back, left, up);
        }

        /** Eixo ou engrenagem em outra direcao. */
        void along(String id, Direction.Axis axis, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.AXIS, axis), back, left, up);
        }

        /** Junta: uma ponta horizontal e a outra para onde o eixo vira. */
        void joint(Direction from, Direction to, int back, int left, int up) {
            boolean side = to.getAxis() != Direction.Axis.Y;
            Direction facing = side && from.getClockWise() != to ? to : from;
            put(state("cardan").setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                    .setValue(CardanBlock.TURN, side ? CardanBlock.Turn.SIDE : to == Direction.UP ? CardanBlock.Turn.UP : CardanBlock.Turn.DOWN), back, left, up);
        }

        /** Cola tudo entre dois cantos, com os cliques de um jogador. */
        void glue(BlockPos from, BlockPos to) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "strong_glue")));
            for (BlockPos p : List.of(from, to)) {
                stack.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
            }
        }

        /** Cubo de rotor ja com as pas. */
        void hub(Direction facing, int blades, int blade, int back, int left, int up) {
            put(state("rotor_hub").setValue(BlockStateProperties.FACING, facing).setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADES, blades)
                    .setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADE, blade), back, left, up);
        }

        void propeller(Direction facing, int size, int back, int left, int up) {
            put(state("propeller").setValue(BlockStateProperties.FACING, facing).setValue(PropellerBlock.SIZE, size), back, left, up);
        }

        void foil(String id, boolean upright, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(AirfoilBlock.UPRIGHT, upright), back, left, up);
        }

        /** Asa inclinada: 1 e 2 levantam o lado esquerdo do piloto (o "left" daqui), 3 e 4 o direito. */
        void foil(String id, int tilt, int back, int left, int up) {
            put(state(id).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(AirfoilBlock.TILT, tilt), back, left, up);
        }
    }

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, id)).defaultBlockState();
    }


    /** O carro simples, sem carvao, virado para o sul. */
    static void stalled(ServerLevel level, ServerPlayer player, int x, int z) {
        Yard y = new Yard(level, player, x, z);
        car(y);
        level.removeBlockEntity(y.at(3, 1, 1)); // sem derrubar o carvao no chao
        y.put(Blocks.AIR.defaultBlockState(), 3, 1, 1);
        y.put(state("vehicle_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3, 1, 1);
    }

    /** O carro simples com tres caixotes de carga. */
    static void hauler(Yard y) {
        car(y);
        for (int[] at : new int[][] {{2, 0}, {2, -1}, {3, -1}}) {
            y.put("freight_crate", at[0], at[1], 2);
        }
    }

    /** O mesmo carro, com o tanque vazio. */
    static void dry(Yard y) {
        car(y);
        y.put(Blocks.AIR.defaultBlockState(), 3, 1, 1);
        y.put(state("vehicle_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3, 1, 1);
    }

    /** O mesmo carro, com o motor em V montado por pecas e dois radiadores. */
    static void built(Yard y) {
        car(y);
        y.put(Blocks.AIR.defaultBlockState(), 3, 1, 1);
        y.put(state("v_engine_block").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(AssembledEngineBlock.PARTS, 6), 3, 1, 1);
        y.put(state("engine_radiator").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3, 1, 2);
        y.put(state("engine_radiator").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3, 0, 2);
        if (y.level().getBlockEntity(y.at(3, 1, 1)) instanceof Operable tank) {
            tank.useItem(new ItemStack(Items.COAL, 64), y.player());
        }
    }

    /** O carro com um motor a diesel montado por pecas, como um jogador faz: controlador, virabrequim atravessado, cilindros, cabecotes. */
    static void pieces(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 3, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        y.put("vehicle_frame", 1, 0, 1);
        y.put("vehicle_frame", 2, 0, 1);
        y.put("vehicle_frame", 3, -1, 1);
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 2, left, 1);
        }
        // eixo de tras largo, com a roda de la embaixo do motor: o peso fica entre as rodas
        y.wheel(3, -1, 0);
        for (int left = 1; left <= 3; left++) {
            y.across("shaft", 3, left, 0);
        }
        y.wheel(3, 4, 0);
        y.put(state("combustion_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3, 1, 1);
        for (int left = 2; left <= 3; left++) {
            y.put(part("engine_crankshaft", Direction.EAST), 3, left, 1);
            y.put(part("engine_cylinder", Direction.UP), 3, left, 2);
            y.put(part("engine_diesel_head", Direction.UP), 3, left, 3);
        }
        y.put(part("engine_intake", Direction.UP), 3, 2, 4);
        y.put(part("engine_exhaust", Direction.UP), 3, 3, 4);
        y.put(part("engine_fuel_tank", Direction.SOUTH), 2, 2, 1); // nada encostando no chao: so as rodas
        y.put(part("engine_starter", Direction.SOUTH), 2, 3, 1);
        y.put(part("engine_cooler", Direction.NORTH), 4, 2, 1);
        y.put(part("engine_cooler", Direction.NORTH), 4, 3, 1);
        net.neoforged.neoforge.items.IItemHandler h = y.level().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, y.at(3, 1, 1), Direction.UP);
        if (h != null) {
            net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(h, new ItemStack(com.mechanica.registry.ModItems.DIESEL.get(), 16), false);
        }
    }

    private static BlockState part(String id, Direction facing) {
        return state(id).setValue(BlockStateProperties.FACING, facing);
    }

    /** Carro eletrico: motor industrial de imas sobre o eixo de tras e duas baterias industriais no meio, onde o peso nao o empina. */
    static void electric(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 5, 0, 0);
        y.across("cogwheel", 5, 0, 1);
        y.put(state("industrial_motor_housing").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(AssembledMotorBlock.PARTS, 4)
                .setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET), 5, 1, 1);
        for (int[] at : new int[][] {{0, -1}, {0, 1}, {1, 0}, {2, -1}, {2, 0}, {2, 1}, {4, -1}, {5, -1}}) {
            y.put("vehicle_frame", at[0], at[1], 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.wheel(5, left, 0);
        }
        battery(y, Direction.EAST, 3, -1, 1);
        battery(y, Direction.WEST, 3, 1, 1);
        y.put(state("electric_cable"), 3, 0, 1);
        y.put(state("electric_cable"), 4, 0, 1);
        y.put(state("electric_cable"), 4, 1, 1);
    }

    /** Carrinho utilitario: motor eletrico pequeno, duas baterias medias e porta-malas sobre o eixo de tras. */
    static void cart(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 3, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        y.put(state("motor_housing").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(AssembledMotorBlock.PARTS, 4)
                .setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET), 3, 1, 1);
        for (int[] at : new int[][] {{0, -1}, {0, 1}, {1, 0}, {1, -1}, {3, -1}}) {
            y.put("vehicle_frame", at[0], at[1], 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.wheel(3, left, 0);
            y.put(facing("headlight", Direction.SOUTH), -1, left, 1);
        }
        y.put(paint(facing("car_slope", Direction.SOUTH), DyeColor.YELLOW), -1, 0, 1);
        for (int left = -1; left <= 1; left++) {
            y.put(facing("car_trunk", Direction.NORTH), 3, left, 2);
        }
        battery(y, "advanced_battery", 4.5e6, Direction.EAST, 2, -1, 1);
        battery(y, "advanced_battery", 4.5e6, Direction.NORTH, 1, 1, 1);
        y.put(state("electric_cable"), 2, 0, 1);
        y.put(state("electric_cable"), 2, 1, 1);
    }

    /** Carro de passeio aberto, de quatro lugares: motor montado por pecas e caixa de marchas atras, lataria pintada, para-brisa, farois, buzina e porta-malas. */
    static void roadster(Yard y) {
        DyeColor color = DyeColor.RED;
        y.cabin();
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", -1, left, 0);
            y.across(left == 0 ? "cogwheel" : "shaft", 5, left, 0);
            y.put(paint(facing("car_slope", Direction.SOUTH), color), -2, left, 1);
            y.put(facing("vehicle_seat", Direction.SOUTH), 3, left, 2);
            y.put(facing("car_trunk", Direction.NORTH), 5, left, 2);
            for (int back = 1; back <= 4; back++) {
                y.put("vehicle_frame", back, left, 1);
            }
        }
        y.put("steering_rod", -1, 0, 1);
        y.put("steering_rod", 0, 0, 1);
        y.put("vehicle_frame", -1, -1, 1);
        y.put(facing("car_horn", Direction.SOUTH), -1, 1, 1);
        y.put("vehicle_frame", 0, -1, 1);
        y.put("vehicle_frame", 0, 1, 1);
        y.across("cogwheel", 5, 0, 1);
        y.put(state("speed_controller").setValue(BlockStateProperties.FACING, Direction.EAST), 5, 1, 1);
        y.put("vehicle_frame", 5, -1, 1);
        assembled(y, "engine_block", Direction.EAST, 5, 2, 1);
        y.put(paint(facing("car_body", Direction.SOUTH), color), 5, -2, 1);
        for (int left = -2; left <= 2; left++) {
            y.put(paint(facing("windshield", Direction.SOUTH), color), -1, left, 2);
            y.put(paint(facing("car_slope", Direction.NORTH), color), 6, left, 1);
        }
        for (int left : new int[] {-2, 2}) {
            y.wheel(-1, left, 0);
            y.wheel(5, left, 0);
            y.put(facing("headlight", Direction.SOUTH), -2, left, 1);
            for (int back = -1; back <= 4; back++) {
                y.put(paint(facing("car_body", Direction.SOUTH), color), back, left, 1);
            }
            for (int back = 0; back <= 5; back++) {
                y.put(paint(facing("car_body", Direction.SOUTH), color), back, left, 2);
            }
        }
    }

    /** Caminhonete: dois motores em V na frente, carda por baixo, tracao atras e cacamba com porta-malas. */
    static void pickup(Yard y) {
        DyeColor color = DyeColor.BLUE;
        driveshaft(y);
        assembled(y, "v_engine_block", Direction.NORTH, 2, 0, 1);
        y.put(facing("engine_radiator", Direction.EAST), 2, 1, 1);
        y.put("vehicle_frame", 0, 1, 1);
        y.put("vehicle_frame", 1, 1, 1);
        BlockState skin = paint(facing("car_body", Direction.SOUTH), color);
        BlockState bed = paint(facing("car_body", Direction.SOUTH), DyeColor.GRAY);
        for (int left = -2; left <= 2; left++) {
            boolean side = Math.abs(left) == 2;
            y.put(side ? facing("headlight", Direction.SOUTH) : skin, -1, left, 1);
            y.put(paint(facing("windshield", Direction.SOUTH), color), -1, left, 2);
            y.put(skin, 2, left, 2);
            y.put(skin, 2, left, 3);
            for (int back = 3; back <= 9; back++) {
                y.put(bed, back, left, 2);
                if (side || back == 9) {
                    y.put(skin, back, left, 3);
                }
            }
            if (side) {
                for (int back = 0; back <= 1; back++) {
                    y.put(skin, back, left, 1);
                    y.put(skin, back, left, 2);
                }
            } else {
                y.put(facing("car_trunk", Direction.NORTH), 3, left, 3);
            }
        }
    }

    /** Caminhao de tres eixos: motor em V na frente, caixa pesada, carda ate os dois eixos de tras e seis contêineres cheios. */
    static void truck(Yard y) {
        BlockState skin = paint(facing("car_body", Direction.SOUTH), DyeColor.ORANGE);
        y.put(facing("cockpit", Direction.NORTH), 0, 0, 3);
        y.put(facing("vehicle_seat", Direction.SOUTH), 1, 0, 3);
        y.put("steering_rod", 0, 0, 2);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 1);
        }
        assembled(y, "v_engine_block", Direction.NORTH, 2, 0, 2);
        y.put(state("heavy_gearbox").setValue(BlockStateProperties.FACING, Direction.NORTH), 3, 0, 2);
        y.put(state("drive_joint").setValue(BlockStateProperties.FACING, Direction.NORTH), 4, 0, 2);
        y.put(state("drive_joint").setValue(BlockStateProperties.FACING, Direction.SOUTH), 9, 1, 1);
        y.joint(Direction.SOUTH, Direction.WEST, 10, 1, 1);
        for (int back = 10; back <= 13; back++) {
            y.across("cogwheel", back, 0, 1);
        }
        for (int side : new int[] {-1, 1}) {
            tire(y, 1, 0, 2 * side, 1);
            y.put(facing("engine_radiator", Direction.EAST), 2, side, 2);
            y.put("vehicle_frame", 0, side, 2);
            y.put("vehicle_frame", 1, side, 2);
            for (int back : new int[] {11, 13}) {
                y.across("shaft", back, side, 1);
                tire(y, 1, back, 2 * side, 1);
            }
        }
        y.put("vehicle_frame", 1, 0, 2);
        for (int back = 3; back <= 14; back++) {
            y.put("vehicle_frame", back, -1, 2);
        }
        for (int left = -2; left <= 2; left++) {
            boolean side = Math.abs(left) == 2;
            y.put(side ? facing("headlight", Direction.SOUTH) : skin, -1, left, 2);
            y.put(paint(facing("windshield", Direction.SOUTH), DyeColor.ORANGE), -1, left, 3);
            y.put(skin, 2, left, 3);
            y.put(skin, 2, left, 4);
            if (side) {
                for (int back = 0; back <= 1; back++) {
                    y.put(skin, back, left, 2);
                    y.put(skin, back, left, 3);
                }
            }
            for (int back = 3; back <= 14; back++) {
                y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.GRAY), back, left, 3);
            }
        }
        y.put(facing("car_horn", Direction.SOUTH), 1, 1, 3);
        for (int back = 6; back <= 8; back++) {
            for (int side : new int[] {-1, 1}) {
                y.put(facing("container", side < 0 ? Direction.WEST : Direction.EAST), back, side, 4);
                fill(y, new ItemStack(Items.IRON_INGOT, 64), back, side, 4);
            }
        }
        belt(y.level(), y.player(), y.at(4, 0, 2), y.at(9, 1, 1), "mechanica:reinforced_driveshaft");
    }

    /** Caminhao de mina: rodas de 3 blocos, motor industrial, caixa pesada, reducao por engrenagens e onze caixas a granel cheias. @param cooled com os radiadores que ele pede */
    static void mining(Yard y, boolean cooled) {
        BlockState skin = paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW);
        y.put(facing("cockpit", Direction.NORTH), 0, 0, 3);
        y.put(facing("vehicle_seat", Direction.SOUTH), 1, 0, 3);
        y.put("steering_rod", 0, 0, 2);
        for (int left = -3; left <= 3; left++) {
            y.put("steering_rod", 0, left, 1);
            y.across(left == 0 ? "large_cogwheel" : "shaft", 8, left, 1);
            for (int back = 0; back <= 9; back++) {
                if (Math.abs(left) == 2 && back < 7) {
                    y.put("vehicle_frame", back, left, 2);
                }
                if (back >= 2 && (back < 6 || left != 2 && left != 1)) {
                    y.put("vehicle_frame", back, left, 3);
                }
            }
            y.put(Math.abs(left) == 3 ? facing("headlight", Direction.SOUTH) : skin, -1, left, 2);
            y.put(paint(facing("windshield", Direction.SOUTH), DyeColor.YELLOW), -1, left, 3);
        }
        for (int left = -1; left <= 1; left++) {
            y.put("vehicle_frame", 1, left, 2);
        }
        for (int side : new int[] {-1, 1}) {
            tire(y, 2, 0, 4 * side, 1);
            tire(y, 2, 8, 4 * side, 1);
            for (int back = 0; back <= 1; back++) {
                y.put(skin, back, 3 * side, 2);
                y.put(skin, back, 3 * side, 3);
                y.put("vehicle_frame", back, 2 * side, 3);
            }
        }
        y.across("cogwheel", 7, 0, 2);
        y.put(state("heavy_gearbox").setValue(BlockStateProperties.FACING, Direction.WEST), 7, 1, 2);
        assembled(y, "industrial_engine_block", Direction.EAST, 7, 2, 2);
        if (cooled) {
            y.put(facing("industrial_radiator", Direction.EAST), 7, 2, 3);
            y.put(facing("industrial_radiator", Direction.EAST), 6, 2, 3);
        }
        for (int back = 3; back <= 6; back++) {
            for (int left = -1; left <= 1; left++) {
                if (back < 6 || left < 1) {
                    y.put(facing("storage_bin", Direction.NORTH), back, left, 4);
                    fill(y, new ItemStack(Items.COBBLESTONE, 64), back, left, 4);
                }
            }
        }
    }

    /** Carro sem bateria: um motor em V so gira um motor eletrico, que vira gerador e alimenta por cabos o das rodas. */
    static void generator(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 6, 0, 0);
        y.across("cogwheel", 6, 0, 1);
        assembled(y, "v_engine_block", Direction.EAST, 3, -1, 1);
        y.put(facing("engine_radiator", Direction.NORTH), 2, -1, 1);
        magnetMotor(y, 3, 0, 1);
        magnetMotor(y, 6, 1, 1);
        for (int[] at : new int[][] {{0, -1}, {0, 1}, {1, 0}, {1, -1}, {2, 0}, {2, 1}, {4, -1}, {5, -1}, {6, -1}}) {
            y.put("vehicle_frame", at[0], at[1], 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.wheel(6, left, 0);
        }
        for (int[] at : new int[][] {{3, 1, 1}, {4, 0, 1}, {4, 1, 1}, {5, 1, 1}, {5, 1, 2}, {6, 1, 2}}) {
            y.put("electric_cable", at[0], at[1], at[2]);
        }
    }

    /** Lancha de quatro lugares num lago: casco de cinco por nove, motor montado por pecas, eixo vedado na popa, helice e leme embaixo dela. */
    static void boat(Yard y, boolean lake) {
        if (lake) {
            for (int left = -34; left <= 34; left++) {
                for (int back = 16; back >= -230; back--) {
                    boolean edge = Math.abs(left) == 34 || back == 16 || back == -230;
                    for (int up = 0; up <= 2; up++) {
                        y.level().setBlock(y.at(back, left, up), (edge ? Blocks.SMOOTH_STONE : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
        DyeColor side = DyeColor.WHITE;
        for (int left = -2; left <= 2; left++) {
            y.put(paint(facing("boat_bow", Direction.SOUTH), DyeColor.RED), -2, left, 2);
            y.put(paint(facing("boat_bow", Direction.SOUTH), side), -3, left, 3);
            for (int back = -1; back <= 6; back++) {
                y.put(paint(facing("boat_hull", Direction.SOUTH), DyeColor.RED), back, left, 2);
            }
            if (left != 0) {
                y.put(paint(facing("boat_hull", Direction.SOUTH), side), 6, left, 3);
            }
        }
        for (int back = -2; back <= 5; back++) {
            y.put(paint(facing("boat_hull", Direction.SOUTH), side), back, -2, 3);
            y.put(paint(facing("boat_hull", Direction.SOUTH), side), back, 2, 3);
        }
        y.put(facing("cockpit", Direction.NORTH), 0, 0, 3);
        for (int[] at : new int[][] {{1, 0}, {1, 1}, {2, 0}, {2, 1}}) {
            y.put(facing("vehicle_seat", Direction.SOUTH), at[0], at[1], 3);
        }
        assembled(y, "engine_block", Direction.NORTH, 3, 0, 3);
        y.along("shaft", Direction.Axis.Z, 4, 0, 3);
        y.along("shaft", Direction.Axis.Z, 5, 0, 3);
        y.along("stern_tube", Direction.Axis.Z, 6, 0, 3);
        y.joint(Direction.SOUTH, Direction.DOWN, 7, 0, 3);
        y.along("shaft", Direction.Axis.Y, 7, 0, 2);
        y.joint(Direction.NORTH, Direction.UP, 7, 0, 1);
        y.put(state("boat_screw").setValue(BlockStateProperties.FACING, Direction.NORTH), 8, 0, 1);
        y.put(facing("boat_rudder", Direction.SOUTH), 9, 0, 1);
        for (int[] at : new int[][] {{0, -1, 3}, {1, -1, 3}, {2, -1, 3}, {3, -1, 3}, {4, -1, 3}, {5, -1, 3}, {5, -1, 4}, {6, -1, 4}, {7, -1, 4}, {8, -1, 4}, {9, -1, 4}, {9, 0, 4}, {9, 0, 3}, {9, 0, 2}}) {
            y.put("steering_rod", at[0], at[1], at[2]);
        }
        y.put(facing("headlight", Direction.SOUTH), -3, -1, 4);
        y.put(facing("headlight", Direction.SOUTH), -3, 1, 4);
    }

    /** A mesma lancha com quatro caixas a granel cheias: passa do que o casco aguenta. */
    static void overloaded(Yard y) {
        boat(y, false);
        for (int back = 1; back <= 2; back++) {
            y.put(facing("storage_bin", Direction.NORTH), back, 1, 3);
            fill(y, new ItemStack(Items.COBBLESTONE, 64), back, 1, 3);
        }
        for (int side : new int[] {-1, 1}) {
            y.put(facing("storage_bin", Direction.NORTH), -1, side, 3);
            fill(y, new ItemStack(Items.COBBLESTONE, 64), -1, side, 3);
        }
    }

    /** Um lago raso de pedra: {@code wide} para cada lado, de {@code back} ate {@code front}, com esta fundura. */
    private static void lake(Yard y, int wide, int back, int front, int deep) {
        for (int left = -wide; left <= wide; left++) {
            for (int b = back; b >= front; b--) {
                boolean edge = Math.abs(left) == wide || b == back || b == front;
                for (int up = 0; up < deep; up++) {
                    y.level().setBlock(y.at(b, left, up), (edge ? Blocks.SMOOTH_STONE : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /**
     * Navio de carga de 11 por 44: proa que se abre, tres poroes separados por paredes, conves com escotilhas, dois motores industriais,
     * helices de 3 blocos e quatro lemes empilhados de cada lado. O painel fica no conves, em (0, 0, 10).
     */
    static void ship(Yard y) {
        ship(y, false);
    }

    /**
     * Com {@code big}: o mesmo navio mais fundo na agua, com uma quilha embaixo da popa onde vai um motor naval e a helice de navio de
     * sete blocos, no meio, alem das duas helices dos lados.
     */
    static void ship(Yard y, boolean big) {
        lake(y, 45, 24, -330, big ? 13 : 7);
        int keel = big ? 9 : 4;
        int d = keel - 4;
        for (int z = 0; z < 44; z++) {
            int back = z - 32;
            for (int up = 0; up <= 5; up++) {
                int start = 5 - up;
                int half = Math.min(5, 1 + z - start);
                for (int left = -half; left <= half && z >= start; left++) {
                    boolean wall = Math.abs(left) == half || Math.abs(left) == half - 1 && half < 5 || z == 43 || z == start || z == 14 || z == 29;
                    boolean hatch = up == 5 && Math.abs(left) <= 1 && z % 15 >= 7 && z % 15 <= 9;
                    if (hatch || !wall && up != 0 && up != 5) {
                        continue;
                    }
                    boolean bow = z == start || Math.abs(left) == half && half < 5;
                    if (z == 43 && up == 1 && Math.abs(left) == 3) {
                        y.along("stern_tube", Direction.Axis.Z, back, left, keel + up);
                        continue;
                    }
                    DyeColor color = up < 2 ? DyeColor.RED : wall ? DyeColor.BLACK : DyeColor.BROWN;
                    y.put(paint(facing(bow ? "boat_bow" : "boat_hull", Direction.SOUTH), color), back, left, keel + up);
                }
            }
        }
        for (int[] at : new int[][] {{-26, 0}, {-25, 1}, {-25, -1}, {-12, 0}, {-11, 0}, {-10, 0}, {-12, 2}, {-11, 2}, {-10, 2}, {-12, -2}, {-11, -2}, {-10, -2}, {0, 0}, {1, 0}, {2, 0}, {3, 0}, {1, 3}, {1, -3}}) {
            y.put(facing("storage_bin", Direction.NORTH), at[0], at[1], keel + 1);
            fill(y, new ItemStack(Items.COBBLESTONE, 64), at[0], at[1], keel + 1);
        }
        // ponte
        for (int left = -3; left <= 3; left++) {
            y.put(paint(facing("windshield", Direction.SOUTH), DyeColor.WHITE), -1, left, 10 + d);
            y.put(paint(facing("boat_hull", Direction.SOUTH), DyeColor.WHITE), 4, left, 10 + d);
            y.put(paint(facing("boat_hull", Direction.SOUTH), DyeColor.WHITE), 4, left, 11 + d);
        }
        for (int back = 0; back <= 3; back++) {
            for (int side : new int[] {-3, 3}) {
                y.put(paint(facing("boat_hull", Direction.SOUTH), DyeColor.WHITE), back, side, 10 + d);
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 0, 0, 10 + d);
        y.put(facing("vehicle_seat", Direction.SOUTH), 1, 0, 10 + d);
        y.put(facing("car_horn", Direction.SOUTH), 0, 2, 10 + d);
        y.put(facing("headlight", Direction.SOUTH), -32, 0, 10 + d);
        // direcao: por dentro da ponte, por cima da parede de tras, e pela popa ate os lemes
        for (int[] at : new int[][] {{0, -1, 10}, {1, -1, 10}, {2, -1, 10}, {3, -1, 10}, {3, -1, 11}, {3, -1, 12}, {4, -1, 12}, {5, -1, 12}, {5, -1, 11}, {5, -1, 10}, {5, 0, 10}, {6, 0, 10}, {7, 0, 10}, {8, 0, 10},
                {9, 0, 10}, {10, 0, 10}, {11, 0, 10}, {12, 0, 10}, {13, 0, 10}}) {
            y.put("steering_rod", at[0], at[1], at[2] + d);
        }
        for (int side : new int[] {-1, 1}) {
            int left = 3 * side;
            for (int k = 1; k <= 3; k++) {
                y.put("steering_rod", 13, k * side, 10 + d);
            }
            y.put("steering_rod", 13, left, 9 + d);
            y.put("steering_rod", 13, left, 8 + d);
            for (int up = 4 + d; up <= 7 + d; up++) {
                y.put(facing("boat_rudder", Direction.SOUTH), 13, left, up);
            }
            assembled(y, "industrial_engine_block", Direction.NORTH, 8, left, keel + 1);
            y.put(facing("industrial_radiator", Direction.EAST), 8, left + side, keel + 1);
            y.put(facing("industrial_radiator", Direction.EAST), 8, left - side, keel + 1);
            y.along("shaft", Direction.Axis.Z, 9, left, keel + 1);
            y.along("shaft", Direction.Axis.Z, 10, left, keel + 1);
            y.put(state("boat_screw").setValue(BlockStateProperties.FACING, Direction.NORTH).setValue(ScrewBlock.SIZE, 1), 12, left, keel + 1);
        }
        if (big) { // quilha da popa: casco fechado, motor naval, eixo, tubo vedado e a helice de navio
            int line = keel - 3;
            for (int back = 4; back <= 11; back++) {
                for (int left = -1; left <= 1; left++) {
                    for (int up = line - 1; up < keel; up++) {
                        boolean drive = left == 0 && up == line && back >= 8;
                        if (!drive) {
                            y.put(paint(facing("boat_hull", Direction.SOUTH), DyeColor.RED), back, left, up);
                        }
                    }
                }
            }
            y.put(facing("marine_engine", Direction.NORTH), 8, 0, line);
            if (y.level().getBlockEntity(y.at(8, 0, line)) instanceof Operable tank) {
                tank.useItem(new ItemStack(Items.COAL, 64), y.player());
            }
            y.along("shaft", Direction.Axis.Z, 9, 0, line);
            y.along("shaft", Direction.Axis.Z, 10, 0, line);
            y.along("stern_tube", Direction.Axis.Z, 11, 0, line);
            y.put(state("ship_screw").setValue(BlockStateProperties.FACING, Direction.NORTH), 12, 0, line);
        }
    }

    /** Submarino fechado de 5 por 5 por 14: 36 tanques de lastro no fundo, janelas, escotilha, motor eletrico e seis baterias. O painel fica em (0, 0, 16). */
    static void submarine(Yard y) {
        lake(y, 24, 20, -130, 16);
        int base = 14;
        for (int back = -2; back <= 11; back++) {
            for (int left = -2; left <= 2; left++) {
                for (int up = 1; up <= 5; up++) {
                    boolean rim = Math.abs(left) == 2 || up == 1 || up == 5;
                    boolean end = back == -2 || back == 11;
                    if (!rim && !end) {
                        y.put(Blocks.AIR.defaultBlockState(), back, left, base + up);
                        continue;
                    }
                    DyeColor color = up > 2 ? DyeColor.YELLOW : DyeColor.BLACK;
                    boolean window = back == -2 && !rim || Math.abs(left) == 2 && up == 3 && (back == 0 || back == 1 || back == 3);
                    BlockState piece = up == 1 && Math.abs(left) < 2 && !end ? state("ballast_tank") : paint(facing(window ? "hull_window" : back == -2 ? "boat_bow" : "boat_hull", Direction.SOUTH), color);
                    y.put(piece, back, left, base + up);
                }
            }
        }
        y.along("stern_tube", Direction.Axis.Z, 11, 0, base + 2);
        y.put("sealed_rod", 11, -1, base + 4);
        y.put(state("hatch"), 3, 0, base + 5);
        y.put(facing("headlight", Direction.SOUTH).setValue(HeadlightBlock.LIT, true), -2, 0, base + 6);
        y.put(facing("cockpit", Direction.NORTH), 0, 0, base + 2);
        y.put(facing("vehicle_seat", Direction.SOUTH), 1, 0, base + 2);
        y.put(facing("industrial_motor_housing", Direction.SOUTH).setValue(AssembledMotorBlock.PARTS, 4).setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET), 8, 0, base + 2);
        y.along("shaft", Direction.Axis.Z, 9, 0, base + 2);
        y.along("shaft", Direction.Axis.Z, 10, 0, base + 2);
        y.put(state("boat_screw").setValue(BlockStateProperties.FACING, Direction.NORTH).setValue(ScrewBlock.SIZE, 1), 12, 0, base + 2);
        for (int side : new int[] {-1, 1}) {
            Direction inward = side > 0 ? Direction.WEST : Direction.EAST;
            battery(y, inward, 5, side, base + 2);
            battery(y, inward, 6, side, base + 2);
            battery(y, Direction.SOUTH, 7, side, base + 2);
            y.put(state("electric_cable"), 8, side, base + 2);
        }
        for (int[] at : new int[][] {{5, 0, 2}, {6, 0, 2}, {7, 0, 2}, {7, 0, 3}, {8, 0, 3}}) {
            y.put(state("electric_cable"), at[0], at[1], base + at[2]);
        }
        for (int[] at : new int[][] {{0, -1, 2}, {0, -1, 3}, {0, -1, 4}, {1, -1, 4}, {2, -1, 4}, {3, -1, 4}, {4, -1, 4}, {5, -1, 4}, {6, -1, 4}, {7, -1, 4}, {8, -1, 4}, {9, -1, 4}, {10, -1, 4}, {12, -1, 4}, {13, -1, 4}, {13, 0, 4}}) {
            y.put("steering_rod", at[0], at[1], base + at[2]);
        }
        for (int up = 1; up <= 3; up++) {
            y.put(facing("boat_rudder", Direction.SOUTH), 13, 0, base + up);
        }
    }

    private static void magnetMotor(Yard y, int back, int left, int up) {
        y.put(facing("industrial_motor_housing", Direction.EAST).setValue(AssembledMotorBlock.PARTS, 4).setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.MAGNET), back, left, up);
    }

    private static void tire(Yard y, int size, int back, int left, int up) {
        y.put(facing("vehicle_wheel", left < 0 ? Direction.WEST : Direction.EAST).setValue(WheelBlock.TIRE, size), back, left, up);
    }

    /** Enche um deposito. */
    private static void fill(Yard y, ItemStack stack, int back, int left, int up) {
        IItemHandler inside = y.level().getCapability(Capabilities.ItemHandler.BLOCK, y.at(back, left, up), null);
        while (ItemHandlerHelper.insertItem(inside, stack.copy(), false).isEmpty()) {
        }
    }

    private static BlockState facing(String id, Direction facing) {
        return state(id).setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    private static BlockState paint(BlockState state, DyeColor color) {
        return state.setValue(BodyPanelBlock.COLOR, color);
    }

    /** Motor de combustao com todas as pecas e um pack de carvao, no lugar do que estiver ali. */
    private static void assembled(Yard y, String id, Direction facing, int back, int left, int up) {
        int parts = id.startsWith("industrial") ? 7 : 6;
        y.level().removeBlockEntity(y.at(back, left, up)); // sem derrubar o carvao no chao
        y.put(Blocks.AIR.defaultBlockState(), back, left, up);
        y.put(facing(id, facing).setValue(AssembledEngineBlock.PARTS, parts), back, left, up);
        if (y.level().getBlockEntity(y.at(back, left, up)) instanceof Operable tank) {
            tank.useItem(new ItemStack(Items.COAL, 64), y.player());
        }
    }

    private static void battery(Yard y, Direction terminals, int back, int left, int up) {
        battery(y, "industrial_battery", 1.2e7, terminals, back, left, up);
    }

    private static void battery(Yard y, String id, double joules, Direction terminals, int back, int left, int up) {
        y.put(state(id).setValue(BatteryBlock.TERMINALS, terminals), back, left, up);
        ItemStack charged = new ItemStack(state(id).getBlock());
        charged.set(ModDataComponents.BATTERY.get(), new PackedBattery(joules, 1.0, 0.0));
        y.level().getBlockEntity(y.at(back, left, up)).applyComponentsFromItemStack(charged);
    }

    /** Transmissao toda a mostra: motor, caixa de marchas, embreagem e uma correia ate o eixo de tras. */
    static void geared(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
        }
        for (int back = 1; back <= 6; back++) {
            if (back != 3) {
                y.put("vehicle_frame", back, 0, 1);
            }
        }
        y.engine(Direction.EAST, 3, -1, 1);
        y.put(state("speed_controller").setValue(BlockStateProperties.FACING, Direction.EAST), 3, 0, 1);
        y.put(state("clutch").setValue(BlockStateProperties.FACING, Direction.EAST), 3, 1, 1);
        y.across("pulley", 3, 2, 1);
        y.across("pulley", 6, 2, 0);
        for (int left = -2; left <= 1; left++) {
            y.across("shaft", 6, left, 0);
        }
        for (int side : new int[] {-1, 1}) {
            y.wheel(0, 2 * side, 0);
            y.wheel(6, 3 * side, 0);
        }
        belt(y.level(), y.player(), y.at(3, 2, 1), y.at(6, 2, 0), "mechanica:drive_belt");
    }

    /** Motor na frente e tracao atras, com um carda descendo por baixo do carro. */
    static void driveshaft(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
        }
        for (int back = 0; back <= 8; back++) {
            y.put("vehicle_frame", back, -1, 1);
        }
        y.put("vehicle_frame", 1, 0, 1);
        y.engine(Direction.NORTH, 2, 0, 1);
        y.put(state("drive_joint").setValue(BlockStateProperties.FACING, Direction.NORTH), 3, 0, 1);
        y.put(state("drive_joint").setValue(BlockStateProperties.FACING, Direction.SOUTH), 6, 1, 0);
        y.joint(Direction.SOUTH, Direction.WEST, 7, 1, 0);
        y.across("cogwheel", 7, 0, 0);
        y.across("cogwheel", 8, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.across("shaft", 8, side, 0);
            y.wheel(0, 2 * side, 0);
            y.wheel(8, 2 * side, 0);
        }
        belt(y.level(), y.player(), y.at(3, 0, 1), y.at(6, 1, 0), "mechanica:driveshaft");
    }

    /** Tracao atras por duas engrenagens; direcao na frente por barras. */
    static void car(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 0);
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 3, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        y.engine(Direction.EAST, 3, 1, 1);
        y.put("vehicle_frame", 1, 0, 1);
        y.put("vehicle_frame", 2, 0, 1);
        y.put("vehicle_frame", 3, -1, 1);
        for (int left : new int[] {-1, 1}) {
            y.wheel(0, left, 0);
            y.wheel(3, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 2, left, 1);
        }
    }

    /** Trator pequeno, de chassi modular, com pneus agricolas; na frente, um campo de lama. */
    static void tractor(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", 4, 0, 0);
        y.across("cogwheel", 4, 0, 1);
        y.engine(Direction.EAST, 4, 1, 1);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
            if (left != 0) {
                y.across("shaft", 4, left, 0);
            }
        }
        for (int side : new int[] {-1, 1}) {
            fitted(y, Tire.FARM_NARROW, 0, 2 * side, 0);
            fitted(y, Tire.FARM_WIDE, 4, 2 * side, 0);
            y.put("modular_chassis", 0, side, 1);
            y.put("modular_chassis", 0, 2 * side, 1);
            y.put("modular_chassis", 4, 2 * side, 1);
        }
        y.put("modular_chassis", 4, -1, 1);
        for (int back = 1; back <= 3; back++) {
            y.put("modular_chassis", back, 0, 1);
            y.put("modular_chassis", back, -1, 1);
        }
        for (int left = -1; left <= 1; left++) {
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.GREEN), 4, left, 2);
        }
        for (int ahead = 3; ahead < 90; ahead++) {
            for (int left = -16; left <= 16; left++) {
                y.put((left % 5 == 0 ? Blocks.FARMLAND : Blocks.MUD).defaultBlockState(), -ahead, left, -1);
            }
        }
    }

    /** Prancha de treze blocos em duas fileiras de chassi modular sem chapas, com nove blocos de ouro no meio do vao. */
    static void sagging(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        y.put("steering_rod", 0, 0, 0);
        y.across("cogwheel", 12, 0, 0);
        y.across("cogwheel", 12, 0, 1);
        y.engine(Direction.EAST, 12, 1, 1);
        for (int back = 0; back <= 11; back++) {
            y.put("modular_chassis", back, -1, 1);
            y.put("modular_chassis", back, 1, 1);
        }
        y.put("modular_chassis", 12, -1, 1);
        y.put("modular_chassis", 2, 0, 1);
        y.put("modular_chassis", 10, 0, 1);
        for (int back = 5; back <= 7; back++) {
            y.put(Blocks.GOLD_BLOCK.defaultBlockState(), back, 0, 2);
        }
        for (int side : new int[] {-1, 1}) {
            fitted(y, Tire.SOLID_RUBBER, 0, side, 0);
            fitted(y, Tire.SOLID_RUBBER, 12, side, 0);
            for (int back = 5; back <= 7; back++) {
                y.put(Blocks.GOLD_BLOCK.defaultBlockState(), back, side, 2);
            }
        }
        y.glue(y.at(5, -1, 1), y.at(7, 1, 2));
    }

    /** Chassi curto de quatro rodas, com o motor sobre o eixo de tras. @param length onde ficam as de tras */
    private static void bed(Yard y, int length) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        y.across("cogwheel", length, 0, 0);
        y.across("cogwheel", length, 0, 1);
        y.engine(Direction.EAST, length, 1, 1);
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
            if (left != 0) {
                y.across("shaft", length, left, 0);
            }
        }
        for (int side : new int[] {-1, 1}) {
            y.put("medium_chassis", 0, side, 1);
            y.put("medium_chassis", 0, 2 * side, 1);
            y.put("medium_chassis", length, 2 * side, 1);
        }
        y.put("medium_chassis", length, -1, 1);
        for (int back = 1; back < length; back++) {
            y.put("medium_chassis", back, 0, 1);
            y.put("medium_chassis", back, -1, 1);
        }
    }

    /** Suspensao com mola e amortecedor, encaixados com os cliques de um jogador. */
    private static void hub(Yard y, SuspensionKind kind, Spring spring, Damper damper, Tire tire, int back, int left) {
        BlockPos pos = y.at(back, left, 0);
        y.put(facing(kind.id(), left < 0 ? Direction.WEST : Direction.EAST), back, left, 0);
        for (ItemStack part : new ItemStack[] {spring == null ? ItemStack.EMPTY : new ItemStack(ModItems.SPRINGS.get(spring).get()), damper == null ? ItemStack.EMPTY : new ItemStack(ModItems.DAMPERS.get(damper).get()),
                tire == null ? ItemStack.EMPTY : new ItemStack(ModItems.TIRES.get(tire).get())}) {
            if (!part.isEmpty()) {
                y.level().getBlockState(pos).useItemOn(part, y.level(), y.player(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            }
        }
    }

    /** Independente na frente e atras, com lombadas no caminho. */
    static void sprung(Yard y, Damper damper) {
        bed(y, 4);
        for (int side : new int[] {-2, 2}) {
            hub(y, SuspensionKind.FRONT, Spring.LIGHT_COIL, damper, Tire.OFF_ROAD, 0, side);
            hub(y, SuspensionKind.REAR, Spring.LIGHT_COIL, damper, Tire.OFF_ROAD, 4, side);
        }
        for (int ahead = 9; ahead < 160; ahead += 7) {
            for (int left = -6; left <= 6; left++) {
                y.put(Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), -ahead, left, 0);
            }
        }
    }

    /** Tres eixos: os dois de tras numa balanca, com blocos de ferro em cima, por um chao com lajes soltas. */
    static void bogie(Yard y) {
        bed(y, 5);
        for (int side : new int[] {-2, 2}) {
            hub(y, SuspensionKind.FRONT, Spring.REINFORCED_COIL, Damper.REINFORCED, Tire.REINFORCED, 0, side);
            hub(y, SuspensionKind.ARTICULATED, Spring.HIGH_STRENGTH_COIL, Damper.REINFORCED, Tire.REINFORCED, 5, side);
            hub(y, SuspensionKind.ARTICULATED, Spring.HIGH_STRENGTH_COIL, Damper.REINFORCED, Tire.REINFORCED, 7, side);
            y.put("medium_chassis", 6, side, 1);
            y.put("medium_chassis", 7, side, 1);
        }
        for (int left = -1; left <= 1; left++) {
            y.put("medium_chassis", 6, left, 1);
            y.put("medium_chassis", 7, left, 1);
            for (int back = 5; back <= 7; back++) {
                y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.ORANGE), back, left, 2);
            }
            y.put("industrial_battery", 6, left, 3);
        }
        for (int ahead = 9; ahead < 140; ahead += 3) {
            for (int left = -6; left <= 6; left++) {
                if (Math.floorMod(ahead * 7 + left * 5, 4) == 0) {
                    y.put(Blocks.COBBLESTONE_SLAB.defaultBlockState(), -ahead, left, 0);
                }
            }
        }
    }

    /** Encaixa um freio com o clique de um jogador. */
    private static void brake(Yard y, Brake brake, int back, int left) {
        BlockPos pos = y.at(back, left, 0);
        y.level().getBlockState(pos).useItemOn(new ItemStack(ModItems.BRAKES.get(brake).get()), y.level(), y.player(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** Chassi com a linha de forca por baixo: motor, caixa manual e diferencial, e direcao com caixa e terminais. */
    static void bogged(Yard y) {
        y.cabin();
        y.put("steering_box", 0, 0, 1);
        y.put("steering_rod", 0, 0, 0);
        y.put("tie_rod_end", 0, -1, 0);
        y.put("tie_rod_end", 0, 1, 0);
        y.engine(Direction.NORTH, 1, 0, 0);
        y.put(state("manual_gearbox").setValue(BlockStateProperties.FACING, Direction.NORTH), 2, 0, 0);
        y.along("shaft", Direction.Axis.Z, 3, 0, 0);
        y.put(facing("lockable_differential", Direction.NORTH), 4, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.across("shaft", 4, side, 0);
            fitted(y, Tire.REINFORCED, 0, 2 * side, 0);
            fitted(y, Tire.REINFORCED, 4, 2 * side, 0);
            y.put("medium_chassis", 0, side, 1);
            y.put("medium_chassis", 0, 2 * side, 1);
            y.put("medium_chassis", 4, 2 * side, 1);
        }
        for (int back = 1; back <= 4; back++) {
            for (int left = -1; left <= 1; left++) {
                y.put("medium_chassis", back, left, 1);
            }
        }
        y.put(Blocks.IRON_BLOCK.defaultBlockState(), 4, 1, 2); // carga de um lado so: a outra roda fica leve
        y.put(Blocks.IRON_BLOCK.defaultBlockState(), 4, 2, 2);
        y.glue(y.at(4, 1, 1), y.at(4, 2, 2));
        for (int ahead = -8; ahead < 200; ahead++) {
            for (int left = -14; left < 0; left++) {
                y.put(Blocks.PACKED_ICE.defaultBlockState(), -ahead, left, -1);
            }
            for (int left = 0; left <= 14; left++) {
                y.put(Blocks.STONE_BRICKS.defaultBlockState(), -ahead, left, -1);
            }
        }
    }

    /** Trator de rodas grandes atras e pequenas na frente, com tracao nas quatro: caixa de doze marchas, distribuidor e dois diferenciais. */
    static void fourByFour(Yard y) {
        y.cabin();
        y.put("steering_box", 0, 0, 1);
        y.along("shaft", Direction.Axis.Z, 1, 0, 0);
        y.along("shaft", Direction.Axis.Z, 2, 0, 0);
        y.along("shaft", Direction.Axis.Z, 4, 0, 0);
        y.put(facing("torque_distributor", Direction.NORTH), 3, 0, 0);
        y.put(facing("lockable_differential", Direction.NORTH), 0, 0, 0);
        y.put(facing("industrial_differential", Direction.NORTH), 5, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.across("shaft", 0, side, 0);
            y.across("shaft", 5, side, 0);
            fitted(y, Tire.FARM_NARROW, 0, 2 * side, 0);
            fitted(y, Tire.HEAVY_FARM, 5, 2 * side, 0);
            y.put("tie_rod_end", 0, side, 1);
            y.put("tie_rod_end", 0, 2 * side, 1);
            y.put("heavy_chassis", 5, 2 * side, 1);
        }
        for (int back = 1; back <= 5; back++) {
            for (int left = -1; left <= 1; left++) {
                if (back != 3 || left < 0) {
                    y.put("heavy_chassis", back, left, 1);
                }
            }
        }
        y.joint(Direction.EAST, Direction.DOWN, 3, 0, 1);
        y.put(state("multi_gearbox").setValue(BlockStateProperties.FACING, Direction.WEST), 3, 1, 1);
        y.engine(Direction.EAST, 3, 2, 1);
        for (int left = -1; left <= 1; left++) {
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.GREEN), 5, left, 2);
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.GREEN), 4, left, 2);
        }
        y.put("industrial_battery", 3, -1, 2);
    }

    /** Fila de rodas de esteira, da frente para tras, e a esteira posta com um clique. */
    private static void tracked(Yard y, Tire belt, int left, TrackRole... roles) {
        for (int back = 0; back < roles.length; back++) {
            y.put(facing(roles[back].id(), left < 0 ? Direction.WEST : Direction.EAST), back, left, 0);
        }
        BlockPos pos = y.at(1, left, 0);
        y.level().getBlockState(pos).useItemOn(new ItemStack(ModItems.TRACKS.get(belt).get()), y.level(), y.player(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** Uma esteira de cada lado, um motor e o diferencial entre as motrizes, com a direcao ate ele por cima. */
    static void crawler(Yard y) {
        y.cabin();
        y.engine(Direction.NORTH, 1, 0, 0);
        y.along("shaft", Direction.Axis.Z, 2, 0, 0);
        y.put(state("automatic_gearbox").setValue(BlockStateProperties.FACING, Direction.NORTH), 3, 0, 0);
        y.along("shaft", Direction.Axis.Z, 4, 0, 0);
        y.put(facing("track_differential", Direction.NORTH), 5, 0, 0);
        for (int back = 0; back <= 5; back++) {
            y.put("steering_rod", back, 0, 1);
            for (int side : new int[] {-1, 1}) {
                if (back < 5) {
                    y.put("track_frame", back, side, 0);
                } else {
                    y.across("shaft", back, side, 0);
                }
                y.put("medium_chassis", back, side, 1);
            }
        }
        for (int side : new int[] {-2, 2}) {
            tracked(y, Tire.STEEL_TRACK, side, TrackRole.TENSIONER, TrackRole.SPRUNG_ROLLER, TrackRole.SPRUNG_ROLLER, TrackRole.CARRIER, TrackRole.SPRUNG_ROLLER, TrackRole.SPROCKET);
        }
        for (int left = -1; left <= 1; left++) {
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.ORANGE), 5, left, 2);
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.ORANGE), 4, left, 2);
        }
    }

    /** Esteiras de mineracao com um motor e uma caixa cada uma, sem diferencial, por um chao de lama com lajes. */
    static void twinTracks(Yard y) {
        y.cabin();
        for (int back = 0; back <= 6; back++) {
            for (int left = -1; left <= 1; left++) {
                y.put(left == 0 ? "steering_rod" : "heavy_chassis", back, left, 1);
            }
            if (back < 4) { // na frente, a direcao chega as rodas dos dois lados
                y.put(back == 0 ? "steering_rod" : "track_frame", back, -1, 0);
                y.put(back == 0 ? "steering_rod" : "track_frame", back, 1, 0);
            }
        }
        y.put("steering_rod", 0, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.engine(Direction.NORTH, 4, side, 0);
            y.put(state("automatic_gearbox").setValue(BlockStateProperties.FACING, Direction.NORTH), 5, side, 0);
            y.joint(Direction.SOUTH, side < 0 ? Direction.WEST : Direction.EAST, 6, side, 0);
        }
        for (int side : new int[] {-2, 2}) {
            tracked(y, Tire.MINING_TRACK, side, TrackRole.TENSIONER, TrackRole.ROLLER, TrackRole.SPRUNG_ROLLER, TrackRole.CARRIER, TrackRole.SPRUNG_ROLLER, TrackRole.CARRIER, TrackRole.SPROCKET);
        }
        for (int left = -1; left <= 1; left++) {
            for (int back = 4; back <= 6; back++) {
                y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW), back, left, 2);
            }
        }
        for (int ahead = 6; ahead < 140; ahead++) {
            for (int left = -14; left <= 14; left++) {
                y.put(Blocks.MUD.defaultBlockState(), -ahead, left, -1);
                if (ahead > 14 && Math.floorMod(ahead * 7 + left * 5, 9) == 0) {
                    y.put(Blocks.COBBLESTONE_SLAB.defaultBlockState(), -ahead, left, 0);
                }
            }
        }
    }

    /** Carregadeira: duas metades, motor atras, eixo atravessando a articulacao ate as rodas da frente. */
    static void loader(Yard y) {
        y.cabin();
        for (int back = 0; back <= 3; back++) {
            y.put("steering_rod", back, 0, 1);
        }
        for (int back : new int[] {1, 5}) {
            y.put(facing("open_differential", Direction.SOUTH), back, 0, 0);
            for (int side : new int[] {-1, 1}) {
                y.across("shaft", back, side, 0);
                fitted(y, Tire.OFF_ROAD, back, 2 * side, 0);
            }
        }
        y.along("shaft", Direction.Axis.Z, 2, 0, 0);
        y.along("shaft", Direction.Axis.Z, 4, 0, 0);
        y.put(state("articulated_joint").setValue(BlockStateProperties.FACING, Direction.NORTH), 3, 0, 0);
        y.put(state("automatic_gearbox").setValue(BlockStateProperties.FACING, Direction.SOUTH), 6, 0, 0);
        y.engine(Direction.SOUTH, 7, 0, 0);
        for (int side : new int[] {-1, 1}) {
            for (int back : new int[] {0, 1, 2, 5, 6, 7}) {
                y.put("medium_chassis", back, side, 1);
            }
        }
        for (int back = 5; back <= 7; back++) {
            y.put("medium_chassis", back, 0, 1);
            for (int left = -1; left <= 1; left++) {
                y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW), back, left, 2);
            }
        }
        for (int left = -2; left <= 2; left++) {
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW), -1, left, 1);
        }
    }

    /** Guindaste: base giratoria com contrapeso e um braco de duas juntas. */
    static void crane(Yard y) {
        y.cabin();
        for (int back = 0; back <= 6; back++) {
            for (int side : new int[] {-1, 1}) {
                y.put("heavy_chassis", back, side, 1);
                y.put("heavy_chassis", back, side, 0);
            }
            y.put(back < 5 ? "steering_rod" : "heavy_chassis", back, 0, 1);
        }
        for (int back : new int[] {0, 3, 6}) {
            fitted(y, Tire.REINFORCED, back, -2, 0);
            fitted(y, Tire.REINFORCED, back, 2, 0);
        }
        y.engine(Direction.NORTH, 4, 0, 0);
        y.joint(Direction.SOUTH, Direction.UP, 5, 0, 0);
        y.along("shaft", Direction.Axis.Y, 5, 0, 1);
        y.put("steering_rod", 4, 0, 2);
        y.put(state("turntable").setValue(BlockStateProperties.FACING, Direction.UP), 5, 0, 2);
        for (int back = 5; back <= 7; back++) {
            y.put("heavy_chassis", back, 0, 3);
        }
        y.put(Blocks.IRON_BLOCK.defaultBlockState(), 8, 0, 3);
        y.put("heavy_chassis", 5, 0, 4);
        y.put(state("arm_joint").setValue(BlockStateProperties.FACING, Direction.SOUTH), 4, 0, 4);
        for (int back = 3; back >= 1; back--) {
            y.put("vehicle_frame", back, 0, 4);
        }
        y.put(state("arm_joint").setValue(BlockStateProperties.FACING, Direction.SOUTH), 0, 0, 4);
        y.put("vehicle_frame", -1, 0, 4);
        y.put("vehicle_frame", -2, 0, 4);
        y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.RED), -2, 0, 3);
    }

    private static BlockState front(String id, Direction front) {
        return state(id).setValue(BlockStateProperties.FACING, front);
    }

    /** Reservatorio cheio. */
    private static void tank(Yard y, int back, int left, int up) {
        y.put("hydraulic_reservoir", back, left, up);
        BlockPos pos = y.at(back, left, up);
        for (int i = 0; i < 4; i++) {
            y.level().getBlockState(pos).useItemOn(new ItemStack(ModItems.HYDRAULIC_OIL.get()), y.level(), y.player(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
    }

    static void excavator(Yard y) {
        excavator(y, false, true);
    }

    /**
     * Escavadeira: tudo a oleo, inclusive o que anda; tres cacambas na ponta.
     * @param tracks esteiras de aco em vez de rodas, cada uma com um motor a oleo na roda motriz
     * @param mound um monte de terra com pedra embaixo, na frente
     */
    static void excavator(Yard y, boolean tracks, boolean mound) {
        y.cabin();
        for (int back = 0; back <= 6; back++) {
            for (int side : new int[] {-1, 1}) {
                y.put("heavy_chassis", back, side, 1);
                if (back < 6) {
                    y.put("heavy_chassis", back, side, 0);
                }
            }
            if (back < 4) {
                y.put("steering_rod", back, 0, 1);
            }
        }
        y.put("hydraulic_distributor", 4, 0, 1);
        y.put("hydraulic_hose", 5, 0, 1);
        y.put("hydraulic_filter", 6, 0, 1);
        y.engine(Direction.NORTH, 4, 0, 0);
        y.put(front("hydraulic_pump", Direction.SOUTH), 5, 0, 0);
        tank(y, 6, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.put(front("hydraulic_motor", side < 0 ? Direction.WEST : Direction.EAST), 6, side, 0);
            if (tracks) {
                tracked(y, Tire.STEEL_TRACK, 2 * side, TrackRole.TENSIONER, TrackRole.SPRUNG_ROLLER, TrackRole.SPRUNG_ROLLER, TrackRole.CARRIER, TrackRole.SPRUNG_ROLLER, TrackRole.ROLLER, TrackRole.SPROCKET);
                continue;
            }
            for (int back : new int[] {0, 3, 6}) {
                fitted(y, Tire.REINFORCED, back, 2 * side, 0);
            }
        }
        y.put(front("turntable", Direction.UP), 5, 0, 2);
        y.put("hydraulic_hose", 5, 0, 3);
        y.put("hydraulic_hose", 5, 0, 4);
        for (int side : new int[] {-1, 1}) {
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW), 5, side, 3);
            y.put(paint(facing("car_body", Direction.SOUTH), DyeColor.YELLOW), 6, side, 3);
        }
        y.put("heavy_chassis", 6, 0, 3);
        y.put(Blocks.IRON_BLOCK.defaultBlockState(), 7, 0, 3);
        y.put(front("arm_joint", Direction.SOUTH), 4, 0, 4);
        for (int back = 3; back >= 0; back--) {
            y.put("vehicle_frame", back, 0, 4);
        }
        y.put(front("arm_joint", Direction.SOUTH), -1, 0, 4);
        y.put("vehicle_frame", -2, 0, 4);
        y.put("vehicle_frame", -3, 0, 4);
        for (int left = -1; left <= 1; left++) {
            y.put(front("digging_bucket", Direction.SOUTH), -4, left, 4);
        }
        for (int ahead = 4; ahead <= (mound ? 7 : 0); ahead++) {
            for (int left = -2; left <= 2; left++) {
                for (int up = 0; up <= 2; up++) {
                    y.put((up == 0 ? Blocks.STONE : up == 1 ? Blocks.DIRT : Blocks.GRASS_BLOCK).defaultBlockState(), -ahead, left, up);
                }
            }
        }
    }

    /** Caminhao: suspensao, direcao, rodas de tras e a mesa de carga, tudo a oleo. */
    static void tipper(Yard y) {
        y.cabin();
        y.put("hydraulic_steering", 0, 0, 1);
        y.put("steering_rod", 0, 0, 0);
        y.put("hydraulic_distributor", 1, 0, 0);
        for (int side : new int[] {-1, 1}) {
            y.put("steering_rod", 0, side, 0);
            hub(y, SuspensionKind.HYDRAULIC, null, Damper.INDUSTRIAL, Tire.REINFORCED, 0, 2 * side);
            y.put(front("hydraulic_motor", side < 0 ? Direction.WEST : Direction.EAST), 6, side, 0);
            hub(y, SuspensionKind.HYDRAULIC, null, Damper.INDUSTRIAL, Tire.REINFORCED, 6, 2 * side);
            for (int back : new int[] {1, 6}) {
                y.put("hydraulic_hose", back, side, 1);
                y.put("hydraulic_hose", back, 2 * side, 1);
            }
            y.put("hydraulic_hose", 0, 2 * side, 1);
            for (int back = 1; back <= 5; back++) {
                y.put("heavy_chassis", back, side, 0);
                if (back > 1) {
                    y.put("heavy_chassis", back, side, 1);
                }
            }
        }
        for (int back = 1; back <= 6; back++) {
            y.put(back == 5 ? "hydraulic_filter" : "hydraulic_hose", back, 0, 1);
        }
        tank(y, 2, 0, 0);
        tank(y, 3, 0, 0);
        y.put(front("hydraulic_pump", Direction.NORTH), 4, 0, 0);
        y.engine(Direction.NORTH, 5, 0, 0);
        y.put("hydraulic_hose", 6, 0, 0);
        y.put(front("hydraulic_cylinder", Direction.UP), 4, 0, 2);
        for (int back = 3; back <= 5; back++) {
            for (int left = -1; left <= 1; left++) {
                y.put("heavy_chassis", back, left, 3);
                if (left != 0 && back != 4) {
                    y.put(Blocks.IRON_BLOCK.defaultBlockState(), back, left, 4);
                }
            }
        }
    }

    /** Pesado e com freios a disco e de estacionamento nas quatro rodas. */
    static void braked(Yard y) {
        bed(y, 4);
        for (int side : new int[] {-2, 2}) {
            for (int back : new int[] {0, 4}) {
                hub(y, SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.REINFORCED, Tire.REINFORCED, back, side);
                brake(y, Brake.DISC, back, side);
                brake(y, Brake.PARKING, back, side);
            }
        }
        y.put("industrial_battery", 3, 0, 2);
        y.put("industrial_battery", 3, -1, 2);
    }

    /** Suspensao a ar nas quatro rodas e um compressor. */
    static void airbags(Yard y) {
        bed(y, 4);
        for (int side : new int[] {-2, 2}) {
            hub(y, SuspensionKind.AIR, null, Damper.ADJUSTABLE, Tire.ROAD, 0, side);
            hub(y, SuspensionKind.AIR, null, Damper.ADJUSTABLE, Tire.ROAD, 4, side);
        }
        y.put("air_compressor", 2, 0, 2);
    }

    /** Roda com um pneu encaixado. */
    private static void fitted(Yard y, Tire tire, int back, int left, int up) {
        y.put(facing("vehicle_wheel", left < 0 ? Direction.WEST : Direction.EAST).setValue(WheelBlock.TIRE, tire.ordinal()), back, left, up);
    }

    /** Carro de formato livre, de blocos do jogo e cola: dois motores numa engrenagem pequena que gira uma grande. */
    static void jeep(Yard y) {
        y.cabin();
        y.put("steering_rod", 0, 0, 1);
        y.across("large_cogwheel", 4, 0, 0);
        y.across("cogwheel", 3, 0, 1);
        for (int left : new int[] {-1, 1}) {
            y.across("shaft", 4, left, 0);
            y.engine(Direction.EAST, 3, left, 1);
        }
        for (int left = -1; left <= 1; left++) {
            y.put("steering_rod", 0, left, 0);
        }
        for (int left : new int[] {-2, 2}) {
            y.wheel(0, left, 0);
            y.wheel(4, left, 0);
        }
        for (int back = -1; back <= 5; back++) {
            for (int left = -2; left <= 2; left++) {
                boolean gears = left == 0 && (back == 0 || back == 4) || back == 3 && Math.abs(left) < 2;
                if (!gears) {
                    y.put(Blocks.SPRUCE_PLANKS.defaultBlockState(), back, left, 1);
                }
                if (Math.abs(left) == 2 || back == -1 || back == 5) {
                    y.put((back == 2 ? Blocks.GLASS : Blocks.RED_CONCRETE).defaultBlockState(), back, left, 2);
                }
            }
        }
        y.put(Blocks.BARREL.defaultBlockState(), 4, 1, 2);
        y.put(Blocks.HAY_BLOCK.defaultBlockState(), 4, -1, 2);
        y.glue(y.at(-1, -2, 0), y.at(5, 2, 2));
    }

    /** Quatro rodas grandes de mola macia e dois motores pesados; na frente, um degrau, uma escada e lombadas. */
    static void monster(Yard y) {
        y.put(state("cockpit").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 0, 0, 3);
        y.put(state("vehicle_seat").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 1, 0, 3);
        y.put("steering_rod", 0, 0, 2);
        for (int left = -2; left <= 2; left++) {
            y.put("steering_rod", 0, left, 1);
            y.across(left == 0 ? "large_cogwheel" : "shaft", 5, left, 1);
        }
        y.across("cogwheel", 4, 0, 2);
        for (int left : new int[] {-1, 1}) {
            y.put(state("heavy_engine").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 4, left, 2);
            if (y.level().getBlockEntity(y.at(4, left, 2)) instanceof Operable tank) {
                tank.useItem(new ItemStack(Items.COAL_BLOCK, 50), y.player());
            }
            for (int back : new int[] {0, 5}) {
                y.put(state("vehicle_wheel").setValue(BlockStateProperties.HORIZONTAL_FACING, left < 0 ? Direction.WEST : Direction.EAST)
                        .setValue(WheelBlock.TIRE, 2).setValue(WheelBlock.SPRING, 1), back, 3 * left, 1);
            }
            for (int back : new int[] {0, 1, 2, 3, 5, 6}) {
                y.put("vehicle_frame", back, left, 2);
            }
            for (int back = 2; back <= 6; back++) {
                y.put(Blocks.YELLOW_CONCRETE.defaultBlockState(), back, left, 3);
            }
        }
        for (int back = 1; back <= 3; back++) {
            y.put("vehicle_frame", back, 0, 2);
        }
        for (int back = 3; back <= 6; back++) {
            y.put(Blocks.BLACK_CONCRETE.defaultBlockState(), back, 0, 3);
        }
        y.glue(y.at(0, -1, 2), y.at(6, 1, 3));
        for (int left = -5; left <= 5; left++) {
            for (int ahead = 14; ahead <= 60; ahead++) {
                int high = ahead <= 18 ? 1 : ahead < 26 ? 0 : ahead <= 30 ? 1 : ahead <= 36 ? 2 : 0;
                for (int up = 0; up < high; up++) {
                    y.put(Blocks.STONE_BRICKS.defaultBlockState(), -ahead, left, up);
                }
                if (ahead > 42 && ahead % 6 == 0) {
                    y.put(Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), -ahead, left, 0);
                }
            }
        }
    }

    /**
     * Helicoptero de rotor de verdade: cubo com 4 pas de aco em cima e rotor de cauda de 2 pas de madeira na ponta de um
     * eixo comprido, ligado ao mesmo motor. Com {@code tail} falso, o mesmo sem rotor de cauda: gira no lugar.
     */
    static void rotorcraft(Yard y, boolean tail) {
        y.cabin();
        for (int back = 0; back < 4; back++) {
            y.put("vehicle_frame", back, 0, 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.put("vehicle_frame", 0, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 3, left, 0);
            y.put("vehicle_frame", 3, left, 1);
        }
        y.engine(3, 2);
        y.joint(Direction.NORTH, Direction.UP, 2, 0, 2);
        y.along("shaft", Direction.Axis.Y, 2, 0, 3);
        y.hub(Direction.UP, 4, 1, 2, 0, 4);
        if (tail) {
            for (int back = 4; back <= 8; back++) {
                y.along("shaft", Direction.Axis.Z, back, 0, 2);
            }
            y.joint(Direction.SOUTH, Direction.WEST, 9, 0, 2);
            y.hub(Direction.WEST, 2, 0, 9, -1, 2);
            y.put(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), -1, 0, 1); // contrapeso no nariz
        }
    }

    /** Helicoptero de carga com dois rotores gigantes no mesmo eixo, um girando ao contrario do outro, e um motor naval de 1,5 MW. */
    static void heavyLift(Yard y) {
        y.cabin();
        for (int back = 0; back < 4; back++) {
            y.put("vehicle_frame", back, 0, 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.put("vehicle_frame", 0, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 3, left, 0);
            y.put("vehicle_frame", 3, left, 1);
        }
        y.put(facing("marine_engine", Direction.NORTH), 3, 0, 2);
        y.put(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), -1, 0, 1); // contrapeso no nariz: o motor fica atras do rotor
        if (y.level().getBlockEntity(y.at(3, 0, 2)) instanceof Operable tank) {
            tank.useItem(new ItemStack(Items.COAL, 64), y.player());
        }
        y.joint(Direction.NORTH, Direction.UP, 2, 0, 2);
        y.along("shaft", Direction.Axis.Y, 2, 0, 3);
        int giant = com.mechanica.structures.vehicle.RotorSpec.Blade.GIANT.ordinal();
        y.hub(Direction.UP, 3, giant, 2, 0, 4);
        y.put(state("rotor_hub").setValue(BlockStateProperties.FACING, Direction.UP).setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADES, 3)
                .setValue(com.mechanica.structures.minecraft.RotorHubBlock.BLADE, giant).setValue(com.mechanica.structures.minecraft.RotorHubBlock.REVERSED, true), 2, 0, 5);
    }

    static void helicopter(Yard y) {
        y.cabin();
        for (int back = 0; back < 4; back++) {
            y.put("vehicle_frame", back, 0, 1);
        }
        for (int left : new int[] {-1, 1}) {
            y.put("vehicle_frame", 0, left, 0);
            y.put("vehicle_frame", 0, left, 1);
            y.put("vehicle_frame", 3, left, 0);
            y.put("vehicle_frame", 3, left, 1);
        }
        y.engine(3, 2);
        y.joint(Direction.NORTH, Direction.UP, 2, 0, 2);
        y.along("shaft", Direction.Axis.Y, 2, 0, 3);
        y.propeller(Direction.UP, 2, 2, 0, 4);
        y.propeller(Direction.UP, 2, 2, 0, 5);
    }

    static void airplane(Yard y) {
        y.cabin();
        for (int back = 0; back < 8; back++) { // a espinha do aviao leva os comandos do painel ate a cauda
            y.put("steering_rod", back, 0, 1);
        }
        for (int i = 1; i <= 3; i++) {
            y.put("steering_rod", 3, i, 1);
            y.put("steering_rod", 3, -i, 1);
        }
        y.engine(-1, 1);
        y.propeller(Direction.SOUTH, 1, -2, 0, 1);
        for (int side : new int[] {-1, 1}) {
            for (int i = 1; i <= 5; i++) {
                y.foil("wing", false, 1, side * i, 1);
                y.foil("wing", false, 2, side * i, 1);
                if (i >= 4) {
                    y.foil("control_surface", false, 3, side * i, 1);
                }
            }
            y.foil("control_surface", false, 7, side, 1);
            y.foil("control_surface", false, 7, 2 * side, 1);
            y.wheel(1, side, 0);
        }
        y.foil("control_surface", true, 7, 0, 2);
        y.foil("control_surface", true, 7, 0, 3);
        y.wheel(6, 0, 0);
    }

    /** Bimotor de quatro lugares do manual, com um pack de carvao em cada motor. O painel fica em (1, 0, 3). */
    static void twin(Yard y) {
        for (int back = 0; back <= 12; back++) {
            for (int left = -1; left <= 1; left++) {
                for (int up = 2; up <= (back == 0 ? 3 : back == 1 ? 4 : 5); up++) {
                    if (left == 0 && up == 2) {
                        y.put("steering_rod", back, left, up);
                    } else if (back == 0 && up == 3 || back == 1 && up == 4) {
                        y.put(paint(facing(back == 0 ? "car_slope" : "windshield", Direction.SOUTH), DyeColor.WHITE), back, left, up);
                    } else if (left != 0 || up == 5 || back == 12) {
                        boolean window = left != 0 && up == 4 && (back == 3 || back == 5 || back == 7);
                        y.put(paint(facing(window ? "hull_window" : "car_body", Direction.SOUTH), up == 3 ? DyeColor.RED : DyeColor.WHITE), back, left, up);
                    }
                }
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 1, 0, 3);
        for (int back = 2; back <= 8; back += 2) {
            y.put(facing("vehicle_seat", Direction.SOUTH), back, 0, 3);
        }
        for (int back = 13; back <= 15; back++) {
            y.put("steering_rod", back, 0, 2);
        }
        for (int side : new int[] {-1, 1}) {
            y.put("steering_rod", 8, side, 2);
            for (int i = 2; i <= 9; i++) {
                for (int back = 5; back <= 7; back++) {
                    y.foil("wing", false, back, side * i, 2);
                }
                y.foil("control_surface", false, 8, side * i, 2);
            }
            for (int i = 1; i <= 3; i++) {
                y.foil("wing", false, 14, side * i, 2);
                y.foil("control_surface", false, 15, side * i, 2);
            }
            y.engine(Direction.NORTH, 5, 5 * side, 3);
            y.propeller(Direction.SOUTH, 1, 4, 5 * side, 3);
            y.put(facing("landing_gear", side < 0 ? Direction.WEST : Direction.EAST), 7, 3 * side, 1);
        }
        for (int up = 3; up <= 5; up++) {
            y.foil("wing", true, 14, 0, up);
            y.foil("control_surface", true, 15, 0, up);
        }
        y.put(facing("landing_gear", Direction.EAST), 1, 0, 1);
    }

    /**
     * O bimotor com outro desenho: asa enflechada com diedro (as pontas recuam e sobem) e cauda em V. Com {@code heavy},
     * o mesmo aviao de cauda reta com dois blocos de carvao na cauda, que passa o peso para tras da asa.
     */
    static void shapedTwin(Yard y, boolean heavy) {
        for (int back = 0; back <= 12; back++) {
            for (int left = -1; left <= 1; left++) {
                for (int up = 2; up <= (back == 0 ? 3 : back == 1 ? 4 : 5); up++) {
                    if (left == 0 && up == 2) {
                        y.put("steering_rod", back, left, up);
                    } else if (back == 0 && up == 3 || back == 1 && up == 4) {
                        y.put(paint(facing(back == 0 ? "car_slope" : "windshield", Direction.SOUTH), DyeColor.WHITE), back, left, up);
                    } else if (left != 0 || up == 5 || back == 12) {
                        y.put(paint(facing("car_body", Direction.SOUTH), up == 3 ? (heavy ? DyeColor.BLACK : DyeColor.BLUE) : DyeColor.WHITE), back, left, up);
                    }
                }
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 1, 0, 3);
        for (int back = 2; back <= 8; back += 2) {
            y.put(facing("vehicle_seat", Direction.SOUTH), back, 0, 3);
        }
        for (int back = 13; back <= 15; back++) {
            y.put("steering_rod", back, 0, 2);
        }
        if (heavy) {
            for (int back = 10; back <= 11; back++) { // dois blocos de carvao: 2,6 toneladas
                y.put(net.minecraft.world.level.block.Blocks.COAL_BLOCK.defaultBlockState(), back, 0, 3);
            }
        }
        for (int side : new int[] {-1, 1}) {
            y.put("steering_rod", 8, side, 2);
            int dihedral = heavy ? 0 : side > 0 ? 1 : 3;
            for (int i = 2; i <= 9; i++) {
                int sweep = heavy ? 0 : (i - 2) / 3; // a ponta recua um bloco a cada tres
                for (int back = 5; back <= 7; back++) {
                    y.foil("wing", dihedral, back + sweep, side * i, 2);
                }
                if (sweep == 0) {
                    y.foil("control_surface", dihedral, 8, side * i, 2);
                } else {
                    y.foil("wing", dihedral, 8 + sweep, side * i, 2);
                }
            }
            for (int i = 1; i <= 3; i++) {
                int v = heavy ? 0 : side > 0 ? 2 : 4;
                y.foil("wing", v, 14, side * i, 2);
                y.foil("control_surface", v, 15, side * i, 2);
            }
            y.engine(Direction.NORTH, 5, 5 * side, 3);
            y.propeller(Direction.SOUTH, 1, 4, 5 * side, 3);
            y.put(facing("landing_gear", side < 0 ? Direction.WEST : Direction.EAST), 9, 3 * side, 1); // atras do peso, que a asa enflechada puxa para tras
        }
        if (heavy) {
            for (int up = 3; up <= 5; up++) {
                y.foil("wing", true, 14, 0, up);
                y.foil("control_surface", true, 15, 0, up);
            }
        }
        y.put(facing("landing_gear", Direction.EAST), 1, 0, 1);
    }

    /** Jato do manual, com os motores e o tanque cheios. O painel fica em (1, 0, 3). */
    static void jet(Yard y) {
        for (int back = 0; back <= 12; back++) {
            for (int left = -1; left <= 1; left++) {
                for (int up = 2; up <= Math.min(back == 12 ? 4 : 5, back + 3); up++) {
                    if (left == 0 && up == 2) {
                        y.put("steering_rod", back, left, up);
                    } else if (up == back + 3) {
                        y.put(paint(facing(back == 1 ? "windshield" : "car_slope", Direction.SOUTH), DyeColor.WHITE), back, left, up);
                    } else if (back == 11 && up == 5 || back == 12 && up == 4) {
                        y.put(paint(facing("car_slope", Direction.NORTH), DyeColor.WHITE), back, left, up);
                    } else if (left != 0 || up == 5 || back == 12) {
                        boolean window = left != 0 && up == 4 && (back == 3 || back == 5 || back == 7);
                        y.put(paint(facing(window ? "hull_window" : "car_body", Direction.SOUTH), up == 3 ? DyeColor.BLUE : DyeColor.WHITE), back, left, up);
                    }
                }
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 1, 0, 3);
        for (int back = 2; back <= 8; back += 2) {
            y.put(facing("vehicle_seat", Direction.SOUTH), back, 0, 3);
        }
        for (int back = 13; back <= 15; back++) {
            y.put("steering_rod", back, 0, 2);
        }
        for (int side : new int[] {-1, 1}) {
            y.put("steering_rod", 10, side, 2);
            for (int i = 2; i <= 9; i++) {
                for (int back = 6 + i / 3; back <= 9; back++) {
                    y.foil("wing", false, back, side * i, 2);
                }
                y.foil("control_surface", false, 10, side * i, 2);
            }
            for (int i = 1; i <= 4; i++) {
                y.foil("wing", false, 14, side * i, 2);
                y.foil("control_surface", false, 15, side * i, 2);
            }
            jetEngine(y, "jet_engine_block", 11, 2 * side, 4);
            y.put(facing("landing_gear", side < 0 ? Direction.WEST : Direction.EAST), 9, 3 * side, 1);
        }
        for (int up = 3; up <= 5; up++) {
            y.foil("wing", true, 14, 0, up);
            y.foil("control_surface", true, 15, 0, up);
        }
        y.put(facing("landing_gear", Direction.EAST), 1, 0, 1);
        y.put("fuel_tank", 5, 0, 3);
        coal(y, 5, 0, 3);
    }

    /** Cargueiro: fuselagem de 5 x 5 x 30, asa alta de 37 blocos, quatro turbofans e dois armazens cheios de pedra. O painel fica em (3, 0, 4). */
    static void freighter(Yard y) {
        for (int back = 0; back < 30; back++) {
            int top = 2 + Math.min(4, back + 1);
            for (int left = -2; left <= 2; left++) {
                for (int up = 2; up <= top; up++) {
                    if (Math.abs(left) != 2 && up != 2 && up != top && back != 29) {
                        continue;
                    }
                    if (left == 0 && up == top && back >= 3) {
                        y.put("steering_rod", back, left, up);
                    } else if (up == top && back <= 3) {
                        y.put(paint(facing(back == 2 ? "windshield" : "car_slope", Direction.SOUTH), DyeColor.WHITE), back, left, up);
                    } else {
                        y.put(paint(facing("car_body", Direction.SOUTH), up == 2 ? DyeColor.GRAY : up == 4 ? DyeColor.ORANGE : DyeColor.WHITE), back, left, up);
                    }
                }
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 3, 0, 4);
        y.put("steering_rod", 3, 0, 5);
        y.put(facing("vehicle_seat", Direction.SOUTH), 4, 0, 4);
        for (int side : new int[] {-1, 1}) {
            y.put(facing("storage_bin", Direction.NORTH), 12, side, 3);
            fill(y, new ItemStack(Items.COBBLESTONE, 64), 12, side, 3);
        }
        for (int side : new int[] {-1, 1}) {
            y.put("steering_rod", 17, side, 6);
            y.put("steering_rod", 17, 2 * side, 6);
            for (int i = 3; i <= 18; i++) {
                for (int back = 12 + i / 6; back <= 16; back++) {
                    y.foil("wing", false, back, side * i, 6);
                }
                y.foil("control_surface", false, 17, side * i, 6);
            }
            for (int i : new int[] {6, 11}) {
                y.put("vehicle_frame", 13 + i / 6, side * i, 5);
                jetEngine(y, "turbofan_engine_block", 13 + i / 6, side * i, 4);
            }
            for (int back : new int[] {15, 17}) {
                y.put(facing("landing_gear", side < 0 ? Direction.WEST : Direction.EAST), back, 2 * side, 1);
            }
            for (int i = 1; i <= 7; i++) {
                y.foil("wing", false, 31, side * i, 6);
                y.foil("control_surface", false, 32, side * i, 6);
                y.foil("control_surface", false, 33, side * i, 6);
            }
        }
        for (int back = 30; back <= 33; back++) {
            y.put("steering_rod", back, 0, 6);
        }
        for (int up = 7; up <= 11; up++) {
            for (int back = 30; back <= 32; back++) {
                y.foil("wing", true, back, 0, up);
            }
            y.foil("control_surface", true, 33, 0, up);
        }
        y.put(facing("landing_gear", Direction.EAST), 2, 0, 1);
    }

    /** Nave do manual, com o reator cheio. O painel fica em (2, 0, 3). @param target destino do computador de navegacao */
    static void craft(Yard y, BlockPos target) {
        Lesson lesson = ManualGameTests.lesson("craft");
        lesson.scene(lesson.steps().size() - 1).forEach((p, state) -> y.put(state, -p.getZ(), p.getX(), p.getY()));
        y.put(state("plasma_reactor"), 5, 0, 3);
        blaze(y, 5, 0, 3);
        battery(y, "crystal_battery", 1.0e8, Direction.DOWN, 6, 0, 3);
        ItemStack compass = new ItemStack(Items.COMPASS);
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(y.level().dimension(), target)), false));
        if (y.level().getBlockEntity(y.at(1, 0, 3)) instanceof Operable navigator) {
            navigator.useItem(compass, y.player());
        }
    }

    /** Nave cargueira de 13 x 7 x 41: doze propulsores grandes, seis reatores, seis baterias e 15 armazens de pedra. O painel fica em (2, 0, 1). */
    static void freightCraft(Yard y) {
        for (int back = 0; back < 40; back++) {
            for (int left = -4; left <= 4; left++) {
                for (int up = 0; up <= 5; up++) {
                    if (Math.abs(left) != 4 && up != 0 && up != 5 && back != 0 && back != 39) {
                        continue;
                    }
                    boolean glass = back == 0 && up >= 1 && up <= 3 && Math.abs(left) < 4;
                    boolean edge = up == 5 && (back == 0 || back == 39);
                    y.put(paint(facing(glass ? "windshield" : edge ? "car_slope" : "car_body", edge && back == 39 ? Direction.NORTH : Direction.SOUTH), up == 0 ? DyeColor.BLACK : up == 3 ? DyeColor.ORANGE : DyeColor.LIGHT_GRAY), back, left, up);
                }
            }
        }
        y.put(facing("cockpit", Direction.NORTH), 2, 0, 1);
        y.put(facing("vehicle_seat", Direction.SOUTH), 3, 0, 1);
        for (int back = 4; back <= 38; back++) {
            y.put("electric_cable", back, 0, 1);
        }
        for (int i = 16; i <= 21; i++) {
            y.put("gyroscope", i, 0, 2);
            y.put("plasma_reactor", i, 1, 1);
            blaze(y, i, 1, 1);
            battery(y, "crystal_battery", 3.0e8, Direction.EAST, i, -1, 1);
        }
        for (int i = 0; i < 14; i++) {
            int back = 10 + 2 * (i / 2) + (i > 3 ? 1 : 0);
            y.put(facing("storage_bin", Direction.NORTH), back, i % 2 == 0 ? -2 : 2, 1);
            fill(y, new ItemStack(Items.COBBLESTONE, 64), back, i % 2 == 0 ? -2 : 2, 1);
        }
        for (int side : new int[] {-1, 1}) {
            for (int back : new int[] {4, 14, 24, 34}) {
                for (int i = 1; i <= 5; i++) {
                    y.put("electric_cable", back, i * side, 1);
                }
                y.put("vehicle_frame", back, 5 * side, 2);
                y.put("vehicle_frame", back, 6 * side, 2);
                y.put(state("large_plasma_thruster").setValue(BlockStateProperties.FACING, Direction.UP), back, 6 * side, 1);
            }
            for (int i = 1; i <= 3; i++) {
                y.put("electric_cable", 38, i * side, 1);
            }
            for (int up = 2; up <= 5; up++) {
                y.put("electric_cable", 38, 3 * side, up);
            }
            for (int up : new int[] {2, 5}) {
                y.put("electric_cable", 39, 3 * side, up);
                y.put(state("large_plasma_thruster").setValue(BlockStateProperties.FACING, Direction.SOUTH), 40, 3 * side, up);
            }
            y.put("vehicle_frame", 40, 3 * side, 3);
            y.put("vehicle_frame", 40, 3 * side, 4);
        }
    }

    private static void blaze(Yard y, int back, int left, int up) {
        if (y.level().getBlockEntity(y.at(back, left, up)) instanceof Operable reactor) {
            for (int i = 0; i < 4; i++) {
                reactor.useItem(new ItemStack(Items.BLAZE_POWDER, 64), y.player());
            }
        }
    }

    private static void jetEngine(Yard y, String id, int back, int left, int up) {
        assembled(y, id, Direction.SOUTH, back, left, up);
        coal(y, back, left, up);
    }

    /** Enche de carvao. */
    private static void coal(Yard y, int back, int left, int up) {
        if (y.level().getBlockEntity(y.at(back, left, up)) instanceof Operable tank) {
            for (int i = 0; i < 5; i++) {
                tank.useItem(new ItemStack(Items.COAL_BLOCK, 64), y.player());
            }
        }
    }

    static void airship(Yard y) {
        y.cabin();
        y.put("vehicle_frame", 0, 0, 1);
        y.put("vehicle_frame", 1, 0, 1);
        y.put("vehicle_frame", 2, 0, 2);
        // um motor atravessado gira as duas dos lados e, por um par de engrenagens, a de baixo
        y.engine(Direction.EAST, 3, 0, 1);
        y.across("cogwheel", 3, 1, 1);
        y.across("cogwheel", 2, 1, 1);
        y.across("shaft", 3, -1, 1);
        y.joint(Direction.EAST, Direction.DOWN, 2, 0, 1);
        y.propeller(Direction.UP, 0, 2, 0, 0);
        for (int left : new int[] {-2, 2}) {
            y.joint(left < 0 ? Direction.EAST : Direction.WEST, Direction.SOUTH, 3, left, 1);
            y.propeller(Direction.SOUTH, 0, 2, left, 1);
        }
        for (int left = -4; left <= 4; left++) {
            for (int up = 3; up <= 11; up++) {
                for (int back = -6; back <= 9; back++) {
                    if (Math.abs(left) == 4 || up == 3 || up == 11 || back == -6 || back == 9) {
                        y.put("envelope", back, left, up);
                    }
                }
            }
        }
        if (y.level().getBlockEntity(y.at(0, 0, 2)) instanceof Operable cockpit) {
            cockpit.useItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "hydrogen_cylinder")), 16), y.player());
        }
    }

    /** Um chassi pronto, construido pela oficina atras dele. @param cells quantos blocos de comprimento @param ahead fileiras a frente do painel */
    private static void base(Yard y, String name, int cells, int ahead) {
        BlockPos shop = Repair.place(y.level(), new BlockPos(y.x(), GROUND, y.z() + ahead - cells - 1));
        WorkshopView all = Workshop.ask(y.level(), shop, y.player(), new WorkshopNetwork.Request(shop, WorkshopNetwork.Action.SHOW, WorkshopNetwork.NONE, BlockPos.ZERO, 0, ""));
        UUID id = all.projects().stream().filter(e -> e.name().equals("chassis.mechanica." + name)).findFirst().orElseThrow().id();
        WorkshopView made = Workshop.ask(y.level(), shop, y.player(), new WorkshopNetwork.Request(shop, WorkshopNetwork.Action.BUILD, id, BlockPos.ZERO, 0, ""));
        LogUtils.getLogger().info("[vitrine] base {}: {} / {}", name, made.message().getString(), made.sheet().orElse(null));
    }

    /** O chassi, so com um motor na vaga. */
    static void bare(Yard y, String name) {
        switch (name) {
            case "car" -> base(y, name, 5, 0);
            case "truck" -> base(y, name, 12, 0);
            case "tractor" -> base(y, name, 6, 0);
            case "compact" -> base(y, name, 3, 1);
            default -> base(y, name, 9, 0);
        }
        if (name.equals("compact")) {
            y.engine(Direction.WEST, -1, -1, 1);
        } else {
            y.engine(Direction.NORTH, name.equals("car") || name.equals("tractor") ? 1 : 2, 0, 1);
        }
    }

    /** O chassi de caminhao com cabine, luzes, escapamento e carroceria. */
    static void dressed(Yard y) {
        bare(y, "truck");
        DyeColor blue = DyeColor.BLUE;
        for (int l = -1; l <= 1; l++) {
            y.put(trim("bumper", Direction.SOUTH, blue, TrimBlock.Finish.STEEL), -1, l, 1);
            y.put(paint(facing("windshield", Direction.SOUTH), blue), -1, l, 3);
            for (int b = 0; b <= 1; b++) {
                y.put(paint(facing("car_body", Direction.SOUTH), blue), b, l, 4);
            }
            for (int up = 2; up <= 3; up++) {
                y.put(paint(facing("car_body", Direction.SOUTH), blue), 2, l, up);
            }
        }
        y.put(trim("grille", Direction.SOUTH, blue, TrimBlock.Finish.STEEL), -1, 0, 2);
        for (int side : new int[] {-1, 1}) {
            Direction out = side < 0 ? Direction.WEST : Direction.EAST;
            y.put(facing("headlight", Direction.SOUTH), -1, side, 2);
            y.put(trim("dashboard", Direction.NORTH, DyeColor.GRAY, TrimBlock.Finish.PAINT), 0, side, 2);
            y.put(trim("fender", out, blue, TrimBlock.Finish.PAINT), 0, 2 * side, 2);
            y.put(paint(facing("car_body", Direction.SOUTH), blue), 1, 2 * side, 2);
            y.put(trim("cab_door", out, blue, TrimBlock.Finish.PAINT), 0, 2 * side, 3);
            y.put(trim("cab_door", out, blue, TrimBlock.Finish.PAINT), 1, 2 * side, 3);
            for (int b = 0; b <= 1; b++) { // o teto se apoia nas portas
                y.put(paint(facing("car_body", Direction.SOUTH), blue), b, 2 * side, 4);
            }
            for (int up = 2; up <= 4; up++) {
                y.put(state("exhaust_stack").setValue(BlockStateProperties.FACING, Direction.UP), 3, side, up);
            }
            y.put(trim("side_ladder", out, blue, TrimBlock.Finish.STEEL), 5, 2 * side, 1);
            for (int b = 8; b <= 10; b++) {
                y.put(trim("fender", out, blue, TrimBlock.Finish.PAINT), b, 2 * side, 2);
            }
            y.put(facing("tail_light", Direction.NORTH), 12, side, 1);
        }
        y.put(trim("bumper", Direction.NORTH, blue, TrimBlock.Finish.STEEL), 12, 0, 1);
        for (int l = -1; l <= 1; l++) {
            y.put(trim("roof_rack", Direction.SOUTH, blue, TrimBlock.Finish.STEEL), 0, l, 5);
            y.put(trim("roll_bar", Direction.SOUTH, blue, TrimBlock.Finish.STEEL), 5, l, 3);
            for (int b = 5; b <= 11; b++) {
                if (l != 0) {
                    y.put(trim("body_bracket", Direction.SOUTH, DyeColor.GRAY, TrimBlock.Finish.STEEL), b, l, 2);
                }
                if (b > 5) {
                    y.put(trim("roof_rack", Direction.SOUTH, blue, TrimBlock.Finish.WOOD), b, l, 3);
                }
            }
        }
    }

    private static BlockState trim(String id, Direction front, DyeColor color, TrimBlock.Finish finish) {
        return paint(facing(id, front), color).setValue(TrimBlock.FINISH, finish);
    }

    static void belt(ServerLevel level, ServerPlayer player, BlockPos a, BlockPos b, String item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), item.endsWith("bucket") ? 1 : 16));
        for (BlockPos p : List.of(a, b)) {
            level.getBlockState(p).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
