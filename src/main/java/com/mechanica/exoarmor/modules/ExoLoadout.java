package com.mechanica.exoarmor.modules;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.mechanics.ExoJoint;
import java.util.EnumMap;
import java.util.Map;

/**
 * Tudo que os modulos e componentes instalados mudam, somado das pecas vestidas. Os sistemas leem daqui; sem nada instalado
 * da exatamente os numeros da MK-I basica ({@link #BASIC}).
 *
 * <p>Os ganhos sao de troca de componente real: um visor de microLED gasta metade de um de LCD; um processador mais novo, ~40%
 * menos; um redutor 1:1,5 da 50% a mais de torque com ~5% de perda; um controle de motor melhor sobe o rendimento de 80% para
 * 86%; um amortecedor maior absorve ~55% a mais.
 */
public record ExoLoadout(Map<ExoPiece, ExoParts> parts, boolean powered) {
    public static final ExoLoadout BASIC = new ExoLoadout(Map.of());

    public ExoLoadout {
        parts = Map.copyOf(parts);
    }

    public ExoLoadout(Map<ExoPiece, ExoParts> parts) {
        this(parts, true);
    }

    /** O mesmo, com os modulos que gastam energia sem ela neste segundo. */
    public ExoLoadout unpowered() {
        return new ExoLoadout(parts, false);
    }

    private ExoParts of(ExoPiece p) {
        return parts.getOrDefault(p, ExoParts.EMPTY);
    }

    private boolean has(ExoUpgrade u) {
        return of(u.piece()).has(u);
    }

    private int count(ExoModule m) {
        return parts.values().stream().mapToInt(p -> p.count(m)).sum();
    }

    public int count(ExoPiece piece, ExoModule m) {
        return of(piece).count(m);
    }

    // ---------- eletronica

    public double processorWatts() {
        return has(ExoUpgrade.PROCESSOR) ? 7.0 : 12.0;
    }

    public double visorWatts() {
        return has(ExoUpgrade.VISOR) ? 3.0 : 6.0;
    }

    /** Alcance da identificacao (blocos). */
    public double idRange() {
        return 24.0 + (has(ExoUpgrade.SENSORS) ? 16.0 : 0.0) + (advancedSensor() ? 24.0 : 0.0);
    }

    public boolean advancedSensor() {
        return powered && count(ExoModule.ADV_SENSOR) > 0;
    }

    /** Consumo fixo dos modulos ligados (W). */
    public double moduleWatts() {
        double w = 0.0;
        for (ExoParts p : parts.values()) {
            for (ExoModule m : p.modules()) {
                w += m.watts();
            }
        }
        return w;
    }

    /** O compartimento reforcado segura a bateria avancada (110 kg); o basico so a basica. */
    public boolean heavyBattery() {
        return has(ExoUpgrade.COMPARTMENT);
    }

    /** Parte a mais do pedido dos motores que a bateria paga, somada a do perfil. */
    public double distributorBonus() {
        return has(ExoUpgrade.DISTRIBUTOR) ? 0.2 : 0.0;
    }

    public double auxCapacity() {
        return count(ExoModule.AUX_BATTERY) * 300_000.0;
    }

    // ---------- recuperacao

    public double landingRegen() {
        return (has(ExoUpgrade.CORE) ? 0.40 : 0.30);
    }

    public double descentRegen() {
        return has(ExoUpgrade.CORE) ? 0.14 : 0.10;
    }

    // ---------- mecanica

    /** Multiplicador do torque nominal da articulacao. */
    public double torque(ExoJoint j) {
        double m = count(j.piece(), ExoModule.MECH_AMPLIFIER) > 0 ? 1.5 : 1.0;
        if (j.piece() == ExoPiece.ARMS && has(ExoUpgrade.ACTUATORS) || (j == ExoJoint.HIP || j == ExoJoint.KNEE) && has(ExoUpgrade.PISTONS)) {
            m *= 1.4;
        }
        return m;
    }

    /** Rendimento do motor das articulacoes da peca. */
    public double motorEfficiency(ExoPiece piece) {
        double base = piece == ExoPiece.LEGGINGS && has(ExoUpgrade.CONTROLLERS) ? 0.86 : 0.80;
        return count(piece, ExoModule.MECH_AMPLIFIER) > 0 ? base * 0.95 : base;
    }

    /** Arrefecimento a mais dos motores (W/K), de cada refrigerador; sem energia so o radiador trabalha (metade). */
    public double extraCooling() {
        return count(ExoModule.COOLER) * (powered ? 4.0 : 2.0);
    }

    /** Quanto a mineracao acelera com os bracos no maximo. */
    public double miningAssist() {
        return has(ExoUpgrade.TOOLS) ? 0.45 : 0.30;
    }

    /** Multiplicador do desgaste dos mecanismos da peca. */
    public double wear(ExoPiece piece) {
        if (piece == ExoPiece.ARMS && has(ExoUpgrade.ARM_STABILIZERS)) {
            return 0.7;
        }
        if ((piece == ExoPiece.BOOTS || piece == ExoPiece.LEGGINGS) && has(ExoUpgrade.SOLES)) {
            return 0.6;
        }
        return 1.0;
    }

    /** Multiplicador da energia que o amortecedor da peca segura. */
    public double damper(ExoPiece piece) {
        double m = 1.0;
        if (piece == ExoPiece.LEGGINGS && has(ExoUpgrade.DAMPERS)) {
            m *= 1.55;
        }
        if (piece == ExoPiece.BOOTS && has(ExoUpgrade.CONTACT_SENSORS)) {
            m *= 1.5; // sabe que vai tocar o chao e pre-carrega a mola
        }
        return m * (1.0 + 0.25 * count(piece, ExoModule.STABILIZER));
    }

    public Map<ExoPiece, Double> dampers() {
        Map<ExoPiece, Double> out = new EnumMap<>(ExoPiece.class);
        for (ExoPiece p : ExoPiece.values()) {
            out.put(p, damper(p));
        }
        return out;
    }

    /** Resistencia a empurrao (0 a 1). */
    public double knockback() {
        return Math.min(0.6, count(ExoModule.STABILIZER) * 0.15);
    }

    // ---------- protecao

    public int plating(ExoPiece piece) {
        return count(piece, ExoModule.PLATING);
    }

    // ---------- propulsao

    /** Propulsores que funcionam (modulo no peitoral, nas botas, e os auxiliares das botas contam meio). */
    public double thrust() {
        return count(ExoModule.THRUSTER) + (has(ExoUpgrade.AUX_THRUSTERS) ? 0.5 : 0.0);
    }

    // ---------- outros

    public double magnetRange() {
        return count(ExoModule.MAGNET) > 0 ? 6.0 : 0.0;
    }

    public boolean autoRepair() {
        return count(ExoModule.AUTO_REPAIR) > 0;
    }

    public double massKg() {
        return parts.values().stream().mapToDouble(ExoParts::massKg).sum();
    }
}
