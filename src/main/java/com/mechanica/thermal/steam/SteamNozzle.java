package com.mechanica.thermal.steam;

/**
 * Propulsor a jato de vapor: a reacao do vapor que sai em alta velocidade. Simples e leve, mas gasta muita agua e energia
 * em baixa velocidade.
 *
 * @param throatAreaM2 area da garganta
 * @param efficiency fracao da expansao ideal que vira velocidade, em (0, 1]
 */
public record SteamNozzle(double throatAreaM2, double efficiency) {
    /**
     * @param thrustNewtons empuxo medio no intervalo
     * @param exhaust vapor que saiu
     * @param exhaustSpeed velocidade media do jato (m/s)
     */
    public record Jet(double thrustNewtons, SteamFlow exhaust, double exhaustSpeed) {}

    public SteamNozzle {
        SteamMath.requirePositive(throatAreaM2, "throatAreaM2");
        if (!(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("efficiency deve estar em (0, 1]: " + efficiency);
        }
    }

    /** @param outsidePa pressao do ar em volta @param throttle abertura de 0 a 1 */
    public Jet fire(SteamVessel boiler, double outsidePa, double throttle, double seconds) {
        SteamMath.requirePositive(seconds, "seconds");
        SteamMath.requirePositive(outsidePa, "outsidePa");
        if (!(throttle >= 0.0 && throttle <= 1.0)) {
            throw new IllegalArgumentException("throttle deve estar em [0, 1]: " + throttle);
        }
        int steps = (int) Math.ceil(seconds / SteamVessel.MAX_STEP_SECONDS);
        double dt = seconds / steps;
        double impulse = 0.0;
        double kilograms = 0.0;
        double joules = 0.0;
        for (int i = 0; i < steps; i++) {
            double p = boiler.pressure();
            double t = boiler.kelvin();
            double speed = Math.sqrt(2.0 * efficiency * SteamMath.isentropicDrop(p, t, outsidePa));
            SteamFlow f = boiler.takeVapor(SteamMath.orificeFlow(throttle * throatAreaM2, p, t, outsidePa) * dt);
            impulse += f.massKg() * speed;
            kilograms += f.massKg();
            joules += f.joules();
        }
        return kilograms == 0.0 ? new Jet(0.0, SteamFlow.NONE, 0.0)
                : new Jet(impulse / seconds, new SteamFlow(kilograms, joules / kilograms), impulse / kilograms);
    }
}
