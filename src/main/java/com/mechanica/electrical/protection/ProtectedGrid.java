package com.mechanica.electrical.protection;

import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ElectricalNetwork;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rede eletrica com dispositivos de protecao nos cabos. A cada tick: resolve a rede, atualiza cada dispositivo
 * com a corrente do seu cabo, abre os cabos dos que atuaram e re-resolve; as atuacoes instantaneas (curto) em
 * cascata no mesmo tick sao tratadas ate nao haver novas. Um dispositivo com corrente nominal acima da corrente
 * maxima do cabo e rejeitado (nao protegeria o cabo).
 */
public final class ProtectedGrid {
    private static final int MAX_CASCADE = 32;

    private record Key(int a, int b) {
        static Key of(int a, int b) {
            return new Key(Math.min(a, b), Math.max(a, b));
        }
    }

    private final ElectricalNetwork network;
    private final Map<Key, ProtectiveDevice> devices = new LinkedHashMap<>();
    private final Map<Key, CableSpec> cables = new LinkedHashMap<>();
    private final Map<Key, int[]> orientation = new LinkedHashMap<>();

    public ProtectedGrid(ElectricalNetwork network) {
        if (network == null) {
            throw new IllegalArgumentException("network obrigatoria");
        }
        this.network = network;
    }

    public ElectricalNetwork network() {
        return network;
    }

    /** Registra a protecao do cabo (a, b), que deve existir com a especificacao {@code cable}. */
    public void protect(int a, int b, CableSpec cable, ProtectiveDevice device) {
        if (device == null || cable == null) {
            throw new IllegalArgumentException("cable e device obrigatorios");
        }
        if (device.ratingAmperes() > cable.maxCurrentAmperes()) {
            throw new IllegalArgumentException("Dispositivo de " + device.ratingAmperes() + " A nao protege um cabo de "
                    + cable.maxCurrentAmperes() + " A");
        }
        Key k = Key.of(a, b);
        if (devices.containsKey(k)) {
            throw new IllegalArgumentException("Cabo ja protegido: " + a + "-" + b);
        }
        network.cableState(a, b); // lanca se o cabo nao existe (ou ha alteracoes pendentes)
        devices.put(k, device);
        cables.put(k, cable);
        orientation.put(k, new int[] {a, b});
    }

    public ProtectiveDevice device(int a, int b) {
        return devices.get(Key.of(a, b));
    }

    /** Avanca um tick de {@code dt} s. Retorna as atuacoes ocorridas. */
    public List<TripEvent> tick(double dt) {
        if (!(dt > 0.0) || !Double.isFinite(dt)) {
            throw new IllegalArgumentException("dt invalido: " + dt);
        }
        List<TripEvent> events = new ArrayList<>();
        network.solve();
        // 1) le TODAS as correntes do estado resolvido e atualiza os dispositivos; so depois abre os cabos
        //    (abrir um cabo suja a rede e impediria a leitura dos demais)
        List<int[]> toOpen = new ArrayList<>();
        for (Map.Entry<Key, ProtectiveDevice> e : devices.entrySet()) {
            ProtectiveDevice d = e.getValue();
            if (d.isTripped()) {
                continue;
            }
            int[] ab = orientation.get(e.getKey());
            double current = network.cableState(ab[0], ab[1]).currentAmperes();
            if (d.update(current, dt)) {
                toOpen.add(ab);
                events.add(new TripEvent(ab[0], ab[1], current, Math.abs(current) >= instantaneousThreshold(d)));
            }
        }
        // 2) cascata: com cabos abertos a corrente se redistribui; verifica so a atuacao instantanea
        for (int round = 0; !toOpen.isEmpty() && round < MAX_CASCADE; round++) {
            for (int[] ab : toOpen) {
                network.setClosed(ab[0], ab[1], false);
            }
            toOpen = new ArrayList<>();
            network.solve();
            for (Map.Entry<Key, ProtectiveDevice> e : devices.entrySet()) {
                ProtectiveDevice d = e.getValue();
                if (d.isTripped()) {
                    continue;
                }
                int[] ab = orientation.get(e.getKey());
                double current = network.cableState(ab[0], ab[1]).currentAmperes();
                if (d.checkInstantaneous(current)) {
                    toOpen.add(ab);
                    events.add(new TripEvent(ab[0], ab[1], current, true));
                }
            }
        }
        for (int[] ab : toOpen) { // so alcanca se o limite de cascata estourou
            network.setClosed(ab[0], ab[1], false);
        }
        network.solve();
        return events;
    }

    private static double instantaneousThreshold(ProtectiveDevice d) {
        return d instanceof CircuitBreaker cb ? cb.magneticThresholdAmperes() : Double.POSITIVE_INFINITY;
    }

    /** Rearma o disjuntor do cabo e fecha o cabo. Fusiveis: use {@link #replaceFuse}. */
    public void reset(int a, int b) {
        ProtectiveDevice d = requireDevice(a, b);
        d.reset();
        network.setClosed(a, b, true);
    }

    /** Troca o fusivel do cabo e fecha o cabo. */
    public void replaceFuse(int a, int b) {
        ProtectiveDevice d = requireDevice(a, b);
        if (!(d instanceof Fuse f)) {
            throw new IllegalArgumentException("O dispositivo do cabo nao e um fusivel");
        }
        f.replace();
        network.setClosed(a, b, true);
    }

    private ProtectiveDevice requireDevice(int a, int b) {
        ProtectiveDevice d = devices.get(Key.of(a, b));
        if (d == null) {
            throw new IllegalArgumentException("Cabo sem protecao: " + a + "-" + b);
        }
        return d;
    }
}
