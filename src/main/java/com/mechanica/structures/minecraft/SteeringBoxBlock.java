package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Caixa de direcao: no caminho entre o painel e as rodas, faz o volante fechar mais a curva. As barras chegam por qualquer lado. */
public final class SteeringBoxBlock extends Block implements VehiclePart {
    public SteeringBoxBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.STEERING_BOX);
    }

    @Override
    public double massKg(BlockState state) {
        return 35.0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.drive.steering_box").withStyle(ChatFormatting.GRAY));
    }
}
