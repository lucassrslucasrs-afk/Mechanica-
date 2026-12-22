package com.mechanica.structures.assembly;

import com.mechanica.structures.selection.StructureSelection;

/**
 * @param selection selecao refeita no momento da montagem
 * @param structure estrutura montada; em {@link Status#PARTIAL}, so os blocos que nao puderam voltar ao mundo; nula nos
 *                  demais casos
 * @param failure descricao tecnica do erro, para o log; nula se nao houve
 */
public record AssemblyResult<B>(Status status, StructureSelection selection, AssembledStructure<B> structure, String failure) {
    public enum Status {
        ASSEMBLED,
        /** A selecao tem problemas que impedem a montagem. */
        INVALID,
        /** Algo mudou desde a previa: mostrar a nova e pedir confirmacao. */
        CHANGED,
        /** Erro no meio; o mundo foi recomposto. */
        ROLLED_BACK,
        /** Erro no meio e parte nao pode ser recomposta: {@code structure} guarda esses blocos e deve ser preservada. */
        PARTIAL
    }
}
