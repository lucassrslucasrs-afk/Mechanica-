package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Eixo de direcao: leva os comandos em linha reta e so liga pelas pontas, entao passa ao lado de outras linhas sem se misturar. */
public final class SteeringShaftBlock extends RotatedPillarBlock implements VehiclePart {
    public static final MapCodec<SteeringShaftBlock> CODEC = simpleCodec(SteeringShaftBlock::new);
    private static final VoxelShape X = Block.box(0, 5, 5, 16, 11, 11);
    private static final VoxelShape Y = Block.box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape Z = Block.box(5, 5, 0, 11, 11, 16);

    public SteeringShaftBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<SteeringShaftBlock> codec() {
        return CODEC;
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.steeringShaft(LevelStructureView.toFace(Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE)));
    }

    @Override
    public double massKg(BlockState state) {
        return 10.0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.drive.steering_shaft").withStyle(ChatFormatting.GRAY));
    }
}
