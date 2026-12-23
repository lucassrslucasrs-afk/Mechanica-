package com.mechanica.industrial.metallurgy;

import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.Firebox;
import com.mechanica.thermal.combustion.FireboxControl;
import com.mechanica.thermal.combustion.FireboxSpec;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStatus;
import com.mechanica.thermal.combustion.FuelSupply;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Fundicao: cadinho sobre uma fornalha. Os gases que saem aquecem o ar que entra, o que deixa a chama quente o bastante
 * para derreter ferro. So queima enquanto ha metal para esquentar.
 */
public final class Foundry {
    /** Massa que cabe no cadinho (kg): cerca de 18 lingotes de ferro. */
    public static final double MAX_KILOGRAMS = 16.0;
    private static final double VESSEL_CAPACITY = 4_000.0;
    private static final double LOSS_W_PER_K = 4.0;
    /** Parte da diferenca de temperatura que o ar de entrada recupera dos gases de saida. */
    private static final double AIR_PREHEAT = 0.5;
    /** Quanto acima do ponto de fusao o banho e mantido (K). */
    private static final double SUPERHEAT = 80.0;
    private static final double MAX_KELVIN = 2_300.0;
    private static final FireboxSpec FIREBOX = FireboxSpec.withAirRatio(150_000.0, 1.2, 160.0, MAX_KELVIN);

    private final MetalCharge charge;
    private final Firebox firebox;
    private FireboxStatus status = FireboxStatus.OFF;
    private boolean reacting;

    public Foundry(MetalCharge charge, FireboxState fire) {
        this.charge = charge;
        this.firebox = new Firebox(FIREBOX, fire);
    }

    /** Cadinho vazio com a massa termica certa. */
    public static MetalCharge crucible(double kelvin, Function<String, MeltProperties> materials) {
        return new MetalCharge(VESSEL_CAPACITY, kelvin, materials);
    }

    public MetalCharge charge() {
        return charge;
    }

    public FireboxState fireState() {
        return firebox.state();
    }

    public FireboxStatus fireStatus() {
        return status;
    }

    /** Verdadeiro se ha liga se formando ou por formar: ainda nao e hora de vazar. */
    public boolean reacting() {
        return reacting;
    }

    public boolean fits(double kilograms) {
        return charge.totalKilograms() + kilograms <= MAX_KILOGRAMS;
    }

    /** Temperatura em que o banho e mantido; 0 sem metal. */
    public double targetKelvin(List<Alloy> alloys) {
        double target = charge.highestMeltingPoint();
        for (Alloy a : alloys) {
            if (charge.holdsIngredients(a)) {
                target = Math.max(target, a.minKelvin());
            }
        }
        return target == 0.0 ? 0.0 : target + SUPERHEAT;
    }

    /**
     * @param on chave da maquina
     * @return calor que chegou ao cadinho e combustivel gasto
     */
    public CombustionStep tick(boolean on, FuelSupply fuel, List<Alloy> alloys, double ambientKelvin, double seconds) {
        boolean wanted = on && charge.kelvin() < targetKelvin(alloys);
        double air = ambientKelvin + AIR_PREHEAT * Math.max(0.0, charge.kelvin() - ambientKelvin);
        CombustionStep step = firebox.step(seconds, charge.kelvin(), charge.capacity(), wanted ? FireboxControl.FULL : FireboxControl.OFF, fuel, air);
        status = step.status();
        double loss = charge.capacity() * (charge.kelvin() - ambientKelvin) * -Math.expm1(-LOSS_W_PER_K * seconds / charge.capacity());
        charge.heat(step.deliveredJoules() - loss);
        reacting = false;
        for (Alloy a : alloys) {
            charge.react(a, seconds);
            reacting |= charge.holdsIngredients(a);
        }
        return step;
    }

    /** Metal liquido mais abundante entre os que {@code wanted} aceita; vazio se nada pode vazar. */
    public Optional<String> pourable(Predicate<String> wanted) {
        return reacting ? Optional.empty() : charge.contents().entrySet().stream()
                .filter(e -> e.getValue().meltedKilograms() > 0.0 && wanted.test(e.getKey()))
                .max(Map.Entry.comparingByValue((a, b) -> Double.compare(a.meltedKilograms(), b.meltedKilograms()))).map(Map.Entry::getKey);
    }
}
