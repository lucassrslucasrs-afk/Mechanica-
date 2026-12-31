package com.mechanica.industrial.minecraft;

import net.minecraft.world.level.block.Block;

/** Blocos que sao peca de algum motor montado bloco a bloco. */
public final class EngineParts {
    private EngineParts() {}

    public static boolean isPart(Block b) {
        return b instanceof EnginePartBlock || b instanceof MotorPartBlock || b instanceof MotorOutputBlock || b instanceof TurbinePartBlock || b instanceof CorePartBlock;
    }
}
