package com.mechanica.industrial.minecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** O que os cliques fazem num bloco de maquina. So no servidor. */
public interface Operable {
    /** Clique com item; falso se o item nao serve. */
    boolean useItem(ItemStack stack, Player player);

    /** Clique com a mao vazia; retorna o texto a mostrar. */
    Component useEmptyHand(Player player);

    /** Clique agachado com a mao vazia. */
    Component useSneaking(Player player);

    Component report();

    void dropContents();
}
