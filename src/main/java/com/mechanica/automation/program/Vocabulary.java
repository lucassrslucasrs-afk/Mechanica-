package com.mechanica.automation.program;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Palavras do programa, em portugues e em ingles, ja sem acento e em minusculas. */
final class Vocabulary {
    enum Word { STATE, ALWAYS, IF, THEN, AND, OR, NOT, GO, ALARM, TIME }

    static final String COMMAND_PT = "comando";
    static final String COMMAND_EN = "command";
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private static final Map<String, Word> WORDS = new HashMap<>();
    private static final Map<String, Face> FACES = new HashMap<>();
    private static final Map<String, Quantity> READINGS = new HashMap<>();

    static {
        word(Word.STATE, "estado", "state");
        word(Word.ALWAYS, "sempre", "always");
        word(Word.IF, "se", "if");
        word(Word.THEN, "entao", "then");
        word(Word.AND, "e", "and");
        word(Word.OR, "ou", "or");
        word(Word.NOT, "nao", "not");
        word(Word.GO, "ir", "go");
        word(Word.ALARM, "alarme", "alarm");
        word(Word.TIME, "tempo", "time");
        face(Face.NORTH, "norte", "north");
        face(Face.SOUTH, "sul", "south");
        face(Face.EAST, "leste", "east");
        face(Face.WEST, "oeste", "west");
        face(Face.UP, "cima", "up");
        face(Face.DOWN, "baixo", "down");
        reading(Quantity.ROTATION_SPEED, "rotacao", "speed");
        reading(Quantity.TORQUE, "torque", "torque");
        reading(Quantity.POWER, "potencia", "power");
        reading(Quantity.ENERGY, "energia", "energy");
        reading(Quantity.TEMPERATURE, "temperatura", "temperature");
        reading(Quantity.PRESSURE, "pressao", "pressure");
        reading(Quantity.VOLTAGE, "tensao", "voltage");
        reading(Quantity.CURRENT, "corrente", "current");
        reading(Quantity.FLUID_FLOW, "vazao", "flow");
        reading(Quantity.FILL_FRACTION, "nivel", "level");
        reading(Quantity.ITEM_COUNT, "itens", "items");
        reading(Quantity.MACHINE_STATE, "estado", "state");
        reading(Quantity.POSITION, "posicao", "position");
    }

    private Vocabulary() {}

    private static void word(Word w, String pt, String en) {
        WORDS.put(pt, w);
        WORDS.put(en, w);
    }

    private static void face(Face f, String pt, String en) {
        FACES.put(pt, f);
        FACES.put(en, f);
    }

    private static void reading(Quantity q, String pt, String en) {
        READINGS.put(pt, q);
        READINGS.put(en, q);
    }

    static String normalize(String text) {
        return ACCENTS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }

    /** Nulo se nao e palavra reservada. */
    static Word word(String text) {
        return WORDS.get(text);
    }

    static Face face(String text) {
        return FACES.get(text);
    }

    static Quantity reading(String text) {
        return READINGS.get(text);
    }

    static boolean isCommand(String text) {
        return COMMAND_PT.equals(text) || COMMAND_EN.equals(text);
    }
}
