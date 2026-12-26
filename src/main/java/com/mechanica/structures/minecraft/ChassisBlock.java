package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.ChassisGrade;
import com.mechanica.world.effect.Effects;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Peca de chassi: segura o peso do veiculo, e entorta se for demais. Uma vareta de aco a endireita. */
public interface ChassisBlock extends FixedMass {
    BooleanProperty BENT = BooleanProperty.create("bent");
    /** Vao dos exemplos (m). */
    int SPAN = 5;

    ChassisGrade grade(BlockState state);

    @Override
    default double massKg(BlockState state) {
        return grade(state).massKg();
    }

    /** Endireita um chassi torto com uma vareta de aco na mao. */
    static ItemInteractionResult straighten(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!state.getValue(BENT) || !stack.is(ModItems.STEEL_ROD.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(BENT, false), Block.UPDATE_ALL);
            stack.consume(1, player);
            Effects.play(level, pos, ModSounds.HOLD, 0.8F, 1.2F);
            player.displayClientMessage(Component.translatable("vehicle.mechanica.chassis.straightened"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** O que ele aguenta, para o clique de mao vazia. */
    static void describe(ChassisBlock block, BlockState state, Player player) {
        ChassisGrade g = block.grade(state);
        MutableComponent text = Component.translatable("vehicle.mechanica.chassis.reading", block(state), Math.round(g.massKg()), tons(g), SPAN);
        player.displayClientMessage(state.getValue(BENT) ? text.append(". ").append(Component.translatable("vehicle.mechanica.chassis.bent")) : text, true);
    }

    private static Component block(BlockState state) {
        return state.getBlock().getName();
    }

    static void hover(ChassisGrade g, List<Component> lines) {
        lines.add(Component.translatable("vehicle.mechanica.chassis.holds", tons(g), SPAN).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.chassis.mass", Math.round(g.massKg())).withStyle(ChatFormatting.GRAY));
    }

    private static String tons(ChassisGrade g) {
        return String.format(Locale.ROOT, "%.0f", g.tons(SPAN));
    }
}
