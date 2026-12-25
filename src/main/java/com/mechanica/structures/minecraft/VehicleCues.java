package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.GearReading;
import com.mechanica.structures.vehicle.Vehicle;
import com.mechanica.structures.vehicle.VehicleState;
import com.mechanica.world.effect.Effects;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3dc;

/** Os barulhos de uma vez so de um veiculo: partida, parada, marcha e embreagem. Olha o que mudou desde o tick anterior. */
final class VehicleCues {
    /** Ticks entre os toques do motor de arranque. */
    private static final int CRANK_TICKS = 3;

    private boolean failed;
    private int cranked;
    private boolean turning;
    private GearReading gears = GearReading.NONE;

    /**
     * @param engines ha motor a bordo
     * @param fuelled ha com que girar
     * @param electric so os motores eletricos vao trabalhar: ligam com um estalo
     */
    void listen(ServerLevel level, Vector3dc center, Vehicle vehicle, boolean engines, boolean fuelled, boolean electric) {
        boolean now = engines && fuelled && vehicle.running();
        boolean no = vehicle.instruments().warnings().contains(VehicleState.Warning.NO_FUEL);
        GearReading next = vehicle.instruments().gears();
        Supplier<SoundEvent> cue = null;
        if (vehicle.cranking()) {
            cue = cranked++ % CRANK_TICKS == 0 ? ModSounds.ENGINE_CRANK : null;
        } else {
            cranked = 0;
        }
        if (now != turning) {
            cue = electric ? ModSounds.BREAKER : now ? ModSounds.ENGINE_START : ModSounds.ENGINE_STOP;
        } else if (no && !failed) {
            cue = ModSounds.REFUSE; // nao pegou: sem carvao
        } else if (next.released() != gears.released()) {
            cue = ModSounds.CLUTCH;
        } else if (gears != GearReading.NONE && next.gear() != gears.gear()) {
            cue = ModSounds.GEAR_SHIFT;
        }
        if (cue != null) {
            Effects.play(level, new Vec3(center.x(), center.y(), center.z()), cue, 0.8F, 1.0F);
        }
        failed = no;
        turning = now;
        gears = next;
    }
}
