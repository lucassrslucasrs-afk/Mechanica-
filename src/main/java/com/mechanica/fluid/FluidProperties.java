package com.mechanica.fluid;

import com.mechanica.physics.Constants;

/**
 * Propriedades de um fluido, constantes com a temperatura.
 *
 * @param density kg/m³; so para liquidos (0 em gases)
 * @param molarMass kg/mol; so para gases (0 em liquidos)
 * @param viscosity viscosidade dinamica (Pa·s)
 * @param specificHeat J/(kg·K)
 * @param minKelvin abaixo disso o fluido solidificaria ou condensaria
 * @param maxKelvin acima disso o fluido ferveria ou se degradaria
 */
public record FluidProperties(FluidPhase phase, double density, double molarMass, double viscosity,
                              double specificHeat, double minKelvin, double maxKelvin) {
    public FluidProperties {
        if (phase == null) {
            throw new IllegalArgumentException("phase obrigatoria");
        }
        if (phase == FluidPhase.LIQUID) {
            FluidChecks.positive(density, "density");
        } else {
            FluidChecks.positive(molarMass, "molarMass");
        }
        if ((phase == FluidPhase.LIQUID ? molarMass : density) != 0.0) {
            throw new IllegalArgumentException("Liquido usa density; gas usa molarMass");
        }
        FluidChecks.positive(viscosity, "viscosity");
        FluidChecks.positive(specificHeat, "specificHeat");
        FluidChecks.positive(minKelvin, "minKelvin");
        FluidChecks.positive(maxKelvin, "maxKelvin");
        if (minKelvin >= maxKelvin) {
            throw new IllegalArgumentException("minKelvin deve ser < maxKelvin");
        }
    }

    public boolean isGas() {
        return phase == FluidPhase.GAS;
    }

    /** Constante especifica do gas R/M (J/(kg·K)). */
    public double specificGasConstant() {
        if (!isGas()) {
            throw new IllegalStateException("So gases tem constante especifica");
        }
        return Constants.GAS_CONSTANT / molarMass;
    }

    /** Densidade (kg/m³) na pressao absoluta e temperatura dadas; constante em liquidos. */
    public double densityAt(double pressurePa, double kelvin) {
        return isGas() ? pressurePa / (specificGasConstant() * kelvin) : density;
    }

    public boolean withinRange(double kelvin) {
        return kelvin >= minKelvin && kelvin <= maxKelvin;
    }
}
