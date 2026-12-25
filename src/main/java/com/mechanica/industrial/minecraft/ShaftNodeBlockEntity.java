package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.Readings;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.mechanical.ClusterStatus;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.NodeState;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.power.LoadProfile;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco que faz parte da rede mecanica: entra ao carregar e sai ao ser retirado ou descarregado. */
public abstract class ShaftNodeBlockEntity extends PersistentBlockEntity implements IMeasurable, MotionSource {
    private Set<Face> joinedEnds = Set.of();
    private Map<Face, Transmission> joinedTransmissions = Map.of();

    protected ShaftNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract NodeSpec nodeSpec();

    /** Faces com ponta de eixo no estado atual do bloco. */
    protected abstract Set<Face> shaftEnds();

    /** Pontas que nao sao rigidas: embreagem, variador. */
    protected Map<Face, Transmission> transmissions() {
        return Map.of();
    }

    /** Dentes em volta do bloco, ou nulo. */
    protected Cog cog() {
        return null;
    }

    /** Acabou de entrar na rede. */
    protected void joined(ServerLevel server) {}

    /** Vai sair da rede: o bloco foi retirado ou descarregado. */
    protected void left(ServerLevel server) {}

    /** Verdadeiro se ha uma ponta de eixo nesta face. So no servidor. */
    public final boolean hasEnd(Face face) {
        return joinedEnds.contains(face);
    }

    /** Leva {@link #transmissions} para a rede, sem parar o eixo. */
    protected final void updateTransmissions() {
        if (level instanceof ServerLevel server && LevelShafts.get(server).contains(worldPosition)) {
            joinedTransmissions = transmissions();
            joinedTransmissions.forEach((end, t) -> LevelShafts.get(server).setTransmission(worldPosition, end, t));
        }
    }

    /** Muda o peso no eixo; nulo = nenhum. {@link #nodeSpec} tambem deve inclui-lo, para quando o bloco entrar de novo. */
    protected final void setShaftLoad(LoadProfile load) {
        if (level instanceof ServerLevel server && LevelShafts.get(server).contains(worldPosition)) {
            LevelShafts.get(server).setLoad(worldPosition, load);
        }
    }

    /** Potencia que entra no eixo por este bloco (W); so em nos com fonte. {@link #nodeSpec} tambem deve inclui-la. */
    protected final void setShaftPower(double watts) {
        if (level instanceof ServerLevel server && LevelShafts.get(server).contains(worldPosition)) {
            LevelShafts.get(server).setInputPower(worldPosition, watts);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        join();
    }

    private void join() {
        if (level instanceof ServerLevel server) {
            joinedEnds = shaftEnds();
            joinedTransmissions = transmissions();
            if (joinedEnds.isEmpty()) {
                LevelShafts.get(server).remove(worldPosition); // maquina sem eixo, ou que o perdeu
                LevelMotion.get(server).remove(worldPosition);
                return;
            }
            LevelShafts.get(server).add(worldPosition, nodeSpec(), joinedEnds, joinedTransmissions, cog());
            LevelMotion.get(server).add(worldPosition, this);
            joined(server);
        }
    }

    /** A ficha do no mudou: troca na rede. */
    protected final void rejoin() {
        join();
    }

    /** O bloco girou no lugar: as pontas mudaram. */
    @Override
    @SuppressWarnings("deprecation") // unico aviso de mudanca de estado que a block entity recebe
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        if (level instanceof ServerLevel server && LevelShafts.get(server).contains(worldPosition)
                && !(shaftEnds().equals(joinedEnds) && transmissions().equals(joinedTransmissions))) {
            join();
        }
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

    private void leave() {
        if (level instanceof ServerLevel server) {
            LevelShafts.get(server).remove(worldPosition);
            LevelMotion.get(server).remove(worldPosition);
            left(server);
        }
    }

    @Override
    public Map<Quantity, Double> measurements() {
        return shaftEnds().isEmpty() ? new EnumMap<>(Quantity.class) : Readings.shaft(shaftState());
    }

    // ---------- para desenhar ----------

    @Override
    public double shaftRate() {
        return shaftState().omega();
    }

    @Override
    public double workRate() {
        return 0.0;
    }

    @Override
    public Map<BlockPos, Double> linked() {
        return level instanceof ServerLevel server ? LevelShafts.get(server).speedRatios(worldPosition) : Map.of();
    }

    /** Estado do eixo depois do ultimo tick; em repouso no cliente, que nao simula. */
    public NodeState shaftState() {
        return level instanceof ServerLevel server ? LevelShafts.get(server).state(worldPosition) : NodeState.atRest(ClusterStatus.IDLE);
    }
}
