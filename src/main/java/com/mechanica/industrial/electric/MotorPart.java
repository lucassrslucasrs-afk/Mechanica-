package com.mechanica.industrial.electric;

import java.util.Locale;

/** Pecas do motor eletrico montado. Cada uma e um bloco no mundo, com funcao propria. */
public enum MotorPart {
    /** Rotor: uma fila reta deles e o eixo do motor. */
    ROTOR(150.0),
    /** Estator: encosta no rotor pelo lado e segura as bobinas. */
    STATOR(110.0),
    /** Bobina de cobre: encosta num estator; ate duas por estator. Cada uma soma potencia. */
    COIL(45.0),
    /** Carcaca magnetica: fecha o campo; uma a cada quatro estatores. */
    CASING(120.0),
    /** Mancal do motor: segura o rotor. */
    BEARING(35.0),
    /** Inversor: deixa escolher o giro e melhora o rendimento. */
    INVERTER(60.0),
    /** Excitatriz: o motor vira sincrono (giro firme, mais rendimento, mas perde o passo se forcado demais). */
    EXCITER(80.0),
    /** Partida suave: obrigatoria acima de 30 kW. */
    STARTER(45.0),
    /** Ventilador: tira calor das bobinas. */
    FAN(40.0);

    private final double massKg;

    MotorPart(double massKg) {
        this.massKg = massKg;
    }

    public double massKg() {
        return massKg;
    }

    public String translationKey() {
        return "motor.mechanica.part." + name().toLowerCase(Locale.ROOT);
    }
}
