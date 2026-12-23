package com.mechanica.network;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.server.level.ServerPlayer;

/** Barreira comum a todo pacote que vem de um cliente. So na thread do servidor. */
public final class PacketGuard {
    /** Uma tela pede 2 vezes por segundo, e cada clique nela pede mais uma. */
    private static final int SCREEN_BURST = 20;
    private static final double SCREENS_PER_SECOND = 5.0;
    /** Teclas mudam depressa: ate um pacote por tick. */
    private static final int KEYS_BURST = 40;
    private static final double KEYS_PER_SECOND = 20.0;

    private record Limits(RequestLimiter screens, RequestLimiter keys) {}

    /** Some sozinho quando o jogador sai. */
    private static final Map<ServerPlayer, Limits> LIMITS = new WeakHashMap<>();

    private PacketGuard() {}

    /** Pedido de tela ou de assento. */
    public static boolean allowRequest(ServerPlayer player) {
        return usable(player) && of(player).screens.allow(Util.getMillis());
    }

    /** Teclas de pilotagem. */
    public static boolean allowKeys(ServerPlayer player) {
        return usable(player) && of(player).keys.allow(Util.getMillis());
    }

    private static boolean usable(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved();
    }

    private static Limits of(ServerPlayer player) {
        return LIMITS.computeIfAbsent(player, p -> {
            long now = Util.getMillis();
            return new Limits(new RequestLimiter(SCREEN_BURST, SCREENS_PER_SECOND, now), new RequestLimiter(KEYS_BURST, KEYS_PER_SECOND, now));
        });
    }
}
