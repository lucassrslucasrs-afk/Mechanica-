package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.minecraft.FixedMass;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.serialization.MapCodec;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Caixas de relacao fixa: a saida fica do lado para onde o bloco foi colocado. */
public final class GearCaseBlock extends ShaftPartBlock implements Transmitter, TorqueRated, FixedMass {
    /** @param ratio rotacao da saida dividida pela da entrada */
    public enum Kind {
        /** Um terco da rotacao, tres vezes a forca. */
        REDUCTION(1.0 / 3.0, 0.97, 40_000, 90),
        /** Tres vezes a rotacao, um terco da forca. */
        MULTIPLIER(3.0, 0.97, 40_000, 90),
        /** Borracha entre dois discos: nao muda a rotacao, e segura parte da forca enquanto a marcha troca. */
        COUPLING(1.0, 0.99, 35_000, 30);

        private final double ratio;
        private final double efficiency;
        private final double inputNm;
        private final double massKg;

        Kind(double ratio, double efficiency, double inputNm, double massKg) {
            this.ratio = ratio;
            this.efficiency = efficiency;
            this.inputNm = inputNm;
            this.massKg = massKg;
        }

        public String id() {
            return this == COUPLING ? "shaft_coupling" : name().toLowerCase(Locale.ROOT) + "_box";
        }
    }

    /** Lado da saida. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape X = Block.box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape Y = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape Z = Block.box(2, 2, 0, 14, 14, 16);

    private final Kind kind;
    private final MapCodec<GearCaseBlock> codec;

    public GearCaseBlock(Kind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new GearCaseBlock(kind, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Amortece a troca de marcha. */
    public boolean cushions() {
        return kind == Kind.COUPLING;
    }

    @Override
    public double inputNm() {
        return kind.inputNm;
    }

    @Override
    public double massKg(BlockState state) {
        return kind.massKg;
    }

    @Override
    protected MapCodec<GearCaseBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Colocado na ponta de um eixo, a saida fica para longe dele. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    private static Face output(BlockState state) {
        return LevelStructureView.toFace(state.getValue(FACING));
    }

    @Override
    public Set<Face> ends(BlockState state) {
        return EnumSet.of(output(state), output(state).opposite());
    }

    @Override
    public Map<Face, Transmission> transmissions(BlockState state) {
        return Map.of(output(state), new Transmission(kind.ratio, kind.efficiency, true));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.drive." + kind.id()).withStyle(ChatFormatting.GRAY));
        lines.add(torque(kind.inputNm));
    }

    /** Linha com o torque que a peca aguenta. */
    public static Component torque(double newtonMeters) {
        return Component.translatable("vehicle.mechanica.drive.torque", Math.round(newtonMeters / 1000.0)).withStyle(ChatFormatting.DARK_GREEN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmissionBlockEntity(pos, state);
    }
}
