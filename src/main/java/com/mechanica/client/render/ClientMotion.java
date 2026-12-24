package com.mechanica.client.render;

import com.mechanica.industrial.minecraft.MotionNetwork;
import com.mechanica.mechanical.Spin;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Ultimo giro que o servidor contou de cada bloco. */
public final class ClientMotion {
    /** Atraso (ticks) a partir do qual vale mais acertar o relogio do que evitar um pulo. */
    private static final long MAX_DRIFT = 20;

    /** @param work ferramenta */
    record Turning(Spin shaft, Spin work) {
        static final Turning REST = new Turning(Spin.REST, Spin.REST);
    }

    private static final Map<BlockPos, Turning> TURNING = new HashMap<>();
    private static long ticks;
    /** Do relogio daqui para o do servidor. */
    private static long offset;
    private static boolean synced;

    private ClientMotion() {}

    public static void register() {
        MotionNetwork.setViewer(ClientMotion::receive);
        NeoForge.EVENT_BUS.addListener(ClientMotion::onTick);
        NeoForge.EVENT_BUS.addListener(ClientMotion::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(ClientMotion::onLevelUnload);
    }

    /** Recebe a rotacao do eixo e a da ferramenta de um bloco. */
    public interface RateReader {
        void read(BlockPos pos, double shaftRate, double workRate);
    }

    /** Todos os blocos que ja se mexeram ate esta distancia. */
    public static void forEachNear(Vec3 center, double distance, RateReader reader) {
        TURNING.forEach((pos, t) -> {
            if (pos.closerToCenterThan(center, distance)) {
                reader.read(pos, t.shaft().omega(), t.work().omega());
            }
        });
    }

    static Turning of(BlockPos pos) {
        return TURNING.getOrDefault(pos, Turning.REST);
    }

    /** Instante do servidor, com a fracao do quadro. */
    static double time(float partialTick) {
        return ticks + offset + (double) partialTick;
    }

    private static void receive(MotionNetwork.Update update) {
        long seen = update.tick() - ticks;
        if (!synced || Math.abs(seen - offset) > MAX_DRIFT) {
            offset = seen;
            synced = true;
        }
        for (MotionNetwork.Item i : update.items()) {
            TURNING.put(i.pos(), new Turning(new Spin(i.shaftAngle(), update.tick(), i.shaftRate()), new Spin(i.workAngle(), update.tick(), i.workRate())));
        }
    }

    private static void onTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
        }
    }

    private static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ChunkPos gone = event.getChunk().getPos();
            TURNING.keySet().removeIf(p -> ChunkPos.asLong(p) == gone.toLong());
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            TURNING.clear();
            synced = false;
        }
    }
}
