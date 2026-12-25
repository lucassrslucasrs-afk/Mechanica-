package com.mechanica.industrial.minecraft;

import com.mechanica.mechanical.NodeState;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.world.access.AccessControl;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Peca de transmissao: so passa a rotacao adiante. Clicar com a mao vazia mostra a rotacao. */
public abstract class ShaftPartBlock extends BaseEntityBlock {
    protected ShaftPartBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** O padrao de blocos com block entity e invisivel. */
    @Override
    protected final RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        AccessControl.claim(level, pos, placer);
    }

    /** O que mais ha para contar. */
    protected Component details(ShaftNodeBlockEntity part) {
        return null;
    }

    /** Clique agachado, ja com permissao; falso se nao faz nada. */
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /** Olhar qualquer um pode; mudar, so quem tem permissao. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ShaftNodeBlockEntity part) {
            if (!player.isShiftKeyDown() || !(AccessControl.check(player, part) && adjust(state, level, pos, player))) {
                player.displayClientMessage(report(part), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected final Component report(ShaftNodeBlockEntity part) {
        NodeState s = part.shaftState();
        MutableComponent text = Component.translatable("machine.mechanica.shaft",
                String.format(Locale.ROOT, "%.0f", Rotation.radPerSecondToRpm(Math.abs(s.omega()))),
                Component.translatable("machine.mechanica.shaft." + s.status().name().toLowerCase(Locale.ROOT)));
        Component more = details(part);
        return more == null ? text : text.append(" | ").append(more);
    }
}
