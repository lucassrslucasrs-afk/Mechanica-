package com.mechanica.util;

import java.util.regex.Pattern;

/**
 * Validacao pura (sem Minecraft) de caminhos de identificadores do Mechanica.
 * Segue o formato de caminho de ResourceLocation: letras minusculas, digitos e os caracteres _ - . /
 */
public final class IdValidator {
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    private IdValidator() {}

    public static boolean isValidPath(String path) {
        return path != null && PATH.matcher(path).matches();
    }

    public static String requireValidPath(String path) {
        if (!isValidPath(path)) {
            throw new IllegalArgumentException("Caminho de id invalido: '" + path + "' (permitido: [a-z0-9_./-]+)");
        }
        return path;
    }
}
