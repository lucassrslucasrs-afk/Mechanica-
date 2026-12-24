package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.GearReading;
import com.mechanica.structures.vehicle.Vehicle;
import com.mechanica.world.effect.Effects;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3dc;

/** Os barulhos de uma vez so de um veiculo: partida, parada, marcha e embreagem. Olha o que mudou desde o tick anterior. */
final class VehicleCues {
    private boolean switchedOn;
    private boolean turning;
    private GearReading gears = GearReading.NONE;

    /**
     * @param engines ha motor a bordo
     * @param fuelled ha com que girar
     */
    void listen(ServerLevel level, Vector3dc center, Vehicle vehicle, boolean engines, boolean fuelled) {
        boolean on = engines && vehicle.running();
        boolean now = on && fuelled;
        GearReading next = vehicle.instruments().gears();
        Supplier<SoundEvent> cue = null;
        if (now != turning) {
            cue = now ? ModSounds.ENGINE_START : ModSounds.ENGINE_STOP;
        } else if (on && !switchedOn) {
            cue = ModSounds.REFUSE; // sem carvao
        } else if (next.released() != gears.released()) {
            cue = ModSounds.CLUTCH;
        } else if (gears != GearReading.NONE && next.gear() != gears.gear()) {
            cue = ModSounds.GEAR_SHIFT;
        }
        if (cue != null) {
            Effects.play(level, new Vec3(center.x(), center.y(), center.z()), cue, 0.8F, 1.0F);
        }
        switchedOn = on;
        turning = now;
        gears = next;
    }
}
