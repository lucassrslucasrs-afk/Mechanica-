package com.mechanica.industrial.minecraft;

/** Peca que, num veiculo, patina acima de certo torque na entrada. */
public interface TorqueRated {
    /** N m; infinito se nao ha limite. */
    double inputNm();
}
