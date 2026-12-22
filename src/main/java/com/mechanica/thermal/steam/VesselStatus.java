package com.mechanica.thermal.steam;

/** Situacao de um vaso, da mais grave para a menos grave. */
public enum VesselStatus {
    /** Rompeu por excesso de pressao: perdeu o conteudo e nao funciona ate ser trocado. */
    RUPTURED,
    /** Acima da pressao de alivio (sem valvula, ou valvula pequena demais). */
    OVERPRESSURE,
    /** Valvula de alivio aberta, soltando vapor. */
    RELIEVING,
    LOW_WATER,
    /** Pressao ate a atmosferica: ainda nao ha vapor util (normal num condensador). */
    NO_PRESSURE,
    NORMAL
}
