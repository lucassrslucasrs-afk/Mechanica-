package com.mechanica.storage.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.storage.transport.TransportPhysics;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Braco que precisa percorrer um metro por entrega, movido pelo eixo. Redstone pausa. Nunca guarda itens entre ticks. */
public abstract class ArmBlockEntity extends ShaftNodeBlockEntity implements Operable {
    private static final double TICK_SECONDS = 0.05;
    private static final double ARM_METERS = 1.0;
    /** Ticks entre tentativas quando nao ha o que levar. */
    private static final int RETRY_TICKS = 10;

    private double travelled;
    private boolean working;
    private int wait;

    protected ArmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected final Direction facing() {
        return getBlockState().getValue(FacingBlock.FACING);
    }

    /** Fim de uma viagem do braco: leva algo; falso se nao ha o que levar. */
    protected abstract boolean transfer();

    protected final boolean isWorking() {
        return working;
    }

    /** Inventario de tras, ou nulo. */
    protected final IItemHandler source() {
        return InventoryAccess.find(level, worldPosition.relative(facing().getOpposite()), facing(), true);
    }

    /** O destino recusou o que tinha aceitado na simulacao: devolve a origem. */
    protected final void giveBack(IItemHandler source, ItemStack rest) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), ItemHandoff.insert(source, rest, false));
    }

    protected final String rpm() {
        return String.format(Locale.ROOT, "%.0f", Rotation.radPerSecondToRpm(Math.abs(shaftState().omega())));
    }

    @Override
    protected NodeSpec nodeSpec() {
        return TransportPhysics.node(TransportPhysics.loaderLoad(working));
    }

    /** Os quatro lados que nao sao a entrada nem a saida. */
    @Override
    protected Set<Face> shaftEnds() {
        Face front = LevelStructureView.toFace(facing());
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(front);
        ends.remove(front.opposite());
        return ends;
    }

    @Override
    public double workRate() {
        return working ? Math.abs(shaftRate()) : 0.0;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ArmBlockEntity be) {
        if (be.wait > 0) {
            be.wait--;
            return;
        }
        if (level.getBestNeighborSignal(pos) > 0) {
            be.setWorking(false);
            return;
        }
        be.travelled += TransportPhysics.shaftSpeed(be.shaftState().omega()) * TICK_SECONDS;
        if (be.travelled >= ARM_METERS) {
            boolean moved = be.transfer();
            be.setWorking(moved);
            be.travelled = moved ? be.travelled - ARM_METERS : ARM_METERS;
            be.wait = moved ? 0 : RETRY_TICKS;
        }
    }

    private void setWorking(boolean now) {
        if (now != working) {
            working = now;
            setShaftLoad(TransportPhysics.loaderLoad(now));
        }
    }

    @Override
    public void dropContents() {}
}
