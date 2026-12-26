package com.mechanica.client.structure;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.entity.StructureTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** De dentro de um submarino mergulhado: perto, a vista e limpa como no ar; pelas janelas, o mar some no azul. */
public final class SeaView {
    private static final float NEAR = 6.0F;
    private static final float FAR = 48.0F;
    /** Quanto da cor da agua entra na do fundo, que e quase preta. */
    private static final float TINT = 0.35F;

    private SeaView() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SeaView::onFog);
        NeoForge.EVENT_BUS.addListener(SeaView::onColor);
    }

    private static boolean under(Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 p = camera.getPosition();
        StructureEntity boat = mc.level == null ? null : StructureTracker.shelter(mc.level, p.x, p.y, p.z);
        return boat != null && boat.waterLevel() > boat.getBoundingBox().maxY - 1.0;
    }

    private static void onFog(ViewportEvent.RenderFog event) {
        if (under(event.getCamera())) {
            event.setNearPlaneDistance(NEAR);
            event.setFarPlaneDistance(FAR);
            event.setCanceled(true); // sem isto o jogo ignora as distancias
        }
    }

    private static void onColor(ViewportEvent.ComputeFogColor event) {
        if (under(event.getCamera())) {
            var biome = Minecraft.getInstance().level.getBiome(BlockPos.containing(event.getCamera().getPosition())).value();
            event.setRed(mix(biome.getWaterFogColor() >> 16, biome.getWaterColor() >> 16));
            event.setGreen(mix(biome.getWaterFogColor() >> 8, biome.getWaterColor() >> 8));
            event.setBlue(mix(biome.getWaterFogColor(), biome.getWaterColor()));
        }
    }

    private static float mix(int deep, int water) {
        return ((1.0F - TINT) * (deep & 255) + TINT * (water & 255)) / 255.0F;
    }
}
