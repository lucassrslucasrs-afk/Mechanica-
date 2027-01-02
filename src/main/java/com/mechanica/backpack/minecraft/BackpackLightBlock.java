package com.mechanica.backpack.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A luz da lanterna: bloco invisivel e sem colisao que acompanha a cabeca do jogador (o jogo so ilumina a partir de blocos).
 * Se ninguem com a lanterna acesa estiver nele, ele se apaga sozinho no proximo segundo, entao nao sobra luz solta nem depois
 * de sair do jogo ou de uma queda do servidor.
 */
public final class BackpackLightBlock extends Block {
    public static final MapCodec<BackpackLightBlock> CODEC = simpleCodec(BackpackLightBlock::new);
    public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;

    public BackpackLightBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 12));
    }

    @Override
    protected MapCodec<BackpackLightBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (BackpackPower.claimed(level, pos)) {
            level.scheduleTick(pos, this, 20);
        } else {
            level.removeBlock(pos, false);
        }
    }
}
