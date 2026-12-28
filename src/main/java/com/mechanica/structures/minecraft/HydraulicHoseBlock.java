package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.vehicle.HydraulicSpec;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.VehicleBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Mangueira: leva o oleo de um bloco ao outro. As conexoes aparecem sozinhas em cada ponta. */
public final class HydraulicHoseBlock extends ConnectedPipeBlock implements VehiclePart {
    private static final double RADIUS = 2.0;

    public HydraulicHoseBlock(BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof HydraulicHoseBlock || neighbor.getBlock() instanceof JointBlock || neighbor.getBlock() instanceof SuspensionBlock s && s.kind() == SuspensionKind.HYDRAULIC
                || neighbor.getBlock() instanceof HydraulicBlock b && !(b.part().turns() && neighbor.getValue(HydraulicBlock.FACING) == side.getOpposite()); // ali fica o eixo
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.hydraulic(new HydraulicSpec(HydraulicPart.HOSE));
    }

    @Override
    public double massKg(BlockState state) {
        return HydraulicPart.HOSE.massKg();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(HydraulicPart.HOSE.key()).withStyle(ChatFormatting.GRAY));
    }
}
