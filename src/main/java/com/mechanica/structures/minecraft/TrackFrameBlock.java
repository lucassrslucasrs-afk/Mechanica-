package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Estrutura de sustentacao de esteira: vai do lado de dentro das rodas dela, e cada uma encostada aguenta um quarto a mais. */
public final class TrackFrameBlock extends Block implements VehiclePart {
    private static final VoxelShape SHAPE = Block.box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0);

    public TrackFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.TRACK_FRAME);
    }

    /** Aberta embaixo: passa por cima de uma laje entre as esteiras. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public double massKg(BlockState state) {
        return 90.0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.track.frame").withStyle(ChatFormatting.GRAY));
    }
}
