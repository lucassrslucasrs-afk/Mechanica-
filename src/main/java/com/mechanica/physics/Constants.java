package com.mechanica.physics;

/** Constantes fisicas centralizadas (SI). */
public final class Constants {
    /** Aceleracao padrao da gravidade, m/s² (valor convencional, CGPM 1901). */
    public static final double STANDARD_GRAVITY = 9.80665;

    /** Constante de Stefan-Boltzmann, W/(m²·K⁴) (CODATA 2018). */
    public static final double STEFAN_BOLTZMANN = 5.670374419e-8;

    /** Constante molar dos gases, J/(mol·K) (CODATA 2018, exata a menos de arredondamento). */
    public static final double GAS_CONSTANT = 8.314462618;

    /** Pressao atmosferica padrao, Pa. */
    public static final double STANDARD_ATMOSPHERE = 101_325.0;

    private Constants() {}
}
