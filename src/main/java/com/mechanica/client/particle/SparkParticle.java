package com.mechanica.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** Fagulha: brilha no escuro, cai, quica no chao e esfria do amarelo para o vermelho. */
final class SparkParticle extends TextureSheetParticle {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float BOUNCE = 0.45F;

    private final SpriteSet sprites;

    SparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy + 0.06;
        this.zd = vz;
        this.gravity = 0.9F;
        this.friction = 0.97F;
        this.lifetime = 8 + random.nextInt(12);
        this.quadSize = 0.12F + 0.07F * random.nextFloat();
        setSize(0.02F, 0.02F);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        double falling = yd;
        super.tick();
        setSpriteFromAge(sprites);
        if (onGround && falling < -0.05) {
            yd = -falling * BOUNCE;
            onGround = false;
        }
    }

    @Override
    protected int getLightColor(float partialTick) {
        return FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
}
