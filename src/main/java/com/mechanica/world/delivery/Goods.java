package com.mechanica.world.delivery;

import java.util.List;
import java.util.random.RandomGenerator;

/** O que as vilas pedem. O que e mais dificil de fazer so aparece para quem ja fez entregas. */
final class Goods {
    /**
     * @param count itens por caixote
     * @param from nivel em que comeca a ser pedido
     * @param profession aldeao que tambem pede, em {@code minecraft:}
     */
    record Good(String item, int count, int from, String profession) {}

    static final List<Good> ALL = List.of(
            new Good("minecraft:wheat", 64, 0, "farmer"),
            new Good("minecraft:oak_log", 64, 0, "fletcher"),
            new Good("minecraft:coal", 64, 0, "butcher"),
            new Good("minecraft:bricks", 32, 0, "mason"),
            new Good("minecraft:iron_ingot", 32, 0, "toolsmith"),
            new Good("minecraft:copper_ingot", 48, 0, "cleric"),
            new Good("mechanica:iron_plate", 32, 1, "armorer"),
            new Good("mechanica:copper_plate", 32, 1, "cartographer"),
            new Good("mechanica:iron_gear", 16, 1, "weaponsmith"),
            new Good("mechanica:fuel_briquette", 32, 1, "fisherman"),
            new Good("minecraft:glass", 64, 1, "librarian"),
            new Good("minecraft:leather", 32, 1, "leatherworker"),
            new Good("minecraft:white_wool", 48, 1, "shepherd"),
            new Good("mechanica:steel_ingot", 32, 3, "toolsmith"),
            new Good("mechanica:steel_plate", 32, 3, "armorer"),
            new Good("mechanica:copper_wire", 32, 3, "cleric"),
            new Good("mechanica:steel_gear", 16, 5, "weaponsmith"),
            new Good("mechanica:bearing", 8, 5, "mason"),
            new Good("mechanica:copper_coil", 8, 5, "librarian"),
            new Good("mechanica:hardened_steel_ingot", 16, 8, "toolsmith"),
            new Good("mechanica:precision_gear", 8, 8, "weaponsmith"));

    private Goods() {}

    /** @param profession nulo = qualquer uma. Quem tem profissao sem pedido proprio quer o mesmo que os outros */
    static Good pick(int level, String profession, RandomGenerator random) {
        List<Good> own = ALL.stream().filter(g -> g.from() <= level && g.profession().equals(profession)).toList();
        List<Good> pool = own.isEmpty() ? ALL.stream().filter(g -> g.from() <= level).toList() : own;
        return pool.get(random.nextInt(pool.size()));
    }
}
