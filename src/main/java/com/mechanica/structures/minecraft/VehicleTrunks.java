package com.mechanica.structures.minecraft;

import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Porta-malas e cacambas de um corpo montado. Cada um tem um so inventario, mesmo com varias pessoas olhando, e grava nos dados do bloco a cada mudanca. */
final class VehicleTrunks {
    private final AssembledStructure<BlockSnapshot> structure;
    private final HolderLookup.Provider registries;
    /** Se o jogador ainda pode mexer: o corpo existe e esta perto. Desmontado, quem estava com a tela aberta a perde. */
    private final BiPredicate<Player, GridPos> reachable;
    private final Map<GridPos, Trunk> open = new HashMap<>();

    VehicleTrunks(AssembledStructure<BlockSnapshot> structure, HolderLookup.Provider registries, BiPredicate<Player, GridPos> reachable) {
        this.structure = structure;
        this.registries = registries;
        this.reachable = reachable;
    }

    /** Falso se ali nao ha um porta-malas. */
    boolean open(GridPos pos, ServerPlayer player) {
        AssembledStructure.Part<BlockSnapshot> part = structure.parts().get(pos);
        if (part == null || !(part.block().state().getBlock() instanceof Stowage) || part.block().data() == null) {
            return false;
        }
        Trunk trunk = at(pos);
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> TrunkBlockEntity.menu(id, inventory, trunk), part.block().state().getBlock().getName()));
        return true;
    }

    /** O inventario deste bloco, que precisa ser um {@link Stowage} com dados. */
    Trunk at(GridPos pos) {
        return open.computeIfAbsent(pos, Trunk::new);
    }

    final class Trunk extends SimpleContainer {
        private final GridPos pos;
        private boolean loading = true;

        private Trunk(GridPos pos) {
            super(TrunkBlockEntity.slots(structure.parts().get(pos).block().state()));
            this.pos = pos;
            NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(structure.parts().get(pos).block().data(), items, registries);
            for (int i = 0; i < items.size(); i++) {
                setItem(i, items.get(i));
            }
            loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading) {
                return;
            }
            BlockSnapshot old = structure.parts().get(pos).block();
            CompoundTag data = old.data().copy();
            ContainerHelper.saveAllItems(data, NonNullList.copyOf(getItems()), registries);
            structure.update(pos, new BlockSnapshot(old.state(), data));
        }

        @Override
        public boolean stillValid(Player player) {
            return reachable.test(player, pos);
        }
    }
}
