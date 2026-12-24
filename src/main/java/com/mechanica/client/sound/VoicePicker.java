package com.mechanica.client.sound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Escolhe quem toca: de cada som, so as fontes mais perto. Uma fabrica inteira nao pode ocupar todos os canais do jogo. */
final class VoicePicker {
    /** Quem ja toca parece mais perto do que esta, para duas fontes na mesma distancia nao ficarem se revezando. */
    private static final double STAY = 0.75;

    /**
     * @param key a mesma fonte tem sempre a mesma chave
     * @param distance ate quem ouve (blocos)
     */
    record Source(Object key, Noise noise, double x, double y, double z, double rate, double distance) {}

    private VoicePicker() {}

    /** @param playing chaves das que ja tocam */
    static List<Source> pick(List<Source> sources, Set<Object> playing) {
        Map<Noise, List<Source>> byNoise = new EnumMap<>(Noise.class);
        for (Source s : sources) {
            if (s.distance() <= s.noise().range() && s.noise().volume(s.rate()) > 0.0) {
                byNoise.computeIfAbsent(s.noise(), n -> new ArrayList<>()).add(s);
            }
        }
        List<Source> out = new ArrayList<>();
        byNoise.forEach((noise, all) -> {
            all.sort(Comparator.comparingDouble(s -> s.distance() * (playing.contains(s.key()) ? STAY : 1.0)));
            out.addAll(all.subList(0, Math.min(all.size(), noise.voices())));
        });
        return out;
    }
}
