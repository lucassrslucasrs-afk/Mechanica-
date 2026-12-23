package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Maquina de processamento mecanico (Modulo 37). */
public final class ProcessingBlockEntity extends BatchMachineBlockEntity {
    public ProcessingBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.PROCESSING.get(), pos, blockState, kind(blockState).spec(), kind(blockState).ratedOmega(),
                ProcessKind.INPUT_SLOTS, ProcessKind.OUTPUT_SLOTS, 0);
    }

    private static ProcessKind kind(BlockState state) {
        return ((ProcessingBlock) state.getBlock()).kind();
    }

    private ProcessBook book() {
        return ProcessBook.of(level.registryAccess());
    }

    @Override
    List<Recipe> recipes() {
        return book().recipes(kind(getBlockState()));
    }

    @Override
    MachineWork.Job job(Recipe recipe) {
        return book().job(recipe.id());
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.MECHANICAL_PROCESSING.get();
    }
}
