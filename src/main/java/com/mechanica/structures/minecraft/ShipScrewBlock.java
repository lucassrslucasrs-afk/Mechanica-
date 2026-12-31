package com.mechanica.structures.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Helice de navio: sete blocos de diametro e ate 12 MW, para os motores montados grandes. Tamanho fixo; clicar so mostra o
 * que ela aguenta. Precisa de agua em volta do disco inteiro para empurrar tudo.
 */
public final class ShipScrewBlock extends ScrewBlock {
    public static final MapCodec<ShipScrewBlock> CODEC = simpleCodec(ShipScrewBlock::new);

    public ShipScrewBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ShipScrewBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.propeller", size(state).diameter(), Math.round(size(state).maxWatts() / 1000.0)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
