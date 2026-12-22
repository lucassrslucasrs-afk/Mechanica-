package com.mechanica.structures.minecraft;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Copia de um bloco.
 *
 * @param data dados da block entity (com o id, sem a posicao); nulo se nao tem
 */
public record BlockSnapshot(BlockState state, CompoundTag data) {}
