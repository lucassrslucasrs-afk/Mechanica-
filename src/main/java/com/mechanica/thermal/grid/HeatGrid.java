package com.mechanica.thermal.grid;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.transfer.HeatTransferMath;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Condutores e aquecedores de um mundo. Cada par troca o calor exato do intervalo, um par de cada vez: a energia fecha e a
 * temperatura nunca passa do ponto, por maior que seja o passo.
 */
public final class HeatGrid {
    /** Diz o que ha do outro lado de uma face; nulo se nada. */
    public interface Surroundings {
        HeatPort port(GridPos cell, Face side);
    }

    /**
     * @param capacityJPerK quanto calor cabe
     * @param conductanceWPerK do centro ate cada face
     * @param lossWPerK para o ar
     */
    public record Cell(double capacityJPerK, double conductanceWPerK, double lossWPerK) {}

    private static final class Entry {
        final Cell cell;
        double kelvin;
        double watts;

        Entry(Cell cell, double kelvin) {
            this.cell = cell;
            this.kelvin = kelvin;
        }
    }

    private static final Face[] FORWARD = {Face.UP, Face.SOUTH, Face.EAST};

    private final int maxCells;
    private final Map<GridPos, Entry> entries = new LinkedHashMap<>();

    public HeatGrid(int maxCells) {
        this.maxCells = maxCells;
    }

    public boolean add(GridPos pos, Cell cell, double kelvin) {
        if (!entries.containsKey(pos) && entries.size() >= maxCells) {
            return false;
        }
        entries.put(pos, new Entry(cell, kelvin));
        return true;
    }

    public void remove(GridPos pos) {
        entries.remove(pos);
    }

    public int size() {
        return entries.size();
    }

    /** Temperatura (K); NaN se nao ha nada ali. */
    public double kelvin(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null ? Double.NaN : e.kelvin;
    }

    /** Potencia de um aquecedor (W). */
    public void setPower(GridPos pos, double watts) {
        Entry e = entries.get(pos);
        if (e != null) {
            e.watts = watts;
        }
    }

    public void advance(double seconds, double ambientKelvin, Surroundings around) {
        entries.forEach((pos, e) -> {
            double decay = Math.exp(-e.cell.lossWPerK * seconds / e.cell.capacityJPerK);
            e.kelvin = ambientKelvin + (e.kelvin - ambientKelvin) * decay + e.watts * seconds / e.cell.capacityJPerK;
            for (Face f : FORWARD) {
                Entry other = entries.get(pos.relative(f));
                if (other != null) {
                    double through = e.cell.conductanceWPerK * other.cell.conductanceWPerK / (e.cell.conductanceWPerK + other.cell.conductanceWPerK);
                    double joules = HeatTransferMath.twoBodyExchange(e.cell.capacityJPerK, e.kelvin, other.cell.capacityJPerK, other.kelvin, through, seconds);
                    e.kelvin -= joules / e.cell.capacityJPerK;
                    other.kelvin += joules / other.cell.capacityJPerK;
                }
            }
            for (Face f : Face.values()) {
                HeatPort port = entries.containsKey(pos.relative(f)) ? null : around.port(pos, f);
                if (port != null && (e.kelvin < port.kelvin() || port.wantsHeat())) {
                    double joules = HeatTransferMath.twoBodyExchange(e.cell.capacityJPerK, e.kelvin, port.heatCapacity(), port.kelvin(),
                            e.cell.conductanceWPerK, seconds);
                    port.addHeat(joules);
                    e.kelvin -= joules / e.cell.capacityJPerK;
                }
            }
        });
    }
}
