package com.mechanica.world.delivery;

import java.util.UUID;

/**
 * Um pedido aceito ou oferecido.
 *
 * @param item o que levar
 * @param perCrate quantos itens vao em cada caixote; 1 nas jazidas, que vao em blocos soltos
 * @param crates quantos caixotes ou blocos
 * @param x onde entregar
 */
public record Contract(UUID id, Kind kind, String item, int perCrate, int crates, LoadSize size, String dimension, int x, int z) {
    public enum Kind {
        /** Caixotes para uma vila. */
        VILLAGE,
        /** Blocos de jazida para o quadro que pediu. */
        LODE
    }

    /** Um caixote precisa ser arrumado pelo menos a esta distancia (blocos) da entrega: senao nao houve viagem. */
    public static final int MIN_HAUL = 300;
    /** Quanto se pode errar o lugar da entrega (blocos): uma vila e grande. */
    public static final int REACH = 72;

    public Contract {
        if (perCrate < 1 || crates < 1 || item.isEmpty()) {
            throw new IllegalArgumentException("Pedido invalido: " + crates + " x " + perCrate + " " + item);
        }
    }

    public double distance(double fromX, double fromZ) {
        return Math.hypot(fromX - x, fromZ - z);
    }

    /** Verdadeiro se um caixote arrumado aqui conta como viagem. */
    public boolean farEnough(String here, double fromX, double fromZ) {
        return !here.equals(dimension) || distance(fromX, fromZ) >= MIN_HAUL;
    }

    /** Verdadeiro se aqui e o lugar da entrega. */
    public boolean arrived(String here, double atX, double atZ) {
        return here.equals(dimension) && distance(atX, atZ) <= REACH;
    }

    /** Peso de tudo (kg). */
    public double massKg() {
        return crates * (kind == Kind.LODE ? LodeKind.MASS_KG : size.massKg());
    }
}
