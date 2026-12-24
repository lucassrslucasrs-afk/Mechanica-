package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModParticles;
import com.mechanica.registry.ModSounds;
import com.mechanica.world.effect.Effects;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

/** Maquina com fogo: solta fumaca e luz enquanto queima. */
public abstract class LitMachineBlock extends MachineBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Ate quantos blocos em cima, como os modulos de um motor grande, a fumaca atravessa para sair. */
    private static final int MAX_STACK = 6;
    /** Um estalo a cada tantas nuvens de fumaca. */
    private static final int CRACKLE = 6;

    protected LitMachineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    static void setLit(Level level, BlockPos pos, BlockState state, boolean lit) {
        if (state.getValue(LIT) != lit) {
            level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
        }
    }

    /** Saida da fumaca no topo do bloco, com ele virado para o norte. */
    protected Vec3 chimney() {
        return new Vec3(0.5, 1.0, 0.5);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        BlockPos top = pos;
        for (int i = 0; i < MAX_STACK && level.getBlockState(top.above()).isCollisionShapeFullBlock(level, top.above()); i++) {
            top = top.above();
        }
        Vec3 out = top.equals(pos) ? Effects.turned(chimney(), state.getValue(FACING)) : new Vec3(0.5, 1.0, 0.5);
        level.addParticle(ModParticles.SMOKE.get(), top.getX() + out.x, top.getY() + out.y, top.getZ() + out.z, 0.0, 0.03, 0.0);
        if (random.nextInt(CRACKLE) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModSounds.FIRE.get(), SoundSource.BLOCKS, 0.45F, 0.85F + 0.3F * random.nextFloat(), false);
        }
    }
}
