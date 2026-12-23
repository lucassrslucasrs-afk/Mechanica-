package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Maquina que esta ao mesmo tempo na rede de eixos e na eletrica. */
abstract class RotaryMachineBlockEntity extends ShaftNodeBlockEntity {
    protected RotaryMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void run(ServerLevel server, LevelWires wires);

    protected abstract Component describe();

    private Face shaft() {
        return LevelStructureView.toFace(getBlockState().getValue(RotaryMachineBlock.FACING).getOpposite());
    }

    @Override
    protected final Set<Face> shaftEnds() {
        return Set.of(shaft());
    }

    @Override
    protected final void joined(ServerLevel server) {
        EnumSet<Face> contacts = EnumSet.allOf(Face.class);
        contacts.remove(shaft());
        LevelWires.get(server).add(worldPosition, WirePart.terminal(contacts));
    }

    @Override
    protected final void left(ServerLevel server) {
        LevelWires.get(server).remove(worldPosition);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, RotaryMachineBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server, LevelWires.get(server));
        }
    }

    /** Verdadeiro se a diferenca vale refazer a conta de uma rede. */
    protected static boolean differs(double now, double before, double tolerance) {
        return (now == 0.0) != (before == 0.0) || Math.abs(now - before) > tolerance * Math.abs(before);
    }

    /** Leituras do eixo e da rede eletrica; a potencia e a eletrica. */
    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.putAll(Meter.read(level, worldPosition));
        return out;
    }
}
