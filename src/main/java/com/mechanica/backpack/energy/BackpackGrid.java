package com.mechanica.backpack.energy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * O controlador eletrico da mochila: junta as baterias (a principal do compartimento de energia e as extras dos espacos de
 * melhoria), atende os equipamentos em ordem de prioridade e desliga os ultimos quando falta potencia ou energia.
 *
 * <ul>
 *   <li>Potencia: cada bateria fornece ate o seu limite; somados, e o teto. Pedir mais que o teto e sobrecarga: o controlador
 *   corta os de menor prioridade em vez de forcar as celulas (protecao contra sobrecarga).</li>
 *   <li>Energia: um equipamento so liga se a energia guardada cobre o passo inteiro dele.</li>
 *   <li>Descarga: cada bateria entrega na proporcao da carga, sem passar do proprio limite.</li>
 *   <li>Auxiliar: reserva independente. So entra quando as outras nao bastam; quando elas estao acima da metade, ela recarrega
 *   delas ate a propria velocidade de recarga (distribuicao).</li>
 * </ul>
 */
public final class BackpackGrid {
    private BackpackGrid() {}

    /** Uma bateria ligada ao controlador. */
    public record Cell(BackpackCell type, double charge) {
        public Cell {
            charge = Double.isFinite(charge) ? Math.clamp(charge, 0.0, type.capacity()) : 0.0; // carga estragada vira vazia, nunca infinita
        }
    }

    /** Resultado de um passo: cargas novas (na mesma ordem), o que ficou ligado, potencia e se houve corte por sobrecarga. */
    public record Step(List<Double> charges, double auxCharge, int onMask, double watts, boolean overload) {
        public boolean on(BackpackLoad load) {
            return (onMask & load.bit()) != 0;
        }
    }

    /**
     * Um passo de {@code dt} segundos.
     *
     * @param pool principal e extras
     * @param aux bateria auxiliar, ou nulo
     * @param demand watts pedidos por equipamento (so os que querem ligar)
     * @param order prioridade
     */
    public static Step step(List<Cell> pool, Cell aux, Map<BackpackLoad, Double> demand, List<BackpackLoad> order, double dt) {
        double poolPower = 0.0;
        double poolEnergy = 0.0;
        for (Cell c : pool) {
            if (c.charge() > 0.0) {
                poolPower += c.type().maxOutput();
                poolEnergy += c.charge();
            }
        }
        double auxPower = aux != null && aux.charge() > 0.0 ? aux.type().maxOutput() : 0.0;
        double auxEnergy = aux == null ? 0.0 : aux.charge();
        double power = poolPower + auxPower;
        double energy = poolEnergy + auxEnergy;
        int mask = 0;
        double watts = 0.0;
        boolean overload = false;
        boolean controller = false;
        for (BackpackLoad load : order) {
            Double w = demand.get(load);
            if (w == null || w <= 0.0) {
                continue;
            }
            if (load != BackpackLoad.CONTROLLER && !controller) {
                continue; // sem controlador nada liga
            }
            if (watts + w > power) {
                overload |= energy > 0.0;
                continue;
            }
            if ((watts + w) * dt > energy) {
                continue;
            }
            watts += w;
            mask |= load.bit();
            controller |= load == BackpackLoad.CONTROLLER;
        }
        // descarga: primeiro as baterias normais, na proporcao da carga e sem passar do limite de cada uma
        double need = watts * dt;
        List<Double> charges = new ArrayList<>(pool.size());
        double fromPool = Math.min(need, Math.min(poolEnergy, poolPower * dt));
        double[] take = share(pool, fromPool, dt);
        for (int i = 0; i < pool.size(); i++) {
            charges.add(pool.get(i).charge() - take[i]);
        }
        double auxCharge = auxEnergy - Math.min(auxEnergy, need - sum(take));
        // distribuicao: com as normais acima da metade, a auxiliar recarrega delas
        if (aux != null && dt > 0.0 && auxCharge < aux.type().capacity()) {
            double cap = 0.0;
            double now = 0.0;
            for (int i = 0; i < pool.size(); i++) {
                cap += pool.get(i).type().capacity();
                now += charges.get(i);
            }
            if (cap > 0.0 && now / cap > 0.5) {
                double spare = Math.min(now - 0.5 * cap, aux.type().wants(auxCharge, dt) * dt);
                double[] give = share(cellsWith(pool, charges), spare, dt);
                for (int i = 0; i < pool.size(); i++) {
                    charges.set(i, charges.get(i) - give[i]);
                }
                auxCharge = aux.type().charged(auxCharge, sum(give) / dt, dt);
            }
        }
        return new Step(charges, auxCharge, mask, watts, overload);
    }

