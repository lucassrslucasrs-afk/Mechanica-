package com.mechanica.electrical.storage;

/** Tipo de conexao de uma bateria com a rede. */
public enum PortMode {
    /** So carrega. */
    INPUT_ONLY,
    /** So descarrega. */
    OUTPUT_ONLY,
    BIDIRECTIONAL
}
