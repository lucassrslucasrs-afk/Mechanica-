package com.mechanica.storage.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.storage.bulk.ComparatorScale;
import com.mechanica.storage.bulk.StorageKind;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Contêiner, caixa a granel ou reservatorio, com um medidor de nivel na frente. */
public final class StorageBlock extends OperableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Nivel do medidor; so chega a zero vazio, e ao maximo cheio. */
    public static final int MAX_FILL = 8;
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, MAX_FILL);

    private final StorageKind kind;
    private final MapCodec<StorageBlock> codec;

    public StorageBlock(StorageKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new StorageBlock(kind, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FILL, 0));
    }

    @Override
    protected MapCodec<StorageBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    // ---------- comparador, como um bau ----------

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StorageBlockEntity storage ? ComparatorScale.signal(storage.fillFraction()) : 0;
    }

    // ---------- o conteudo vai junto ----------

    /** No modo criativo nada cai sozinho: sem isto o conteudo se perderia. Igual a caixa de shulker. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof StorageBlockEntity storage && !storage.isVacant()) {
            ItemStack stack = new ItemStack(this);
            stack.applyComponents(storage.collectComponents());
            popResource(level, pos, stack);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (stack.has(ModDataComponents.STORED.get())) {
            lines.add(Component.translatable("storage.mechanica.loaded"));
        }
    }

    // ---------- block entity ----------

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case CONTAINER -> new ContainerBlockEntity(pos, state);
            case BIN -> new BinBlockEntity(pos, state);
            case TANK -> new TankBlockEntity(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || kind != StorageKind.TANK ? null
                : createTickerHelper(type, ModBlockEntities.STORAGE_TANK.get(), TankBlockEntity::serverTick);
    }
}