    /**
     * Cobra (ou devolve, se negativo) uma energia ja usada: a propulsao gasta tick a tick e acerta aqui. Tira das normais na
     * proporcao da carga e o que faltar da auxiliar; devolvido, entra nas normais na proporcao do espaco livre.
     *
     * @return as cargas novas, na ordem, com a auxiliar por ultimo (se houver)
     */
    public static List<Double> drain(List<Cell> pool, Cell aux, double joules) {
        List<Double> out = new ArrayList<>(pool.size() + 1);
        double[] take = new double[pool.size()];
        if (joules > 0.0) {
            take = share(pool, joules, 1.0e9);
        } else if (joules < 0.0) {
            double room = 0.0;
            for (Cell c : pool) {
                room += c.type().capacity() - c.charge();
            }
            for (int i = 0; i < pool.size() && room > 0.0; i++) {
                take[i] = joules * (pool.get(i).type().capacity() - pool.get(i).charge()) / room; // negativo: entra carga
            }
        }
        for (int i = 0; i < pool.size(); i++) {
            out.add(Math.clamp(pool.get(i).charge() - take[i], 0.0, pool.get(i).type().capacity()));
        }
        if (aux != null) {
            double left = joules > 0.0 ? joules - sum(take) : 0.0;
            out.add(Math.max(0.0, aux.charge() - left));
        }
        return out;
    }

    private static List<Cell> cellsWith(List<Cell> pool, List<Double> charges) {
        List<Cell> out = new ArrayList<>(pool.size());
        for (int i = 0; i < pool.size(); i++) {
            out.add(new Cell(pool.get(i).type(), charges.get(i)));
        }
        return out;
    }

    /** Reparte {@code total} J entre as baterias na proporcao da carga, sem passar do limite de cada uma no passo. */
    static double[] share(List<Cell> cells, double total, double dt) {
        double[] out = new double[cells.size()];
        double left = total;
        for (int round = 0; round < 4 && left > 1e-9; round++) {
            double weight = 0.0;
            for (int i = 0; i < cells.size(); i++) {
                if (room(cells.get(i), out[i], dt) > 1e-9) {
                    weight += cells.get(i).charge() - out[i];
                }
            }
            if (weight <= 0.0) {
                break;
            }
            double given = 0.0;
            for (int i = 0; i < cells.size(); i++) {
                double r = room(cells.get(i), out[i], dt);
                if (r > 1e-9) {
                    double t = Math.min(r, left * (cells.get(i).charge() - out[i]) / weight);
                    out[i] += t;
                    given += t;
                }
            }
            left -= given;
        }
        return out;
    }

    private static double room(Cell c, double taken, double dt) {
        return Math.min(c.charge() - taken, c.type().maxOutput() * dt - taken);
    }

    private static double sum(double[] a) {
        double s = 0.0;
        for (double v : a) {
            s += v;
        }
        return s;
    }

    /** Pedido de cada equipamento com estas escolhas; {@code dark} para a lanterna automatica. */
    public static Map<BackpackLoad, Double> demand(BackpackSettings s, boolean hasLantern, boolean hasMagnet, boolean dark) {
        Map<BackpackLoad, Double> out = new EnumMap<>(BackpackLoad.class);
        out.put(BackpackLoad.CONTROLLER, BackpackLoad.CONTROLLER_WATTS);
        if (hasLantern && (s.lantern() == BackpackSettings.ON || s.lantern() == BackpackSettings.AUTO && dark)) {
            out.put(BackpackLoad.LANTERN, BackpackLoad.lanternWatts(s.lanternLevel()));
        }
        if (hasMagnet && s.magnet()) {
            out.put(BackpackLoad.MAGNET, BackpackLoad.magnetWatts(s.magnetRadius()));
        }
        return out;
    }
}
