package com.mechanica.data;

/**
 * Classifica a versao de esquema armazenada em relacao a versao atual do codigo.
 * Versoes de esquema comecam em 1.
 */
public final class VersionCheck {
    public enum Status {
        /** Mesma versao: leitura direta. */
        CURRENT,
        /** Dados antigos: devem passar pela cadeia de migracao. */
        OLDER,
        /** Dados criados por uma versao MAIS NOVA do mod (downgrade): nao interpretar nem sobrescrever. */
        NEWER,
        /** Versao menor que 1 ou atual invalida. */
        INVALID
    }

    private VersionCheck() {}

    public static Status classify(int stored, int current) {
        if (current < 1 || stored < 1) {
            return Status.INVALID;
        }
        if (stored == current) {
            return Status.CURRENT;
        }
        return stored < current ? Status.OLDER : Status.NEWER;
    }
}
