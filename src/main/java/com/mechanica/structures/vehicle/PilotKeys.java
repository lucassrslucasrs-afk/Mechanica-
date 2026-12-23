package com.mechanica.structures.vehicle;

/**
 * O que o piloto aperta, igual para todo veiculo; cada {@link VehicleKind} da um sentido.
 *
 * @param forward 1 = frente, -1 = tras
 * @param side 1 = direita, -1 = esquerda
 * @param vertical 1 = subir, -1 = descer
 */
public record PilotKeys(int forward, int side, int vertical) {
    public static final PilotKeys NONE = new PilotKeys(0, 0, 0);

    /** Vem da rede: qualquer valor vira -1, 0 ou 1. */
    public PilotKeys {
        forward = Integer.signum(forward);
        side = Integer.signum(side);
        vertical = Integer.signum(vertical);
    }
}
