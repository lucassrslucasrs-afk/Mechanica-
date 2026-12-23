package com.mechanica.structures.vehicle;

import java.util.Arrays;
import java.util.List;
import org.joml.Vector3dc;

/**
 * Divide os pedidos de empuxo e de giro entre os motores. Serve para helices lado a lado, rotores em sentidos opostos e
 * rotor de cauda sem saber qual e o caso: tudo sai do torque que cada motor faz.
 */
final class ThrustAllocator {
    private ThrustAllocator() {}

    /**
     * @param thrust fracao para os motores de avanco
     * @param lift fracao para os de sustentacao
     * @param yawTorque torque desejado em torno de {@code down} (N·m); NaN = nao controlar
     */
    static double[] allocate(List<Engine> engines, Vector3dc center, Vector3dc down, double density, double thrust, double lift,
                             double yawTorque) {
        int n = engines.size();
        double[] demand = new double[n];
        double[] torque = new double[n];
        double produced = 0.0;
        for (int i = 0; i < n; i++) {
            Engine e = engines.get(i);
            demand[i] = switch (e.duty()) {
                case THRUST -> thrust;
                case LIFT -> lift;
                case YAW -> 0.0;
            };
            torque[i] = e.fullTorque(center, density).dot(down);
            produced += demand[i] * torque[i];
        }
        if (Double.isNaN(yawTorque)) {
            return demand;
        }
        // em cada grupo so vale a diferenca entre os motores, para girar sem mudar o empuxo total
        double[] steer = torque.clone();
        for (Engine.Duty duty : new Engine.Duty[] {Engine.Duty.THRUST, Engine.Duty.LIFT}) {
            double mean = 0.0;
            int count = 0;
            for (int i = 0; i < n; i++) {
                if (engines.get(i).duty() == duty) {
                    mean += torque[i];
                    count++;
                }
            }
            for (int i = 0; i < n; i++) {
                if (engines.get(i).duty() == duty) {
                    steer[i] -= mean / count;
                }
            }
        }
        double authority = 0.0;
        for (int i = 0; i < n; i++) {
            authority += torque[i] * steer[i];
        }
        double scale = Arrays.stream(torque).map(Math::abs).max().orElse(0.0);
        if (authority > 1.0e-9 * scale * scale) {
            for (int i = 0; i < n; i++) {
                demand[i] = Math.clamp(demand[i] + (yawTorque - produced) * steer[i] / authority, -1.0, 1.0);
            }
        }
        return demand;
    }
}
