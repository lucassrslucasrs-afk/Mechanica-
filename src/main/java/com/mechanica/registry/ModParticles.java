package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro das particulas; quem as desenha e {@code client.particle}. */
public final class ModParticles {
    private ModParticles() {}

    public static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, MechanicaConstants.MOD_ID);

    /** Fagulha de metal cortado ou de curto: brilha, cai e quica. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = particle("spark");
    /** Fumaca de carvao. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKE = particle("smoke");
    /** A mesma fumaca, maior: a do escapamento de um veiculo. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EXHAUST = particle("exhaust");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM = particle("steam");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> particle(String name) {
        return REGISTER.register(name, () -> new SimpleParticleType(false));
    }
}
