package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.storage.BatteryActivity;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.structures.minecraft.FixedMass;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Bateria, um bloco por nivel. Os terminais apontam para um dos seis lados, como a cabeca de um pistao, e so aceitam cabo. Os lados
 * mostram a carga, a luz diz o que ela faz, e um comparador a mede.
 */
public final class BatteryBlock extends OperableBlock implements WireEnd, FixedMass {
    /** Nome proprio, e nao "facing": as baterias de mundos antigos ficam com os terminais para cima, como eram. */
    public static final DirectionProperty TERMINALS = DirectionProperty.create("terminals", Direction.values());
    static final int MAX_CHARGE = 4;
    /** Barras acesas. */
    static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, MAX_CHARGE);
    static final EnumProperty<Light> LIGHT = EnumProperty.create("light", Light.class);
    private static final int MAX_SIGNAL = 15;

    /** Cor da luz: apagada, verde carregando, laranja entregando, vermelha parada por defeito. */
    enum Light implements StringRepresentable {
        IDLE, CHARGING, GIVING, FAULT;

        static Light of(BatteryActivity activity) {
            return valueOf(activity.name());
        }

        BatteryActivity activity() {
            return BatteryActivity.valueOf(name());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final BatteryTier tier;
    private final MapCodec<BatteryBlock> codec;

    public BatteryBlock(BatteryTier tier, BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        this.codec = simpleCodec(p -> new BatteryBlock(tier, p));
        registerDefaultState(stateDefinition.any().setValue(TERMINALS, Direction.UP).setValue(CHARGE, 0).setValue(LIGHT, Light.IDLE));
    }

    /** Nome do bloco de cada nivel. */
    public static String id(BatteryTier tier) {
        return tier.name().toLowerCase(Locale.ROOT) + "_battery";
    }

    /** Barras acesas para uma carga de 0 a 1; so apagam todas quando ela esta vazia. */
    static int bars(double charge) {
        return (int) Math.ceil(MAX_CHARGE * charge - 1.0e-3);
    }

    BatteryTier tier() {
        return tier;
    }

    @Override
    public double massKg(BlockState state) {
        return switch (tier) {
            case BASIC -> 40.0;
            case ADVANCED -> 110.0;
            case INDUSTRIAL -> 280.0;
            case CRYSTAL -> 300.0;
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TERMINALS, CHARGE, LIGHT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(TERMINALS, context.getNearestLookingDirection().getOpposite()).setValue(CHARGE, BatteryItem.bars(context.getItemInHand()));
    }

    /** No modo criativo nada cai sozinho: sem isto a carga se perderia. Igual a caixa de shulker. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof BatteryBlockEntity battery && battery.packed() != null) {
            ItemStack stack = new ItemStack(this);
            stack.set(ModDataComponents.BATTERY.get(), battery.packed());
            popResource(level, pos, stack);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(TERMINALS, rotation.rotate(state.getValue(TERMINALS)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(TERMINALS, mirror.mirror(state.getValue(TERMINALS)));
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side == state.getValue(TERMINALS);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BatteryBlockEntity battery ? (int) Math.ceil(MAX_SIGNAL * battery.charge()) : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.BATTERY.get(), BatteryBlockEntity::serverTick);
    }
}
