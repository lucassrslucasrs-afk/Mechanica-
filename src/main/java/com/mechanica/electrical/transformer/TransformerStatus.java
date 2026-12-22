package com.mechanica.electrical.transformer;

/** Situacao de um transformador. */
public enum TransformerStatus {
    /** Primario sem tensao: nada no secundario. */
    DEENERGIZED,
    OK,
    /** Entregando mais que a potencia nominal (aquece; desliga em {@code tripFactor} x nominal). */
    OVERLOAD,
    /** Desligado por sobrecarga; so volta com {@link TransformerLink#reset()}. */
    TRIPPED
}
