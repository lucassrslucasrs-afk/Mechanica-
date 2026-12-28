package com.mechanica.structures.vehicle;

/**
 * O que o piloto aperta, igual para todo veiculo; cada {@link VehicleKind} da um sentido.
 *
 * @param forward 1 = frente, -1 = tras
 * @param side 1 = direita, -1 = esquerda
 * @param vertical 1 = subir, -1 = descer
 * @param arms os quatro pares de teclas do braco, dois bits cada: ver {@link #arm}
 */
public record PilotKeys(int forward, int side, int vertical, int arms) {
    public static final PilotKeys NONE = new PilotKeys(0, 0, 0);

    /** Vem da rede: qualquer valor vira -1, 0 ou 1. */
    public PilotKeys {
        forward = Integer.signum(forward);
        side = Integer.signum(side);
        vertical = Integer.signum(vertical);
        arms = arms(way(arms, 0), way(arms, 1), way(arms, 2), way(arms, 3));
    }

    public PilotKeys(int forward, int side, int vertical) {
        this(forward, side, vertical, 0);
    }

    /** Junta os quatro pares, cada um -1, 0 ou 1. */
    public static int arms(int first, int second, int third, int fourth) {
        int out = 0;
        int[] all = {first, second, third, fourth};
        for (int i = 0; i < all.length; i++) {
            out |= (all[i] > 0 ? 1 : all[i] < 0 ? 2 : 0) << 2 * i;
        }
        return out;
    }

    private static int way(int bits, int channel) {
        int two = bits >> 2 * channel & 3;
        return two == 1 ? 1 : two == 2 ? -1 : 0;
    }

    /** Um par de teclas do braco: 1 ergue ou leva para a direita, -1 o contrario. */
    public int arm(int channel) {
        return way(arms, channel);
    }
}
