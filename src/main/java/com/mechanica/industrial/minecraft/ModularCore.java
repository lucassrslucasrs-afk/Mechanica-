package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.modular.ModularBlueprint;
import com.mechanica.industrial.modular.ModularLayout;
import com.mechanica.industrial.modular.ModuleKind;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

/** Vigia os modulos ligados a um nucleo. Refaz a busca de tempos em tempos: modulos sao blocos comuns e nao avisam. */
final class ModularCore {
    /** Ticks entre buscas. */
    private static final int INTERVAL = 20;

    private final ModularBlueprint blueprint;
    private ModularLayout layout;
    private int wait;

    ModularCore(ModularBlueprint blueprint) {
        this.blueprint = blueprint;
        this.layout = ModularLayout.empty(blueprint);
    }

    ModularLayout layout() {
        return layout;
    }

    /**
     * @param motion como giram as turbinas e transmissoes ligadas ao nucleo
     * @return verdadeiro se os modulos mudaram desde a ultima vez
     */
    boolean refresh(ServerLevel level, BlockPos pos, MotionSource motion) {
        if (wait-- > 0) {
            return false;
        }
        wait = INTERVAL - 1;
        Set<BlockPos> rotors = new HashSet<>();
        Optional<ModularLayout> now = ModularLayout.scan(blueprint, LevelStructureView.toGridPos(pos), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!level.isLoaded(at)) {
                return null; // parte da maquina fora de alcance: vale o ultimo resultado
            }
            Block block = level.getBlockState(at).getBlock();
            if (block instanceof RotorModuleBlock) {
                rotors.add(at);
            }
            return block instanceof ModuleBlock m ? Optional.of(new ModularLayout.Cell(m.kind()))
                    : block instanceof ModularBlock ? Optional.of(ModularLayout.Cell.CONTROLLER) : Optional.empty();
        });
        if (now.isEmpty()) {
            return false;
        }
        LevelMotion.get(level).follow(pos, rotors, motion);
        if (now.get().equals(layout)) {
            return false;
        }
        layout = now.get();
        return true;
    }

    /** Problemas da montagem ou, se esta tudo certo, os modulos. */
    Component describe() {
        MutableComponent text = Component.empty();
        String separator = "";
        if (!layout.valid()) {
            for (ModularLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.module() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), name(p.module())));
                separator = ", ";
            }
            return text;
        }
        for (ModuleKind k : ModuleKind.values()) {
            if (layout.count(k) > 0) {
                text.append(separator).append(layout.count(k) + "x ").append(name(k));
                separator = ", ";
            }
        }
        return text;
    }

    private static Component name(ModuleKind kind) {
        return Component.translatable("machine.mechanica.module." + kind.name().toLowerCase(Locale.ROOT));
    }
}
