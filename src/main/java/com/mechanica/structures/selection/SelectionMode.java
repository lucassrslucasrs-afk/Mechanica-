package com.mechanica.structures.selection;

/** Como blocos comuns se unem. Cola, metades e apoios valem nos dois modos. */
public enum SelectionMode {
    /**
     * Padrao seguro: so o chassi une os blocos encostados nele. Uma casa ao lado perde no maximo a camada que toca o
     * chassi, e isso aparece como aviso.
     */
    FRAME,
    /** Tudo que se encosta, exceto terreno. Para construcoes isoladas, de preferencia com uma regiao definida. */
    CONNECTED
}
