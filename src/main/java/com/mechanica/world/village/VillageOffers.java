package com.mechanica.world.village;

import com.mechanica.world.village.VillageOffer.Side;
import java.util.List;

/**
 * As trocas do mod. Os aldeoes compram o que a fabrica produz, um pouco melhor que o ferro comum (4 lingotes por esmeralda), e
 * vendem ferramentas de corte bem mais caro do que custa fabricar. Nunca vendem maquinas nem o que prova uma tecnologia.
 */
public final class VillageOffers {
    private VillageOffers() {}

    public static final List<VillageOffer> ALL = List.of(
            new VillageOffer("toolsmith", 2, Side.BUYS, "mechanica:steel_ingot", 3, 1, 12),
            new VillageOffer("toolsmith", 3, Side.SELLS, "mechanica:hardened_tool_bit", 1, 5, 3),
            new VillageOffer("toolsmith", 5, Side.SELLS, "mechanica:diamond_tool_bit", 1, 16, 3),
            new VillageOffer("armorer", 3, Side.BUYS, "mechanica:steel_plate", 3, 1, 12),
            new VillageOffer("weaponsmith", 3, Side.BUYS, "mechanica:hardened_steel_ingot", 2, 1, 12),
            new VillageOffer("butcher", 2, Side.BUYS, "mechanica:fuel_briquette", 12, 1, 12),
            new VillageOffer("cleric", 3, Side.BUYS, "mechanica:red_alloy_ingot", 4, 1, 12),
            new VillageOffer("cartographer", 4, Side.BUYS, "mechanica:precision_gear", 3, 2, 12));
}
