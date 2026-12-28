package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.Transmission;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco cujo estado diz tudo sobre como ele passa a rotacao. */
public interface Transmitter {
    Set<Face> ends(BlockState state);

    /** A ponta que nao gira como a outra, se houver. */
    default Map<Face, Transmission> transmissions(BlockState state) {
        return Map.of();
    }

    /** Dentes, ou nulo. */
    default Cog cog(BlockState state) {
        return null;
    }
}
