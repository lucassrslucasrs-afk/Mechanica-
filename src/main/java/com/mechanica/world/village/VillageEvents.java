package com.mechanica.world.village;

import com.mechanica.world.village.VillageOffer.Side;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/** Oferece as trocas do mod aos aldeoes. O jogo sorteia duas trocas por nivel entre as dele e estas. */
public final class VillageEvents {
    /** Quanto o preco reage a procura: o valor usado nas trocas comuns do jogo. */
    private static final float PRICE_MULTIPLIER = 0.05f;

    private VillageEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VillageEvents::onTrades);
    }

    private static void onTrades(VillagerTradesEvent event) {
        ResourceLocation profession = BuiltInRegistries.VILLAGER_PROFESSION.getKey(event.getType());
        for (VillageOffer offer : VillageOffers.ALL) {
            if (profession.equals(ResourceLocation.withDefaultNamespace(offer.profession()))) {
                event.getTrades().get(offer.level()).add(listing(offer));
            }
        }
    }

    /** Uma oferta nova a cada sorteio: ela guarda estoque e demanda, entao nao pode ser compartilhada. */
    private static VillagerTrades.ItemListing listing(VillageOffer offer) {
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(offer.item()))
                .orElseThrow(() -> new IllegalStateException("item desconhecido " + offer.item()));
        return (villager, random) -> offer.side() == Side.BUYS
                ? new MerchantOffer(new ItemCost(item, offer.count()), new ItemStack(Items.EMERALD, offer.emeralds()), offer.uses(), offer.experience(), PRICE_MULTIPLIER)
                : new MerchantOffer(new ItemCost(Items.EMERALD, offer.emeralds()), new ItemStack(item, offer.count()), offer.uses(), offer.experience(), PRICE_MULTIPLIER);
    }
}
