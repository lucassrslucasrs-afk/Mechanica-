package com.mechanica.fluid.minecraft;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.fluid.grid.PipePart;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Peca de tubulacao sem eixo: entra na rede ao carregar e sai ao ser retirada. */
abstract class PipePartBlockEntity extends PersistentBlockEntity implements IMeasurable {
    protected PipePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract PipePart part();

    protected void join() {
        if (level instanceof ServerLevel server) {
            LevelPipes.get(server).add(worldPosition, part());
        }
    }

    private void leave() {
        if (level instanceof ServerLevel server) {
            LevelPipes.get(server).remove(worldPosition);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        join();
    }

    /** Um lado abriu ou fechou, ou a peca girou. */
    @Override
    @SuppressWarnings("deprecation") // unico aviso de mudanca de estado que a block entity recebe
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        join();
    }

    @Override
    public void setRemoved() {
        leave();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        leave();
        super.onChunkUnloaded();
    }

    @Override
    public Map<Quantity, Double> measurements() {
        return PipeMeasures.of(level, worldPosition);
    }
}
