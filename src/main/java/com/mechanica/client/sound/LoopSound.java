package com.mechanica.client.sound;

import com.mechanica.client.ClientConfig;
import com.mechanica.registry.Ids;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Um som continuo que segue a peca dele; muda devagar, para nao estalar. */
final class LoopSound extends AbstractTickableSoundInstance {
    /** Parte do caminho ate o valor novo, por tick. */
    private static final float EASE = 0.25F;
    private static final float SILENT = 0.005F;

    private final Noise noise;
    private float wantedVolume;
    private float wantedPitch;
    private int age;

    LoopSound(VoicePicker.Source source) {
        super(SoundEvent.createFixedRangeEvent(Ids.id(source.noise().id()), source.noise().range()), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.noise = source.noise();
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0F;
        follow(source);
        this.pitch = wantedPitch;
    }

    void follow(VoicePicker.Source source) {
        x = source.x();
        y = source.y();
        z = source.z();
        wantedVolume = (float) (noise.volume(source.rate()) * ClientConfig.MACHINE_VOLUME.getAsDouble());
        wantedPitch = (float) noise.pitch(source.rate());
    }

    Noise noise() {
        return noise;
    }

    /** Some aos poucos e acaba. */
    void release() {
        wantedVolume = 0.0F;
    }

    /** Verdadeiro se ja deveria estar tocando ha algum tempo. */
    boolean settled() {
        return age > 20;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        age++;
        volume += EASE * (wantedVolume - volume);
        pitch += EASE * (wantedPitch - pitch);
        if (wantedVolume == 0.0F && volume < SILENT) {
            stop();
        }
    }
}
