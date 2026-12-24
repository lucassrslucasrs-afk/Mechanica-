package com.mechanica.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** Nuvem que sobe, cresce e some: fumaca ou vapor. */
final class PuffParticle extends TextureSheetParticle {
    /**
     * @param size tamanho ao nascer (blocos)
     * @param growth quantas vezes maior no fim
     * @param rise subida (blocos por tick, por tick)
     * @param alpha opacidade ao nascer
     */
    record Look(float size, float growth, float rise, int life, float alpha) {}

    static final Look SMOKE = new Look(0.10F, 3.2F, 0.004F, 34, 0.85F);
    static final Look EXHAUST = new Look(0.20F, 3.4F, 0.004F, 30, 0.85F);
    static final Look STEAM = new Look(0.13F, 3.6F, 0.007F, 22, 0.75F);
    /** Parte final da vida em que ela vai sumindo. */
    private static final float FADING = 0.6F;

    private final SpriteSet sprites;
    private final Look look;
    private final float born;

    PuffParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, Look look) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.look = look;
        this.xd = vx + 0.008 * (random.nextDouble() - 0.5);
        this.yd = vy + 0.02;
        this.zd = vz + 0.008 * (random.nextDouble() - 0.5);
        this.friction = 0.92F;
        this.lifetime = look.life() + random.nextInt(look.life() / 2);
        this.born = look.size() * (0.8F + 0.4F * random.nextFloat());
        this.quadSize = born;
        this.alpha = look.alpha();
        float shade = 0.9F + 0.1F * random.nextFloat();
        setColor(shade, shade, shade);
        setSize(0.1F, 0.1F);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        yd += look.rise();
        super.tick();
        float lived = (float) age / lifetime;
        quadSize = born * (1.0F + (look.growth() - 1.0F) * lived);
        alpha = look.alpha() * Math.min(1.0F, (1.0F - lived) / FADING);
        setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
