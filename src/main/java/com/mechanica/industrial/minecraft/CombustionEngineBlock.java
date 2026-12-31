package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Controlador e acoplamento do motor montado: encosta na ponta do virabrequim, na linha dele, e a forca sai pelo lado
 * oposto. Guarda o combustivel e reconhece o motor ligado a ele.
 */
public final class CombustionEngineBlock extends LitMachineBlock implements com.mechanica.structures.minecraft.BuiltVehicleEngine, com.mechanica.structures.minecraft.FixedMass {
    public static final MapCodec<CombustionEngineBlock> CODEC = simpleCodec(CombustionEngineBlock::new);

    public CombustionEngineBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CombustionEngineBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CombustionEngineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.COMBUSTION_ENGINE.get(), MachineBlockEntity::serverTick);
    }

    /** So o controlador: as pecas do motor pesam por si (kg). */
    @Override
    public double massKg(BlockState state) {
        return CONTROLLER_KG;
    }
}
