package com.mechanica.industrial.electric;

import java.util.Locale;

/** Pecas do motor eletrico montado. Cada uma e um bloco no mundo, com funcao propria. */
public enum MotorPart {
    /** Rotor: uma fila reta deles e o eixo do motor. */
    ROTOR(50.0),
    /** Estator: encosta no rotor pelo lado e segura as bobinas. */
    STATOR(40.0),
    /** Bobina de cobre: encosta num estator; ate duas por estator. Cada uma soma potencia. */
    COIL(15.0),
    /** Carcaca magnetica: fecha o campo; uma a cada quatro estatores. */
    CASING(30.0),
    /** Mancal do motor: segura o rotor. */
    BEARING(8.0),
    /** Inversor: deixa escolher o giro e melhora o rendimento. */
    INVERTER(20.0),
    /** Excitatriz: o motor vira sincrono (giro firme, mais rendimento, mas perde o passo se forcado demais). */
    EXCITER(25.0),
    /** Partida suave: obrigatoria acima de 30 kW. */
    STARTER(12.0),
    /** Ventilador: tira calor das bobinas. */
    FAN(8.0);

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
