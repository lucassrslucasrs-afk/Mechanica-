package com.mechanica.structures.vehicle;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.LiftingSurface;
import java.util.List;

/**
 * Quanto a estrutura de um aviao aguenta. Quem carrega o peso no ar e a asa: cada metro quadrado de asa deitada segura
 * uma massa ate o fator de carga limite. Daí sai o peso maximo de decolagem, a carga util que sobra e o esforco de cada
 * manobra: puxar o manche com o aviao pesado aperta a asa mais que com ele vazio.
 */
public final class AirframeLoad {
    /** Fator de carga que a asa aguenta sem entortar, como num aviao leve de verdade. */
    public static final double LIMIT_G = 3.8;
    /** Massa que cada metro quadrado de asa segura em voo nivelado, com o fator limite de folga (kg/m²). */
    static final double KG_PER_M2 = 200.0;

    private AirframeLoad() {}

    /** Asa principal: perfil curvo e deitada; estabilizador e deriva nao carregam o peso. */
    private static boolean carries(LiftingSurface s, FlightAxes axes) {
        return s.airfoil().zeroLiftAngleRad() != 0.0 && Math.abs(s.up().dot(axes.up())) > 0.5;
    }

    /** Peso maximo de decolagem (kg); zero sem asa. */
    public static double maxTakeoffKg(List<LiftingSurface> wings, FlightAxes axes) {
        return KG_PER_M2 * wings.stream().filter(s -> carries(s, axes)).mapToDouble(LiftingSurface::areaM2).sum();
    }

    /**
     * Esforco na asa: 1 = no fator de carga limite com o peso maximo. Voando nivelado com o peso maximo da 1 / 3,8.
     *
     * @param liftNewtons sustentacao das asas agora, ao longo do "cima" do aviao
     */
    public static double stress(double liftNewtons, double maxTakeoffKg) {
        return maxTakeoffKg <= 0.0 ? 0.0 : Math.abs(liftNewtons) / (LIMIT_G * Constants.STANDARD_GRAVITY * maxTakeoffKg);
    }
}
