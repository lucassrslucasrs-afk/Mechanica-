package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.ChassisGrade;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Viga que se liga as pecas vizinhas, em qualquer desenho. Uma chapa de ferro a reforca, e uma de aco, mais ainda. */
public final class ModularChassisBlock extends ConnectedPipeBlock implements ChassisBlock {
    /** 0 so a viga, 1 com chapa de ferro, 2 com chapa de aco. */
    public static final IntegerProperty PLATES = IntegerProperty.create("plates", 0, 2);
    private static final double RADIUS = 3.0;
    private static final List<ChassisGrade> GRADES = List.of(ChassisGrade.MODULAR, ChassisGrade.MODULAR_IRON, ChassisGrade.MODULAR_STEEL);

    public ModularChassisBlock(BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
        registerDefaultState(defaultBlockState().setValue(PLATES, 0).setValue(BENT, false));
    }

    @Override
    public ChassisGrade grade(BlockState state) {
        return GRADES.get(state.getValue(PLATES));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PLATES, BENT);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        return level.getBlockState(pos.relative(side)).is(StructureTags.FRAME);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int wanted = stack.is(ModItems.IRON_PLATE.get()) ? 1 : stack.is(ModItems.STEEL_PLATE.get()) ? 2 : 0;
        int now = state.getValue(PLATES);
        if (wanted <= now) {
            return ChassisBlock.straighten(state, level, pos, player, stack);
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(PLATES, wanted), Block.UPDATE_ALL);
            stack.consume(1, player);
            if (now == 1 && !player.hasInfiniteMaterials()) {
                player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.IRON_PLATE.get()));
            }
            Effects.play(level, pos, ModSounds.HOLD, 0.7F, 1.4F);
            ChassisBlock.describe(this, level.getBlockState(pos), player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            ChassisBlock.describe(this, state, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        ChassisBlock.hover(ChassisGrade.MODULAR, lines);
        lines.add(Component.translatable("vehicle.mechanica.chassis.plates").withStyle(ChatFormatting.DARK_GRAY));
    }
}
