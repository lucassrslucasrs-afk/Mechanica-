package com.mechanica.electrical.minecraft;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.electrical.grid.WirePart;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Peca eletrica sem eixo: entra na rede ao carregar e sai ao ser retirada. */
public abstract class WirePartBlockEntity extends PersistentBlockEntity implements IMeasurable {
    private WirePart joined;

    protected WirePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract WirePart part();

    /** Acabou de entrar na rede: repor comandos. */
    protected void joined(LevelWires wires) {}

    private void join() {
        if (level instanceof ServerLevel server) {
            WirePart now = part();
            // luzes e alavancas mudam o estado do bloco sem mudar a ligacao
            if (joined == null || !joined.ends().equals(now.ends()) || joined.outlet() != now.outlet() || !Objects.equals(joined.transformer(), now.transformer())) {
                joined = now;
                LevelWires.get(server).add(worldPosition, now);
                joined(LevelWires.get(server));
            }
        }
    }

    private void leave() {
        joined = null;
        if (level instanceof ServerLevel server) {
            LevelWires.get(server).remove(worldPosition);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        join();
    }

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
        return Meter.read(level, worldPosition);
    }
}
