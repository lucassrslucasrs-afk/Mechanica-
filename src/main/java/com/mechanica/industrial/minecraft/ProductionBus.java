package com.mechanica.industrial.minecraft;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** As maquinas avisam aqui o que gastam e o que fazem, sem saber quem escuta. */
public final class ProductionBus {
    /** Quem acompanha a producao. */
    public interface Listener {
        void consumed(BlockPos machine, ItemStack stack);

        void produced(BlockPos machine, ItemStack stack);
    }

    private static final Map<ServerLevel, List<Listener>> LISTENERS = new WeakHashMap<>();

    private ProductionBus() {}

    public static void listen(ServerLevel level, Listener listener) {
        List<Listener> list = LISTENERS.computeIfAbsent(level, l -> new CopyOnWriteArrayList<>());
        if (!list.contains(listener)) {
            list.add(listener);
        }
    }

    public static void stop(ServerLevel level, Listener listener) {
        List<Listener> list = LISTENERS.get(level);
        if (list != null) {
            list.remove(listener);
        }
    }

    static void forget(ServerLevel level) {
        LISTENERS.remove(level);
    }

    static void consumed(Level level, BlockPos machine, ItemStack stack) {
        if (level instanceof ServerLevel server && !stack.isEmpty()) {
            LISTENERS.getOrDefault(server, List.of()).forEach(l -> l.consumed(machine, stack));
        }
    }

    static void produced(Level level, BlockPos machine, ItemStack stack) {
        if (level instanceof ServerLevel server && !stack.isEmpty()) {
            LISTENERS.getOrDefault(server, List.of()).forEach(l -> l.produced(machine, stack));
        }
    }
}
