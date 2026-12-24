package com.mechanica.structures.minecraft;

import com.mechanica.data.Owner;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.access.AccessControl;
import net.minecraft.world.entity.player.Player;

/** A regra {@code machineAccess} vale tambem para o que esta montado: os donos viajam com os blocos. */
final class StructureAccess {
    private StructureAccess() {}

    private static boolean allowed(Player player, BlockSnapshot block) {
        return block.data() == null || AccessControl.allowed(player, Owner.read(block.data()));
    }

    /** Pode mexer na estrutura inteira? @param record nulo = nao existe mais */
    static boolean allowed(Player player, StructureRecord<BlockSnapshot> record) {
        return record != null && record.structure().parts().values().stream().allMatch(p -> allowed(player, p.block()));
    }

    /** Pode pilotar? So os donos dos paineis de comando decidem. */
    static boolean mayPilot(Player player, StructureRecord<BlockSnapshot> record) {
        return record != null && record.structure().parts().values().stream().filter(p -> p.block().state().getBlock() instanceof CockpitBlock)
                .allMatch(p -> allowed(player, p.block()));
    }

    /** Pode mexer neste bloco da estrutura? */
    static boolean allowed(Player player, StructureRecord<BlockSnapshot> record, GridPos part) {
        return allowed(player, record.structure().parts().get(part).block());
    }
}
