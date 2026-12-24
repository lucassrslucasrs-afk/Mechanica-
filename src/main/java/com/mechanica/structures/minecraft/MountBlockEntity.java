package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.bearing.Mount;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.world.effect.Effects;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bloco que segura o que esta colado na frente dele e o move com o eixo que entra por tras. O movimento mora no registro da
 * estrutura, para nunca discordar dela. Um sinal de redstone inverte o sentido.
 */
public abstract class MountBlockEntity extends ShaftNodeBlockEntity {
    /** A inercia da estrutura chega ao eixo dividida pelo quadrado da reducao: pequena demais para contar. */
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(10.0).withFriction(new Friction(3.0, 0.1));
    /** Diferenca de torque que vale refazer a conta da rede (N·m). */
    private static final double TORQUE_STEP = 2.0;

    private double torque;
    /** Bateu em algo ou chegou ao fim do curso; comeca assim para nao soar ao carregar o mundo. */
    private boolean halted = true;

    protected MountBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    final Face front() {
        return LevelStructureView.toFace(getBlockState().getValue(MountBlock.FACING));
    }

    /** Movimento novo, a partir de como o bloco esta agora. */
    protected abstract Mount newMount();

    /** Bloco do mundo que encosta na frente. */
    protected abstract BlockPos seed();

    /** Fim do curso, na unidade do movimento. */
    protected abstract double reach();

    /** Passa para o proximo curso. */
    protected abstract void nextReach();

    /** Inicio das chaves de texto. */
    protected abstract String key();

    protected abstract Component reachName();

    /** Velocidade para mostrar. */
    protected abstract String speedText(double speed);

    /** Verdadeiro se este movimento e deste bloco, do jeito que ele esta virado. */
    abstract boolean fits(Mount mount);

    /** A estrutura virou blocos aqui. */
    protected void settled(Mount mount) {}

    /** Nao ha nada na frente para prender. */
    protected Component nothing() {
        return Component.translatable(key() + "nothing");
    }

    /** Rotacao do eixo (rad/s), ja com o sentido que o redstone manda. */
    final double drive() {
        return level.hasNeighborSignal(worldPosition) ? -shaftRate() : shaftRate();
    }

    private LoadProfile load() {
        return torque == 0.0 ? null : new LoadProfile(torque, 0.0, 0.0);
    }

    @Override
    protected final NodeSpec nodeSpec() {
        return BODY.withLoad(load());
    }

    @Override
    protected final Set<Face> shaftEnds() {
        return Set.of(front().opposite());
    }

    final MountedBody held() {
        return level instanceof ServerLevel server ? StructureManager.get(server).held(LevelStructureView.toGridPos(worldPosition)) : null;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MountBlockEntity be) {
        MountedBody held = be.held();
        be.weigh(held);
        be.knock(held);
    }

    /** Um baque quando o que esta preso para de repente. */
    private void knock(MountedBody held) {
        boolean now = held == null || held.stopped();
        if (now && !halted && held != null) {
            Effects.play(level, worldPosition, ModSounds.HALT, 0.7F, 1.0F);
        }
        halted = now;
    }

    /** Leva ao eixo o peso do que esta preso; nulo = nada. */
    protected void weigh(MountedBody held) {
        double now = held == null ? 0.0 : held.shaftTorque();
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > TORQUE_STEP) {
            torque = now;
            setShaftLoad(load());
        }
    }

    /** Prende o que esta na frente, ou manda encaixar o que esta preso. @param allowed se quem clicou pode mexer num bloco com dono */
    final Component toggle(Predicate<BlockEntity> allowed) {
        if (!(level instanceof ServerLevel server)) {
            return report();
        }
        MountedBody held = held();
        if (held != null) {
            held.mount().setHoming(!held.mount().homing());
            return report();
        }
        StructureManager manager = StructureManager.get(server);
        // colado ou nao, este bloco fica
        SelectionRequest request = GluedBlocks.request(server, seed()).without(LevelStructureView.toGridPos(worldPosition));
        StructureSelection selection = StructureSelector.select(manager.view(), request);
        Component problem = selection.blocks().isEmpty() ? nothing() : GluedBlocks.problem(server, selection, allowed);
        if (problem != null) {
            Effects.play(server, worldPosition, ModSounds.REFUSE, 0.6F, 1.0F);
            return problem;
        }
        AssemblyResult<BlockSnapshot> r = manager.hold(request, newMount());
        if (r.status() != AssemblyResult.Status.ASSEMBLED) {
            return Component.translatable("command.mechanica.structure." + (r.status() == AssemblyResult.Status.PARTIAL ? "partial" : "failed"));
        }
        Effects.play(server, worldPosition, ModSounds.HOLD, 0.7F, 1.0F);
        return report();
    }

    /** Muda ate onde vai; com algo preso so mostra como esta. */
    final Component changeReach() {
        if (held() != null) {
            return report();
        }
        nextReach();
        setChanged();
        return Component.translatable(key() + "travel", reachName());
    }

    public final Component report() {
        MountedBody held = held();
        if (held == null) {
            return Component.translatable(key() + "empty", reachName());
        }
        String state = held.mount().homing() ? "homing" : held.misfit() ? "misfit" : held.blocked() ? "blocked" : "held";
        return Component.translatable(key() + state, held.blocks(), Math.round(held.mass().massKg()), speedText(Math.abs(held.speed())), reachName());
    }
}
