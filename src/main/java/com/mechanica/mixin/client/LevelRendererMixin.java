package com.mechanica.mixin.client;

import com.mechanica.structures.entity.StructureEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O jogo so desenha uma entidade onde o terreno ja ficou pronto. Depressa, o veiculo do proprio jogador piscaria. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(method = "isSectionCompiled", at = @At("HEAD"), cancellable = true)
    private void mechanica$keepOwnVehicle(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof StructureEntity craft && craft.blockPosition().equals(pos)) {
            result.setReturnValue(true);
        }
    }
}
