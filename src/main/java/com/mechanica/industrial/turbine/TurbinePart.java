package com.mechanica.industrial.turbine;

import java.util.Locale;

/** Pecas das maquinas de vapor, agua e gas montadas. Cada uma e um bloco no mundo. */
public enum TurbinePart {
    /** Rotor ou eixo: uma fila reta. */
    ROTOR(160.0, Role.SHAFT),
    /** Conjunto de pas: encosta no rotor pelo lado. Cada bloco de rotor com pas e um estagio de expansao. */
    BLADES(70.0, Role.WORKING),
    /** Conjunto de pistoes a vapor: encosta no rotor pelo lado, ate dois por bloco. */
    PISTON(150.0, Role.WORKING),
    /** Carcaca: segura as pas; uma a cada quatro conjuntos. */
    CASING(130.0, Role.SUPPORT),
    /** Distribuidor de vapor: leva vapor aos pistoes; um a cada quatro. */
    DISTRIBUTOR(60.0, Role.SUPPORT),
    /** Camara de expansao: o vapor dos pistoes se expande de novo (motor composto), mais rendimento. */
    EXPANSION_CHAMBER(110.0, Role.SUPPORT),
    /** Regulador de pressao: obrigatorio nas maquinas a vapor; fecha o vapor quando o eixo dispara. */
    REGULATOR(40.0, Role.SUPPORT),
    /** Refrigeracao: tira o calor da turbina a gas. */
    COOLING(90.0, Role.SUPPORT),
    /** Camara de alimentacao de vapor: os canos das caldeiras ligam nela. */
    STEAM_INLET(80.0, Role.FEED),
    /** Tomada d'agua: a coluna de agua em cima dela da a queda da turbina hidraulica. */
    WATER_INTAKE(90.0, Role.FEED),
    /** Camara de combustao: queima galoes de combustivel e solta gas quente nas pas. */
    COMBUSTOR(120.0, Role.FEED);

    public enum Role { SHAFT, WORKING, SUPPORT, FEED }

    private final double massKg;
    private final Role role;

    TurbinePart(double massKg, Role role) {
        this.massKg = massKg;
        this.role = role;
    }

    public double massKg() {
        return massKg;
    }

    public Role role() {
        return role;
    }

    public String translationKey() {
        return "turbine.mechanica.part." + name().toLowerCase(Locale.ROOT);
    }
}
