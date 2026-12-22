package com.mechanica.mechanical;

/**
 * Estado de um no.
 *
 * @param omega velocidade angular do eixo do no (rad/s, com sinal)
 * @param shaftTorque torque liquido aplicado ao eixo pelo no (N·m): positivo de fontes no sentido de rotacao, negativo de cargas e atrito
 * @param powerWatts torque x omega (W): positiva se o no fornece potencia, negativa se absorve
 * @param lossWatts potencia perdida na ligacao deste no com o seu "pai" na arvore da rede (W, >= 0; 0 na raiz)
 */
public record NodeState(double omega, double shaftTorque, double powerWatts, ClusterStatus status, double lossWatts) {
    public static NodeState atRest(ClusterStatus status) {
        return new NodeState(0.0, 0.0, 0.0, status, 0.0);
    }
}
