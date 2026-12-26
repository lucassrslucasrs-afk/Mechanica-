package com.mechanica.mixin;

import com.mechanica.structures.entity.StructureTracker;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Set;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quem esta no porao seco de um barco nao nada, nao se afoga e nao e levado pela agua que o mundo tem naquele lugar. */
@Mixin(Entity.class)
abstract class EntityMixin {
    /** Um pouco acima dos pes, para nao cair no bloco em que se pisa. */
    private static final double ABOVE_FEET = 0.2;

    @Shadow
    protected boolean wasTouchingWater;
    @Shadow
    protected boolean wasEyeInWater;
    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;
    @Shadow
    protected Object2DoubleMap<FluidType> forgeFluidTypeHeight;
    @Shadow
    @Final
    private Set<TagKey<Fluid>> fluidOnEyes;
    @Shadow
    private FluidType forgeFluidTypeOnEyes;

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract double getEyeY();

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("HEAD"), cancellable = true)
    private void mechanica$stayDry(CallbackInfoReturnable<Boolean> result) {
        Vec3 p = position();
        if (StructureTracker.sheltered(level(), p.x, p.y + ABOVE_FEET, p.z)) {
            fluidHeight.clear();
            forgeFluidTypeHeight.clear();
            wasTouchingWater = false;
            result.setReturnValue(false);
        }
    }

    /** O jogo tambem a chama ao cair, fora do passo de cima. */
    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("HEAD"), cancellable = true)
    private void mechanica$stayDryFalling(CallbackInfo result) {
        Vec3 p = position();
        if (StructureTracker.sheltered(level(), p.x, p.y + ABOVE_FEET, p.z)) {
            wasTouchingWater = false;
            result.cancel();
        }
    }

    @Inject(method = "updateFluidOnEyes", at = @At("HEAD"), cancellable = true)
    private void mechanica$seeAir(CallbackInfo result) {
        Vec3 p = position();
        if (StructureTracker.sheltered(level(), p.x, getEyeY(), p.z)) {
            wasEyeInWater = false;
            fluidOnEyes.clear();
            forgeFluidTypeOnEyes = NeoForgeMod.EMPTY_TYPE.value();
            result.cancel();
        }
    }
}
