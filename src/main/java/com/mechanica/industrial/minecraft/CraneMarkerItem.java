package com.mechanica.industrial.minecraft;

import com.mechanica.world.access.AccessControl;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Marca o trajeto de um guindaste em tres cliques: o guindaste, o bloco a pegar e a face onde por. */
public final class CraneMarkerItem extends Item {
    /** @param pickup nulo ate o segundo clique */
    private record Marking(GlobalPos crane, BlockPos pickup) {}

    /** Some sozinho quando o jogador sai. */
    private static final Map<Player, Marking> MARKING = new WeakHashMap<>();

    public CraneMarkerItem(Item.Properties properties) {
        super(properties);
    }

    /** Antes do bloco: marcar um bau nao pode abri-lo. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && context.getLevel() instanceof ServerLevel server) {
            player.displayClientMessage(click(server, player, context), true);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static Component click(ServerLevel server, Player player, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (server.getBlockEntity(pos) instanceof CraneBlockEntity crane) {
            if (!AccessControl.allowed(player, crane)) {
                return Component.translatable("machine.mechanica.not_yours", crane.owner().name());
            }
            MARKING.put(player, new Marking(GlobalPos.of(server.dimension(), pos.immutable()), null));
            return Component.translatable("crane.mechanica.mark_pickup");
        }
        Marking m = MARKING.get(player);
        if (m == null || m.crane().dimension() != server.dimension() || !server.isLoaded(m.crane().pos())
                || !(server.getBlockEntity(m.crane().pos()) instanceof CraneBlockEntity crane)) {
            MARKING.remove(player);
            return Component.translatable("crane.mechanica.mark_crane");
        }
        if (m.pickup() == null) {
            MARKING.put(player, new Marking(m.crane(), pos.immutable()));
            return Component.translatable("crane.mechanica.mark_dropoff");
        }
        MARKING.remove(player);
        return crane.setRoute(server, m.pickup(), pos.relative(context.getClickedFace()));
    }
}
