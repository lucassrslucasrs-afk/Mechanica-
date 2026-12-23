package com.mechanica.config;

/** Quem pode mexer nas maquinas de outro jogador. O dono e quem colocou o bloco. */
public enum MachineAccess {
    /** Todos, como um bau comum. */
    OPEN,
    /** O dono e quem esta na mesma equipe (comando {@code /team}). */
    TEAM,
    /** So o dono. */
    OWNER;

    /**
     * @param owned falso se ninguem consta como dono: blocos antigos ou postos por um dispenser sao de todos
     * @param operator administradores sempre podem, para resolver problemas
     */
    public boolean allows(boolean owned, boolean isOwner, boolean sameTeam, boolean operator) {
        return this == OPEN || !owned || isOwner || operator || this == TEAM && sameTeam;
    }
}
