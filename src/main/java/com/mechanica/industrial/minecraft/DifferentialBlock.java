package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.minecraft.FixedMass;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Diferenciais e caixas entre eixos. Num diferencial de eixo, a linha do motor atravessa o bloco ao longo de {@code facing} e as rodas saem
 * dos lados. Num distribuidor ou caixa de transferencia, as saidas vao ao longo de {@code facing} e a linha entra por cima ou pelos lados.
 */
public final class DifferentialBlock extends ShaftPartBlock implements Transmitter, TorqueRated, FixedMass {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** No distribuidor, indice em {@link Differential#SPLITS}; na caixa de transferencia, 1 = reduzida. */
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, Differential.SPLITS.length - 1);
    private static final VoxelShape SHAPE = Block.box(1, 1, 1, 15, 15, 15);

    private final Differential kind;
    private final MapCodec<DifferentialBlock> codec;

    public DifferentialBlock(Differential kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new DifferentialBlock(kind, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, 0));
    }

    public Differential kind() {
        return kind;
    }

    @Override
    public double inputNm() {
        return kind.inputNm();
    }

    @Override
    public double massKg(BlockState state) {
        return kind.massKg();
    }

    @Override
    protected MapCodec<DifferentialBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MODE);
    }

    /** Na ponta de um eixo, um diferencial deixa a linha passar; um distribuidor manda as saidas para os lados dela. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction front = face.getAxis().isVertical() ? context.getHorizontalDirection() : kind.axle() ? face.getOpposite() : face.getClockWise();
        return defaultBlockState().setValue(FACING, front);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** Uma das saidas. */
    public Direction left(BlockState state) {
        return kind.axle() ? state.getValue(FACING).getCounterClockWise() : state.getValue(FACING);
    }

    /** Parte do torque para {@link #left}. */
    public double share(BlockState state) {
        return kind == Differential.DISTRIBUTOR ? Differential.SPLITS[state.getValue(MODE)] : 0.5;
    }

    @Override
    public Set<Face> ends(BlockState state) {
        Direction front = state.getValue(FACING);
        Set<Face> out = EnumSet.of(LevelStructureView.toFace(front), LevelStructureView.toFace(front.getOpposite()), LevelStructureView.toFace(front.getClockWise()), LevelStructureView.toFace(front.getCounterClockWise()));
        if (!kind.axle()) {
            out.add(Face.UP);
        }
        return out;
    }

    @Override
    public Map<Face, Transmission> transmissions(BlockState state) {
        Transmission out = new Transmission(kind == Differential.TRANSFER_CASE && state.getValue(MODE) == 1 ? Differential.LOW_RANGE : kind.ratio(), kind.efficiency(), true);
        Map<Face, Transmission> both = new EnumMap<>(Face.class);
        both.put(LevelStructureView.toFace(left(state)), out);
        both.put(LevelStructureView.toFace(left(state).getOpposite()), out);
        return both;
    }

    /** Agachado: um diferencial gira um quarto de volta, o distribuidor muda a divisao e a caixa de transferencia engata a reduzida. */
    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        BlockState next = kind.axle() ? state.setValue(FACING, state.getValue(FACING).getClockWise())
                : state.setValue(MODE, (state.getValue(MODE) + 1) % (kind == Differential.DISTRIBUTOR ? Differential.SPLITS.length : 2));
        level.setBlock(pos, next, Block.UPDATE_ALL);
        if (!kind.axle()) {
            player.displayClientMessage(mode(next), true);
        }
        return true;
    }

    private Component mode(BlockState state) {
        if (kind == Differential.TRANSFER_CASE) {
            return Component.translatable("vehicle.mechanica.drive.range." + (state.getValue(MODE) == 1 ? "low" : "high"));
        }
        long left = Math.round(100.0 * share(state));
        return Component.translatable("vehicle.mechanica.drive.split", side(left(state)), left, side(left(state).getOpposite()), 100 - left);
    }

    private static MutableComponent side(Direction side) {
        return Component.translatable("vehicle.mechanica.drive.side." + side.getSerializedName());
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return kind.axle() ? null : mode(part.getBlockState());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.drive." + kind.id()).withStyle(ChatFormatting.GRAY));
        lines.add(GearCaseBlock.torque(kind.inputNm()));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmissionBlockEntity(pos, state);
    }
}
