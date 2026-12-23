package com.mechanica.industrial.metallurgy;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Metais num recipiente, todos na mesma temperatura. Cada um derrete no proprio ponto de fusao: ali a temperatura para de
 * subir ate o calor latente ser pago. A conta de energia e exata nos dois sentidos.
 */
public final class MetalCharge {
    /** Menos que isso (kg) e sobra de arredondamento. */
    private static final double DUST = 1.0e-9;
    private static final double MIN_KELVIN = 1.0;

    /** Um metal no recipiente. */
    public record Portion(double kilograms, double meltedKilograms) {
        public Portion {
            if (!(kilograms >= 0.0) || !Double.isFinite(kilograms) || !(meltedKilograms >= 0.0 && meltedKilograms <= kilograms)) {
                throw new IllegalArgumentException("Porcao invalida: " + kilograms + ", " + meltedKilograms);
            }
        }
    }

    private static final class Part {
        final MeltProperties properties;
        double mass;
        double melted;

        Part(MeltProperties properties) {
            this.properties = properties;
        }
    }

    private final double vesselCapacity;
    private final Function<String, MeltProperties> materials;
    private final TreeMap<String, Part> parts = new TreeMap<>();
    private double kelvin;

    /**
     * @param vesselCapacityJPerK capacidade termica do proprio recipiente
     * @param materials propriedades por id de material
     */
    public MetalCharge(double vesselCapacityJPerK, double kelvin, Function<String, MeltProperties> materials) {
        if (!(vesselCapacityJPerK > 0.0) || !(kelvin > 0.0) || !Double.isFinite(vesselCapacityJPerK + kelvin)) {
            throw new IllegalArgumentException("Recipiente invalido");
        }
        this.vesselCapacity = vesselCapacityJPerK;
        this.kelvin = kelvin;
        this.materials = materials;
    }

    // ---------- leitura ----------

    public double kelvin() {
        return kelvin;
    }

    public double totalKilograms() {
        return parts.values().stream().mapToDouble(p -> p.mass).sum();
    }

    public double kilograms(String id) {
        Part p = parts.get(id);
        return p == null ? 0.0 : p.mass;
    }

    public double meltedKilograms(String id) {
        Part p = parts.get(id);
        return p == null ? 0.0 : p.melted;
    }

    /** Conteudo, para salvar e mostrar. */
    public Map<String, Portion> contents() {
        TreeMap<String, Portion> out = new TreeMap<>();
        parts.forEach((id, p) -> out.put(id, new Portion(p.mass, p.melted)));
        return out;
    }

    /** Capacidade termica atual, com o recipiente (J/K). */
    public double capacity() {
        double c = vesselCapacity;
        for (Part p : parts.values()) {
            c += p.mass * p.properties.specificHeat();
        }
        return c;
    }

    /** Maior ponto de fusao entre os metais presentes; 0 se nao ha nenhum. */
    public double highestMeltingPoint() {
        return parts.values().stream().filter(p -> p.properties.melts()).mapToDouble(p -> p.properties.meltingKelvin()).max().orElse(0.0);
    }

    /** Calor contido em relacao a 0 K, solido (J). */
    public double enthalpy() {
        double h = capacity() * kelvin;
        for (Part p : parts.values()) {
            h += p.melted * p.properties.latentHeat();
        }
        return h;
    }

    // ---------- materia ----------

    /** Poe material solido; ele esfria o que ja esta la. */
    public void add(String id, double kilograms, double atKelvin) {
        if (!(kilograms > 0.0) || !Double.isFinite(kilograms) || !(atKelvin > 0.0)) {
            throw new IllegalArgumentException("Material invalido: " + kilograms + " kg");
        }
        Part p = part(id);
        p.mass += kilograms;
        heat(kilograms * p.properties.specificHeat() * (atKelvin - kelvin));
    }

    /** Recoloca um conteudo salvo, na temperatura atual e sem troca de calor. */
    public void restore(String id, Portion saved) {
        if (saved.kilograms() > DUST) {
            Part p = part(id);
            p.mass += saved.kilograms();
            p.melted += p.properties.melts() ? saved.meltedKilograms() : 0.0;
        }
    }

    private Part part(String id) {
        return parts.computeIfAbsent(id, k -> {
            MeltProperties m = materials.apply(k);
            if (m == null) {
                throw new IllegalArgumentException("Material desconhecido: " + k);
            }
            return new Part(m);
        });
    }

    /** Recebe metal liquido na temperatura dada. */
    public void pourIn(String id, double kilograms, double atKelvin) {
        Part p = part(id);
        if (!p.properties.melts() || !(kilograms > 0.0) || !Double.isFinite(kilograms) || !(atKelvin > 0.0)) {
            throw new IllegalArgumentException("Metal liquido invalido: " + id);
        }
        p.mass += kilograms;
        p.melted += kilograms;
        heat(kilograms * p.properties.specificHeat() * (atKelvin - kelvin));
    }

