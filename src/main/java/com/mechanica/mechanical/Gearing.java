package com.mechanica.mechanical;

/**
 * Razoes de velocidade de ligacoes comuns, no formato {@code omega_b / omega_a} (com sinal).
 */
public final class Gearing {
    private Gearing() {}

    /** Engrenagens externas engrazadas: inverte o sentido; omega_b/omega_a = -dentesA/dentesB. */
    public static double gearMesh(int teethA, int teethB) {
        requirePositive(teethA, teethB);
        return -(double) teethA / teethB;
    }

    /** Engrenagem interna (anel): mesmo sentido; omega_b/omega_a = +dentesA/dentesB. */
    public static double internalGearMesh(int teethA, int teethB) {
        requirePositive(teethA, teethB);
        return (double) teethA / teethB;
    }

    /** Correia aberta entre polias: mesmo sentido; omega_b/omega_a = raioA/raioB. */
    public static double belt(double radiusA, double radiusB) {
        requirePositive(radiusA, radiusB);
        return radiusA / radiusB;
    }

    /** Correia cruzada: inverte o sentido. */
    public static double crossedBelt(double radiusA, double radiusB) {
        return -belt(radiusA, radiusB);
    }

    /** Acoplamento rigido, junta cardan homocinetica ou embreagem engatada: razao 1. */
    public static double coupling() {
        return 1.0;
    }

    /** Redutor: omega_saida = omega_entrada / reducao (reducao > 1 reduz a velocidade e multiplica o torque). */
    public static double reducer(double reduction) {
        requirePositive(reduction, reduction);
        return 1.0 / reduction;
    }

    /** Multiplicador: omega_saida = omega_entrada x multiplicacao. */
    public static double multiplier(double multiplication) {
        requirePositive(multiplication, multiplication);
        return multiplication;
    }

    private static void requirePositive(double a, double b) {
        if (!(a > 0.0) || !(b > 0.0) || !Double.isFinite(a) || !Double.isFinite(b)) {
            throw new IllegalArgumentException("Dentes/raios/razoes devem ser > 0 e finitos");
        }
    }
}
