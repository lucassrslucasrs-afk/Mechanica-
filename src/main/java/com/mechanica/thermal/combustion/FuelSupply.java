package com.mechanica.thermal.combustion;

import java.util.Optional;

/** De onde a fornalha tira combustivel. {@link #take} so e chamado logo depois de um {@link #peek} nao vazio. */
public interface FuelSupply {
    /** Proximo item, sem consumir. */
    Optional<FuelSpec> peek();

    /** Consome o item visto em {@link #peek}. */
    void take();
}
