package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.modular.ModuleKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Modulo de maquina grande. Sozinho nao faz nada: quem trabalha e o nucleo ligado a ele. */
public final class ModuleBlock extends Block {
    private final ModuleKind kind;

    public ModuleBlock(ModuleKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public ModuleKind kind() {
        return kind;
    }
}
