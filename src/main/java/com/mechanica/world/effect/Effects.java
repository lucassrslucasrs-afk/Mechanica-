package com.mechanica.world.effect;

import com.mechanica.registry.ModParticles;
import com.mechanica.registry.ModSounds;
import com.mechanica.util.Stagger;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Efeitos que nascem no servidor. O jogo os manda so a quem esta perto. */
public final class Effects {
    /** Entre um chiado de vapor e o seguinte (ticks); as nuvens nao esperam. */
    private static final int HISS_TICKS = 20;
    /** Entre lascas de uma maquina trabalhando (ticks). */
    private static final int CHIP_TICKS = 6;
    private static final List<TagKey<Item>> METAL = List.of(common("ingots"), common("plates"), common("rods"), common("gears"));

    private Effects() {}

    private static TagKey<Item> common(String tag) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", tag));
    }

    /** Um ponto de um bloco virado para o norte, com ele virado para outro lado. */
    public static Vec3 turned(Vec3 p, Direction front) {
        return switch (front) {
            case EAST -> new Vec3(1.0 - p.z, p.y, p.x);
            case SOUTH -> new Vec3(1.0 - p.x, p.y, 1.0 - p.z);
            case WEST -> new Vec3(p.z, p.y, 1.0 - p.x);
            default -> p;
        };
    }

    public static void play(Level level, Vec3 at, Supplier<SoundEvent> sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound.get(), SoundSource.BLOCKS, volume, pitch);
    }

    public static void play(Level level, BlockPos pos, Supplier<SoundEvent> sound, float volume, float pitch) {
        play(level, Vec3.atCenterOf(pos), sound, volume, pitch);
    }

    /** Vapor escapando: nuvens a cada chamada, e chiado de vez em quando. Chamar enquanto ele sair. */
    public static void steam(ServerLevel level, Vec3 at, int puffs) {
        level.sendParticles(ModParticles.STEAM.get(), at.x, at.y, at.z, puffs, 0.12, 0.05, 0.12, 0.04);
        if (level.getGameTime() % HISS_TICKS == 0) {
            play(level, at, ModSounds.STEAM, 0.5F, 0.95F + 0.1F * level.random.nextFloat());
        }
    }

    /** Curto ou fusivel queimando. */
    public static void shortCircuit(ServerLevel level, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        level.sendParticles(ModParticles.SPARK.get(), at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.18);
        level.sendParticles(ModParticles.SMOKE.get(), at.x, at.y + 0.3, at.z, 4, 0.15, 0.1, 0.15, 0.02);
        play(level, at, ModSounds.ZAP, 0.8F, 0.9F + 0.2F * level.random.nextFloat());
    }

    /**
     * Lascas do material que esta sendo trabalhado e, se e metal cortado, fagulhas. Chamar a cada tick de trabalho.
     *
     * @param cut verdadeiro se uma ferramenta corta o material
     */
    public static void work(ServerLevel level, BlockPos pos, Vec3 at, ItemStack material, boolean cut) {
        if (material.isEmpty() || !Stagger.due(level.getGameTime(), CHIP_TICKS, pos.asLong())) {
            return;
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, material.copyWithCount(1)), at.x, at.y, at.z, 2, 0.12, 0.04, 0.12, 0.05);
        if (cut && METAL.stream().anyMatch(material::is)) {
            level.sendParticles(ModParticles.SPARK.get(), at.x, at.y, at.z, 3, 0.04, 0.04, 0.04, 0.14);
        }
    }
}
