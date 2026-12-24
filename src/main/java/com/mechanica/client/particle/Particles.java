package com.mechanica.client.particle;

import com.mechanica.client.ClientConfig;
import com.mechanica.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Liga cada particula ao desenho dela. */
public final class Particles {
    private interface Maker {
        Particle make(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites);
    }

    private Particles() {}

    public static void register(RegisterParticleProvidersEvent event) {
        register(event, ModParticles.SPARK.get(), SparkParticle::new);
        register(event, ModParticles.SMOKE.get(), (l, x, y, z, vx, vy, vz, s) -> new PuffParticle(l, x, y, z, vx, vy, vz, s, PuffParticle.SMOKE));
        register(event, ModParticles.EXHAUST.get(), (l, x, y, z, vx, vy, vz, s) -> new PuffParticle(l, x, y, z, vx, vy, vz, s, PuffParticle.EXHAUST));
        register(event, ModParticles.STEAM.get(), (l, x, y, z, vx, vy, vz, s) -> new PuffParticle(l, x, y, z, vx, vy, vz, s, PuffParticle.STEAM));
    }

    /** Com as particulas desligadas nas configuracoes, nada nasce. */
    private static void register(RegisterParticleProvidersEvent event, SimpleParticleType type, Maker maker) {
        event.registerSpriteSet(type, sprites -> (t, level, x, y, z, vx, vy, vz) ->
                ClientConfig.MACHINE_PARTICLES.getAsBoolean() ? maker.make(level, x, y, z, vx, vy, vz, sprites) : null);
    }
}
