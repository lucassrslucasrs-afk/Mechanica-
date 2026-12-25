package com.mechanica.structures.minecraft;

import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.Friction;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModSounds;
import com.mechanica.api.network.Face;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.world.effect.Effects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Motor montado por pecas. Parado no chao, um clique o liga e ele gira eixos pelas duas pontas, com um regulador que segura a potencia. */
public final class AssembledEngineBlockEntity extends VehicleEngineBlockEntity {
    /** Fora de um veiculo nao ha vento para esfriar: o regulador nao deixa passar disto (W). */
    static final double BENCH_WATTS = 40_000.0;
    /** A mesma velocidade sem carga do motor a combustivel: as maquinas servem nos dois (rad/s). */
    private static final double NO_LOAD_OMEGA = 30.0;
    private static final double RATED_TORQUE = 2.0 * BENCH_WATTS / NO_LOAD_OMEGA;
    private static final TorqueSource BENCH = new TorqueSource(2.0 * RATED_TORQUE, NO_LOAD_OMEGA, RATED_TORQUE, EngineSize.ASSEMBLED.efficiency(),
            BENCH_WATTS / EngineSize.ASSEMBLED.efficiency());
    private static final Friction BEARINGS = new Friction(5.0, 0.1);
    private static final double INERTIA = 20.0;
    private static final double TICK_SECONDS = 0.05;

    public AssembledEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASSEMBLED_ENGINE.get(), pos, state);
    }

    private boolean running() {
        return getBlockState().getValue(AssembledEngineBlock.LIT);
    }

    private double watts() {
        return running() ? BENCH.ratedInputPower() : 0.0;
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(BENCH, watts(), 1).withInertia(INERTIA).withFriction(BEARINGS);
    }

    /** O virabrequim atravessa o bloco: sem ele nao ha eixo. */
    @Override
    protected Set<Face> shaftEnds() {
        if (getBlockState().getValue(AssembledEngineBlock.PARTS) == 0) {
            return Set.of();
        }
        Face front = LevelStructureView.toFace(getBlockState().getValue(VehicleEngineBlock.FACING));
        return Set.of(front, front.opposite());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, AssembledEngineBlockEntity be) {
        double load = Math.max(0.0, be.shaftState().powerWatts()) / EngineSize.ASSEMBLED.watts();
        if (!be.burn(EngineSize.ASSEMBLED.fuelWatts(load) * TICK_SECONDS)) {
            be.setRunning(false);
        }
    }

    private void setRunning(boolean on) {
        level.setBlock(worldPosition, getBlockState().setValue(AssembledEngineBlock.LIT, on), Block.UPDATE_ALL);
        setShaftPower(watts());
        Effects.play(level, worldPosition, on ? ModSounds.ENGINE_START : ModSounds.ENGINE_STOP, 0.8F, 1.1F);
    }

    private void setParts(int count) {
        level.setBlock(worldPosition, getBlockState().setValue(AssembledEngineBlock.PARTS, count), Block.UPDATE_ALL);
        rejoin(); // o virabrequim poe ou tira as pontas de eixo
        Effects.play(level, worldPosition, ModSounds.HOLD, 0.7F, 0.8F + 0.1F * count);
    }

    /** Encaixa a peca certa; completo, so aceita carvao. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        EnginePart next = AssembledEngineBlock.missing(getBlockState());
        if (next == null) {
            return super.useItem(stack, player);
        }
        if (!stack.is(next.item())) {
            return EnginePart.isPart(stack) || isFuel(stack); // o aviso diz o que falta antes
        }
        stack.consume(1, player);
        setParts(next.ordinal() + 1);
        return true;
    }

    /** A chave, com o motor fora de um veiculo. */
    @Override
    public Component useEmptyHand(Player player) {
        if (AssembledEngineBlock.missing(getBlockState()) == null) {
            if (running() || hasFuel()) {
                setRunning(!running());
            } else {
                Effects.play(level, worldPosition, ModSounds.REFUSE, 0.7F, 1.0F);
                return Component.translatable("vehicle.mechanica.build.no_coal");
            }
        }
        return report();
    }

    /** Tira a ultima peca, com o motor parado. O carvao sai antes. */
    @Override
    public Component useSneaking(Player player) {
        int done = getBlockState().getValue(AssembledEngineBlock.PARTS);
        if (running()) {
            return Component.translatable("vehicle.mechanica.build.stop_first");
        }
        if (done > 0) {
            dropContents();
            empty();
            player.getInventory().placeItemBackInInventory(new ItemStack(EnginePart.values()[done - 1].item()));
            setParts(done - 1);
        }
        return report();
    }

    @Override
    public Component report() {
        EnginePart next = AssembledEngineBlock.missing(getBlockState());
        if (next != null) {
            return Component.translatable("vehicle.mechanica.build", next.ordinal(), EnginePart.values().length, next.item().getDescription());
        }
        MutableComponent text = super.report().copy().append(" · ");
        return running() ? text.append(Component.translatable("vehicle.mechanica.build.running", Math.round(Math.max(0.0, shaftState().powerWatts()) / 1000.0), Math.round(BENCH_WATTS / 1000.0)))
                : text.append(Component.translatable("vehicle.mechanica.build.off"));
    }
}
