package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.vehicle.HydraulicSpec;
import com.mechanica.structures.vehicle.Hydraulics;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Pecas de um circuito de oleo num veiculo, menos a mangueira. O reservatorio guarda o oleo e a sujeira dele. */
public final class HydraulicBlock extends Block implements VehiclePart, EntityBlock {
    /** Na bomba e no motor, para a ponta de eixo. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** So da valvula: quartos de volta aberta. */
    public static final IntegerProperty OPEN = IntegerProperty.create("open", 1, 4);
    /** Oleo de uma lata (L). */
    static final double CAN = 25.0;
    /** Mais sujo que isto, o oleo que sai se perde. */
    private static final double CLEAN = 0.05;

    private final HydraulicPart part;

    public HydraulicBlock(HydraulicPart part, BlockBehaviour.Properties properties) {
        super(properties);
        this.part = part;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, 4));
    }

    public HydraulicPart part() {
        return part;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    /** A ponta de eixo se vira para onde foi clicada, que e onde costuma estar o motor ou a roda. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, part.turns() ? context.getClickedFace().getOpposite() : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return vehicleBlock(state, null);
    }

    /** @param data dados do bloco, ou nulo */
    VehicleBlock vehicleBlock(BlockState state, CompoundTag data) {
        boolean tank = part == HydraulicPart.RESERVOIR;
        return VehicleBlock.hydraulic(new HydraulicSpec(part, part == HydraulicPart.VALVE ? state.getValue(OPEN) / 4.0 : 1.0,
                tank ? HydraulicSpec.CAPACITY * VehiclePartBlockEntity.read(data, VehiclePartBlockEntity.OIL) : 0.0, tank ? VehiclePartBlockEntity.read(data, VehiclePartBlockEntity.DIRT) : 0.0));
    }

    @Override
    public double massKg(BlockState state) {
        return part.massKg();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return part == HydraulicPart.RESERVOIR || part.turns() ? new VehiclePartBlockEntity(pos, state) : null;
    }

    /** Litros que cabem de uma lata que esta na mao, ou NaN se ela nao serve. Gasta a lata. */
    static double pour(double liters, ItemStack stack, Player player) {
        if (!stack.is(ModItems.HYDRAULIC_OIL.get()) || liters >= HydraulicSpec.CAPACITY - 1.0) {
            return Double.NaN;
        }
        stack.consume(1, player);
        return Math.min(CAN, HydraulicSpec.CAPACITY - liters);
    }

    static Component level(double liters, double dirt) {
        return Component.translatable("vehicle.mechanica.oil.level", Math.round(liters), Math.round(100.0 * dirt));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (part != HydraulicPart.RESERVOIR || !stack.is(ModItems.HYDRAULIC_OIL.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.getBlockEntity(pos) instanceof VehiclePartBlockEntity tank && !level.isClientSide) {
            double liters = HydraulicSpec.CAPACITY * tank.oil();
            double added = pour(liters, stack, player);
            if (!Double.isNaN(added)) {
                tank.setOil((liters + added) / HydraulicSpec.CAPACITY, tank.dirt() * liters / (liters + added));
                Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.7F);
            }
            player.displayClientMessage(level(HydraulicSpec.CAPACITY * tank.oil(), tank.dirt()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (part == HydraulicPart.VALVE) {
            if (!level.isClientSide) {
                BlockState now = state.cycle(OPEN);
                level.setBlock(pos, now, Block.UPDATE_ALL);
                Effects.play(level, pos, ModSounds.ADJUST, 0.5F, 0.8F + 0.1F * now.getValue(OPEN));
                player.displayClientMessage(Component.translatable("vehicle.mechanica.oil.open", 25 * now.getValue(OPEN)), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (part != HydraulicPart.RESERVOIR || !(level.getBlockEntity(pos) instanceof VehiclePartBlockEntity tank)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (player.isShiftKeyDown() && tank.oil() > 0.0) {
                int cans = tank.dirt() > CLEAN ? 0 : (int) (HydraulicSpec.CAPACITY * tank.oil() / CAN + 1.0e-6);
                if (cans > 0) {
                    player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.HYDRAULIC_OIL.get(), cans));
                }
                tank.setOil(0.0, 0.0);
                Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.5F);
            }
            player.displayClientMessage(level(HydraulicSpec.CAPACITY * tank.oil(), tank.dirt()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(part.key()).withStyle(ChatFormatting.GRAY));
        if (part == HydraulicPart.PUMP) {
            lines.add(Component.translatable("vehicle.mechanica.oil.flow", Math.round(Hydraulics.PUMP_FLOW), Math.round(Hydraulics.BAR)).withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
