package com.mechanica.materials;

import java.util.Optional;

/** Categoria de material. O id textual e o valor usado nos arquivos de datapack. */
public enum MaterialCategory {
    METAL("metal"),
    ALLOY("alloy"),
    MINERAL("mineral"),
    GEM("gem"),
    WOOD("wood"),
    FUEL("fuel"),
    COMPOSITE("composite");

    private final String id;

    MaterialCategory(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<MaterialCategory> byId(String id) {
        for (MaterialCategory c : values()) {
            if (c.id.equals(id)) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }
}
