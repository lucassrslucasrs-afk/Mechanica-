package com.mechanica.client.render;

import com.mechanica.client.ClientConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModSounds;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Barulho de cada batida, no instante em que a peca desenhada chega ao fim do curso. */
public final class StrokeSounds {
    private static final double RANGE = 16.0;

    /** @param ratio batidas por volta da maquina, como em {@link MovingParts} */
    record Stroke(Supplier<SoundEvent> sound, double ratio, float volume) {}

    private static final Map<String, Stroke> BY_BLOCK = Map.of(
            "press", new Stroke(ModSounds.PRESS, MovingParts.STROKE, 0.5F),
            "compactor", new Stroke(ModSounds.PRESS, MovingParts.STROKE, 0.35F),
            "assembler", new Stroke(ModSounds.ARM, 2.0 * MovingParts.STROKE, 0.35F),
            "item_loader", new Stroke(ModSounds.ARM, MovingParts.SLOW, 0.4F),
            "dispatcher", new Stroke(ModSounds.ARM, MovingParts.SLOW, 0.4F));

    private StrokeSounds() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(StrokeSounds::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        float volume = (float) ClientConfig.MACHINE_VOLUME.getAsDouble();
        if (game.level == null || game.isPaused() || volume == 0.0F) {
            return;
        }
        ClientMotion.forEachNear(game.gameRenderer.getMainCamera().getPosition(), RANGE, (pos, shaft, work) -> {
            if (work != 0.0) {
                listen(game, pos, volume);
            }
        });
    }

    private static void listen(Minecraft game, BlockPos pos, float volume) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(game.level.getBlockState(pos).getBlock());
        Stroke stroke = id.getNamespace().equals(MechanicaConstants.MOD_ID) ? BY_BLOCK.get(id.getPath()) : null;
        double now = ClientMotion.time(0.0F);
        if (stroke != null && Motion.struck(ClientMotion.of(pos).work().angleAt(now - 1.0), ClientMotion.of(pos).work().angleAt(now), stroke.ratio())) {
            Vec3 at = Vec3.atCenterOf(pos);
            game.level.playLocalSound(at.x, at.y, at.z, stroke.sound().get(), SoundSource.BLOCKS, stroke.volume() * volume, 0.95F + 0.1F * game.level.random.nextFloat(), false);
        }
    }
}
