package com.mechanica.materials;

import java.util.Locale;

/** Papel de um item de fabricacao. Quem e o que fica na tag de item {@code mechanica:material/<papel>}. */
public enum MaterialRole {
    BASIC,
    FUEL,
    ALLOY,
    INTERMEDIATE,
    MECHANICAL,
    ELECTRICAL,
    THERMAL,
    ADVANCED,
    TOOLING;

    /** Nome usado na tag e nas traducoes. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Caminho da tag de item. */
    public String tagPath() {
        return "material/" + id();
    }
}
