package com.mechanica.world.delivery;

import com.mechanica.registry.ModDataComponents;
import com.mechanica.structures.minecraft.FixedMass;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Caixote de carga. Posto num veiculo, pesa o que diz. */
public final class FreightCrateBlock extends BaseEntityBlock implements FixedMass {
    public static final MapCodec<FreightCrateBlock> CODEC = simpleCodec(FreightCrateBlock::new);
    /** Indice em {@link LoadSize}. */
    public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, LoadSize.values().length - 1);

    public FreightCrateBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOAD, 0));
    }

    @Override
    protected MapCodec<FreightCrateBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOAD);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        PackedCrate packed = context.getItemInHand().get(ModDataComponents.CRATE.get());
        return defaultBlockState().setValue(LOAD, packed == null ? 0 : packed.waybill().contract().size().ordinal());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FreightCrateBlockEntity(pos, state);
    }

    @Override
    public double massKg(BlockState state) {
        return LoadSize.values()[state.getValue(LOAD)].massKg();
    }

    /** Mostra o que tem e para onde vai. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FreightCrateBlockEntity crate) {
            player.displayClientMessage(crate.packed() == null ? Component.translatable("delivery.mechanica.empty_crate") : describe(crate.packed(), player.getX(), player.getZ()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component describe(PackedCrate packed, double x, double z) {
        Contract c = packed.waybill().contract();
        return Component.translatable("delivery.mechanica.crate", c.perCrate(), ContractText.item(c).getDescription(), Math.round(c.size().massKg()), ContractText.where(c, x, z));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        PackedCrate packed = stack.get(ModDataComponents.CRATE.get());
        if (packed != null) {
            Contract c = packed.waybill().contract();
            lines.add(Component.translatable("delivery.mechanica.crate.content", c.perCrate(), ContractText.item(c).getDescription(), Math.round(c.size().massKg())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("delivery.mechanica.to.village", c.x(), c.z()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("delivery.mechanica.crate.help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
