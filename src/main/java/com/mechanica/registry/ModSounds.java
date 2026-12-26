package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro dos sons que tocam uma vez so. Os continuos moram no cliente: ver {@code client.sound.Noise}. Todos saem de {@code tools/sound}. */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, MechanicaConstants.MOD_ID);
    /** Ate onde se ouve (blocos); o mesmo valor esta em {@code sounds.json}. */
    private static final float NEAR = 16.0F;
    private static final float FAR = 32.0F;

    public static final DeferredHolder<SoundEvent, SoundEvent> PRESS = sound("press", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ARM = sound("arm", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE = sound("fire", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM = sound("steam", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ZAP = sound("zap", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> BREAKER = sound("breaker", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> HORN = sound("horn", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_CRANK = sound("engine_crank", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_START = sound("engine_start", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_STOP = sound("engine_stop", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_SHIFT = sound("gear_shift", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUTCH = sound("clutch", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLD = sound("hold", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> HALT = sound("halt", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> CORE_ON = sound("core_on", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> CORE_OFF = sound("core_off", FAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> REFUSE = sound("refuse", NEAR);
    public static final DeferredHolder<SoundEvent, SoundEvent> ADJUST = sound("adjust", NEAR);

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name, float range) {
        return REGISTER.register(name, () -> SoundEvent.createFixedRangeEvent(Ids.id(name), range));
    }
}
