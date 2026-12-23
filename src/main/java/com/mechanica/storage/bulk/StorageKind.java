package com.mechanica.storage.bulk;

/** Blocos que guardam coisas e as levam junto quando retirados. */
public enum StorageKind {
    /** Itens variados, com janela. */
    CONTAINER("container"),
    /** Muito de um item so. */
    BIN("storage_bin"),
    /** Liquido. */
    TANK("storage_tank");

    private final String id;

    StorageKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
