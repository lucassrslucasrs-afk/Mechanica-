package com.mechanica.structures.selection;

/** Funcao de um bloco dentro da estrutura. */
public enum StructureRole {
    ORDINARY,
    /** Chassi: une os blocos encostados nele. */
    FRAME,
    /** Assento ou painel de comando. */
    CONTROLLER,
    /** Guarda itens ou dados que a montagem precisa preservar. */
    STATEFUL
}
