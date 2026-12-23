package com.mechanica.structures.sync;

import com.mechanica.data.DataCorruptionException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Divide dados grandes em partes que cabem num pacote e os remonta, com limites contra dados invalidos. */
public final class DataParts {
    /** Bytes por parte; o limite do jogo para um pacote do servidor e 1 MiB. */
    public static final int PART_BYTES = 256 * 1024;
    public static final int MAX_PARTS = 64;

    /** Uma parte, numerada de 0 a {@code total - 1}. */
    public record Part(int index, int total, byte[] bytes) {}

    private byte[][] received;
    private int missing;

    public static List<Part> split(byte[] data) {
        int total = Math.max(1, (data.length + PART_BYTES - 1) / PART_BYTES);
        if (total > MAX_PARTS) {
            throw new IllegalArgumentException("Dados grandes demais: " + data.length + " bytes");
        }
        List<Part> parts = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            int from = i * PART_BYTES;
            parts.add(new Part(i, total, Arrays.copyOfRange(data, from, Math.min(data.length, from + PART_BYTES))));
        }
        return parts;
    }

    /** Recebe uma parte, em qualquer ordem; retorna os dados completos quando nao falta nenhuma, ou nulo. */
    public byte[] accept(Part part) throws DataCorruptionException {
        if (part.total() < 1 || part.total() > MAX_PARTS || part.index() < 0 || part.index() >= part.total()
                || part.bytes().length > PART_BYTES) {
            throw new DataCorruptionException("Parte invalida: " + part.index() + "/" + part.total());
        }
        if (received == null || received.length != part.total()) {
            received = new byte[part.total()][]; // um novo envio substitui o anterior
            missing = part.total();
        }
        if (received[part.index()] == null) {
            missing--;
        }
        received[part.index()] = part.bytes();
        if (missing > 0) {
            return null;
        }
        int size = 0;
        for (byte[] b : received) {
            size += b.length;
        }
        byte[] out = new byte[size];
        int at = 0;
        for (byte[] b : received) {
            System.arraycopy(b, 0, out, at, b.length);
            at += b.length;
        }
        received = null;
        return out;
    }
}
