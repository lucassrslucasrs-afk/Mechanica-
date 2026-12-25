package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModParticles;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

/** Motor montado peca por peca, dentro do bloco fundido. Pronto, serve num veiculo ou parado, girando eixos. */
public final class AssembledEngineBlock extends VehicleEngineBlock {
    /** Quantas pecas de {@link EnginePart} ja estao no lugar. */
    public static final IntegerProperty PARTS = IntegerProperty.create("parts", 0, EnginePart.values().length);
    /** Ligado, fora de um veiculo. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final double BARE_KILOGRAMS = 55.0;
    private static final Vec3 EXHAUST = new Vec3(11.8 / 16.0, 1.0, 13.6 / 16.0);

    public AssembledEngineBlock(BlockBehaviour.Properties properties) {
        super(EngineSize.ASSEMBLED, properties, AssembledEngineBlock::new);
        registerDefaultState(defaultBlockState().setValue(PARTS, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PARTS, LIT);
    }

    /** A proxima peca a encaixar; nulo se esta completo. */
    static EnginePart missing(BlockState state) {
        int done = state.getValue(PARTS);
        return done == EnginePart.values().length ? null : EnginePart.values()[done];
    }

    /** Qualquer bloco: so muda se for um motor destes, ligado. */
    static BlockState stopped(BlockState state) {
        return state.getBlock() instanceof AssembledEngineBlock ? state.setValue(LIT, false) : state;
    }

    @Override
    boolean complete(BlockState state) {
        return missing(state) == null;
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return complete(state) ? super.vehicleBlock(state) : null;
    }

    @Override
    public double massKg(BlockState state) {
        double sum = BARE_KILOGRAMS;
        for (int i = 0; i < state.getValue(PARTS); i++) {
            sum += EnginePart.values()[i].massKg();
        }
        return sum;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AssembledEngineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !state.getValue(LIT) ? null : createTickerHelper(type, ModBlockEntities.ASSEMBLED_ENGINE.get(), AssembledEngineBlockEntity::serverTick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            Vec3 out = Effects.turned(EXHAUST, state.getValue(FACING));
            level.addParticle(ModParticles.SMOKE.get(), pos.getX() + out.x, pos.getY() + out.y, pos.getZ() + out.z, 0.0, 0.04, 0.0);
        }
    }

    /** Quantas pecas tem um motor na mochila. */
    public static int parts(ItemStack stack) {
        Integer n = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(PARTS);
        return n == null ? 0 : n;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        int done = parts(stack);
        int all = EnginePart.values().length;
        lines.add((done == all ? Component.translatable("vehicle.mechanica.build.done") : Component.translatable("vehicle.mechanica.build.item", done, all, EnginePart.values()[done].item().getDescription()))
                .withStyle(ChatFormatting.GRAY));
    }
}
