package com.mechanica.data;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/**
 * Quem colocou um bloco.
 *
 * @param name nome na hora em que colocou; a identidade e o {@code id}
 */
public record Owner(UUID id, String name) {
    private static final String ID = "MechanicaOwner";
    private static final String NAME = "MechanicaOwnerName";

    void write(CompoundTag tag) {
        tag.putUUID(ID, id);
        tag.putString(NAME, name);
    }

    /** Nulo se o bloco nao tem dono. */
    public static Owner read(CompoundTag tag) {
        return tag.hasUUID(ID) ? new Owner(tag.getUUID(ID), tag.getString(NAME)) : null;
    }

    /** Tira o dono de uma copia: os clientes nao precisam saber, e um item no inventario nao tem dono. */
    public static CompoundTag strip(CompoundTag tag) {
        tag.remove(ID);
        tag.remove(NAME);
        return tag;
    }
}
