package com.mechanica.mixin.client;

import com.mechanica.structures.entity.StructureTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dentro do porao seco de um barco a vista e a do ar, e nao a de quem esta debaixo d'agua. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    public abstract Vec3 getPosition();

    @Inject(method = "getFluidInCamera", at = @At("HEAD"), cancellable = true)
    private void mechanica$seeAir(CallbackInfoReturnable<FogType> result) {
        Vec3 p = getPosition();
        if (Minecraft.getInstance().level != null && StructureTracker.sheltered(Minecraft.getInstance().level, p.x, p.y, p.z)) {
            result.setReturnValue(FogType.NONE);
        }
    }
}
