package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Nucleo de fisica: um clique ou um sinal de redstone solta no mundo, como um corpo so, tudo que esta colado nele. Outro clique
 * devolve os blocos.
 */
public final class PhysicsCoreBlock extends OperableBlock implements FixedMass {
    public static final MapCodec<PhysicsCoreBlock> CODEC = simpleCodec(PhysicsCoreBlock::new);
    /** So numa estrutura solta; no mundo o nucleo esta sempre apagado. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** Tinha sinal na ultima vez que olhou: so a subida do sinal ativa. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final double MASS_KG = 60.0;

    public PhysicsCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false).setValue(POWERED, false));
    }

    /** Qualquer bloco: so muda se for um nucleo. */
    static BlockState running(BlockState state, boolean active) {
        return state.getBlock() instanceof PhysicsCoreBlock ? state.setValue(ACTIVE, active) : state;
    }

    static BlockState idle(BlockState state) {
        return state.getBlock() instanceof PhysicsCoreBlock ? state.setValue(ACTIVE, false).setValue(POWERED, false) : state;
    }

    /** Anota o sinal que ja existe, sem ativar. */
    static void readSignal(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PhysicsCoreBlock) {
            level.setBlock(pos, state.setValue(POWERED, level.hasNeighborSignal(pos)), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected MapCodec<PhysicsCoreBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean movedByPiston) {
        boolean signal = level.hasNeighborSignal(pos);
        if (!level.isClientSide && signal != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
            if (signal) {
                level.scheduleTick(pos, this, 1); // fora do aviso: retirar blocos no meio dele confundiria os vizinhos
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof PhysicsCoreBlockEntity core) {
            core.activateBySignal(level);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhysicsCoreBlockEntity(pos, state);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
