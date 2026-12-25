package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Como as pecas de transmissao se ligam, para quem as usa fora da rede do mundo, como um veiculo. */
public final class ShaftParts {
    private ShaftParts() {}

    public static boolean is(BlockState state) {
        return state.getBlock() instanceof ShaftPartBlock;
    }

    /**
     * Nulo se o bloco nao e uma peca de transmissao.
     *
     * @param data dados guardados do bloco, ou nulo; so a polia precisa deles
     */
    public static DriveTrace.Node node(BlockState state, CompoundTag data, GridPos pos) {
        Map<Face, Transmission> ends = new EnumMap<>(Face.class);
        Cog cog = null;
        if (state.getBlock() instanceof Transmitter t) {
            Map<Face, Transmission> special = t.transmissions(state);
            t.ends(state).forEach(f -> ends.put(f, special.getOrDefault(f, Transmission.DIRECT)));
            cog = t.cog(state);
        } else if (state.getBlock() instanceof AxisPartBlock) {
            Set<Face> both = AxisPartBlock.axisEnds(state);
            both.forEach(f -> ends.put(f, Transmission.DIRECT));
        } else {
            return null;
        }
        LinkedShaftBlockEntity.Belt belt = data != null && LinkedShaftBlockEntity.links(state) ? LinkedShaftBlockEntity.beltOf(data) : null;
        return belt == null ? new DriveTrace.Node(ends, cog, null, 1.0, null) : new DriveTrace.Node(ends, cog,
                LevelStructureView.toGridPos(LevelStructureView.toBlockPos(pos).offset(belt.offset())), belt.kind().efficiency(),
                state.getBlock() instanceof DriveJointBlock ? LevelStructureView.toFace(state.getValue(DriveJointBlock.FACING)) : null);
    }

    /** O bloco na outra ponta da correia ou barra, ou nulo se nao ha. */
    public static GridPos belted(BlockState state, CompoundTag data, GridPos pos) {
        LinkedShaftBlockEntity.Belt belt = data != null && LinkedShaftBlockEntity.links(state) ? LinkedShaftBlockEntity.beltOf(data) : null;
        return belt == null ? null : LevelStructureView.toGridPos(LevelStructureView.toBlockPos(pos).offset(belt.offset()));
    }

    /** @param data dados de uma polia com correia */
    public static BeltKind beltKind(CompoundTag data) {
        return LinkedShaftBlockEntity.beltOf(data).kind();
    }

    /** Rotacao da segunda ponta em relacao a primeira, para desenhar juntas e inversores. */
    public static double outputRatio(BlockState state) {
        return state.getBlock() instanceof Transmitter t ? t.transmissions(state).values().stream().mapToDouble(Transmission::ratio).findFirst().orElse(1.0) : 1.0;
    }
}
