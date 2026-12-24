package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Pistao de rosca: empurra e puxa o que esta colado na frente. */
public final class ScrewPistonBlock extends MountBlock {
    public static final MapCodec<ScrewPistonBlock> CODEC = simpleCodec(ScrewPistonBlock::new);
    /** Maior alcance da haste (blocos). */
    public static final int MAX_EXTENSION = 8;
    /** Quanto a haste ficou esticada depois que a estrutura virou blocos; com algo preso, quem manda e a estrutura. */
    public static final IntegerProperty EXTENSION = IntegerProperty.create("extension", 0, MAX_EXTENSION);

    public ScrewPistonBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(EXTENSION, 0));
    }

    @Override
    protected MapCodec<ScrewPistonBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(EXTENSION);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ScrewPistonBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SCREW_PISTON.get(), MountBlockEntity::serverTick);
    }
}