    /** Tira metal liquido; retorna quanto saiu (kg). A temperatura nao muda. */
    public double pourOut(String id, double kilograms) {
        Part p = parts.get(id);
        if (p == null || !(kilograms > 0.0)) {
            return 0.0;
        }
        double out = Math.min(kilograms, p.melted);
        p.mass -= out;
        p.melted -= out;
        clean();
        return out;
    }

    /** Retira tudo, como ao desmoldar. */
    public void empty() {
        parts.clear();
    }

    private void clean() {
        parts.values().removeIf(p -> p.mass <= DUST);
        parts.values().forEach(p -> p.melted = Math.clamp(p.melted, 0.0, p.mass));
    }

    // ---------- calor ----------

    /** Entrega (ou retira, se negativo) calor em joules. */
    public void heat(double joules) {
        if (!Double.isFinite(joules)) {
            throw new IllegalArgumentException("Calor nao finito");
        }
        double left = joules;
        // cada volta gasta tudo ou passa por um ponto de fusao: termina
        while (left > 0.0) {
            Part next = null;
            for (Part p : parts.values()) {
                if (p.properties.melts() && p.melted < p.mass && (next == null || p.properties.meltingKelvin() < next.properties.meltingKelvin())) {
                    next = p;
                }
            }
            left = next == null ? warm(left, Double.POSITIVE_INFINITY) : kelvin < next.properties.meltingKelvin()
                    ? warm(left, next.properties.meltingKelvin()) : melt(next, left);
        }
        while (left < 0.0) {
            Part next = null;
            for (Part p : parts.values()) {
                if (p.melted > 0.0 && (next == null || p.properties.meltingKelvin() > next.properties.meltingKelvin())) {
                    next = p;
                }
            }
            left = next == null ? -cool(-left, MIN_KELVIN, true) : kelvin > next.properties.meltingKelvin()
                    ? -cool(-left, next.properties.meltingKelvin(), false) : -freeze(next, -left);
        }
    }

    /** Aquece ate {@code limit}; retorna o calor que sobrou. */
    private double warm(double joules, double limit) {
        double needed = capacity() * (limit - kelvin);
        if (joules < needed) {
            kelvin += joules / capacity();
            return 0.0;
        }
        kelvin = limit;
        return joules - needed;
    }

    private double cool(double joules, double limit, boolean floor) {
        double available = capacity() * (kelvin - limit);
        if (joules < available) {
            kelvin -= joules / capacity();
            return 0.0;
        }
        kelvin = Math.min(kelvin, limit);
        return floor ? 0.0 : joules - Math.max(0.0, available);
    }

    private static double melt(Part p, double joules) {
        double needed = (p.mass - p.melted) * p.properties.latentHeat();
        if (joules < needed) {
            p.melted += joules / p.properties.latentHeat();
            return 0.0;
        }
        p.melted = p.mass;
        return joules - needed;
    }

    private static double freeze(Part p, double joules) {
        double available = p.melted * p.properties.latentHeat();
        if (joules < available) {
            p.melted -= joules / p.properties.latentHeat();
            return 0.0;
        }
        p.melted = 0.0;
        return joules - available;
    }

    // ---------- ligas ----------

    /** Verdadeiro se ha pelo menos um pouco de cada ingrediente, mesmo que ainda frio. */
    public boolean holdsIngredients(Alloy alloy) {
        return alloy.parts().keySet().stream().allMatch(id -> kilograms(id) > DUST);
    }

    /**
     * Forma liga com o que ja esta liquido (os que nao derretem so precisam estar presentes).
     *
     * @return massa formada (kg)
     */
    public double react(Alloy alloy, double seconds) {
        if (kelvin < alloy.minKelvin()) {
            return 0.0;
        }
        double made = alloy.rateKgPerS() * seconds;
        for (Map.Entry<String, Double> e : alloy.parts().entrySet()) {
            Part p = parts.get(e.getKey());
            if (p == null) {
                return 0.0;
            }
            made = Math.min(made, (p.properties.melts() ? p.melted : p.mass) / e.getValue());
        }
        if (!(made > DUST)) {
            return 0.0;
        }
        double before = enthalpy();
        for (Map.Entry<String, Double> e : alloy.parts().entrySet()) {
            Part p = parts.get(e.getKey());
            double used = made * e.getValue();
            p.mass = Math.max(0.0, p.mass - used);
            p.melted = p.properties.melts() ? Math.max(0.0, p.melted - used) : 0.0;
        }
        clean();
        Part result = part(alloy.result());
        result.mass += made;
        result.melted += made;
        heat(before - enthalpy()); // energia se conserva: a temperatura absorve a diferenca
        return made;
    }
}
