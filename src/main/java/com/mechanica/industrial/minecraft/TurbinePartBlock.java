package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.turbine.TurbinePart;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Peca do turbina ou maquina a vapor montada: um bloco comum, com a funcao dele. Fica virado para o lado clicado; o jogo so olha onde ele esta
 * e no que encosta, entao a direcao e so para o desenho.
 */
public final class TurbinePartBlock extends Block implements com.mechanica.structures.minecraft.FixedMass {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private final TurbinePart part;

    public TurbinePartBlock(TurbinePart part, BlockBehaviour.Properties properties) {
        super(properties);
        this.part = part;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public TurbinePart part() {
        return part;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** Peso da peca de verdade, nao de um bloco macico de aco: conta num veiculo. */
    @Override
    public double massKg(BlockState state) {
        return part.massKg();
    }
}
