package com.mechanica.fluid;

/**
 * Leitura de um no.
 *
 * @param pressurePa pressao absoluta na base (Pa)
 * @param levelMeters altura do liquido (0 em gases e juncoes)
 * @param fillFraction fracao do volume ocupada pelo liquido; em gases, pressao / pressao maxima
 * @param overpressure verdadeiro se passou da pressao maxima do reservatorio
 * @param temperatureInRange falso se o fluido deveria ter mudado de fase ou se degradado
 */
public record TankState(double massKg, double kelvin, double pressurePa, double levelMeters, double fillFraction,
                        boolean overpressure, boolean temperatureInRange) {}
