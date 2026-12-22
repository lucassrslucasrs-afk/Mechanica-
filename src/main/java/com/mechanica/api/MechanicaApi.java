package com.mechanica.api;

/**
 * Versao do contrato publico. Politica: interfaces em {@code com.mechanica.api} so ganham metodos
 * {@code default} dentro do mesmo {@link #API_LEVEL}; remover/alterar assinatura exige novo nivel.
 * Unidades: SI (ver Parte II do plano): W, J, N·m, K, Pa, V, A, RPM para velocidade de rotacao.
 */
public final class MechanicaApi {
    public static final int API_LEVEL = 1;

    private MechanicaApi() {}
}
