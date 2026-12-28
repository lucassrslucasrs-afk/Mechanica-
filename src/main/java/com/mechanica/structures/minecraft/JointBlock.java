package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.JointKind;
import com.mechanica.structures.vehicle.JointSpec;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.world.effect.Effects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Articulacao de um veiculo: com ele montado, o que esta na frente dela se mexe em relacao ao que esta atras. Clique de mao vazia escolhe
 * as teclas de um braco; agachado, vira o eixo dele.
 */
public final class JointBlock extends Block implements VehiclePart, EntityBlock {
    /** Para o lado que se mexe. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Braco que vai para os lados, em vez de subir e descer. */
    public static final BooleanProperty ROLLED = BooleanProperty.create("rolled");
    /** Ver {@link JointSpec#keys}. */
    public static final IntegerProperty KEYS = IntegerProperty.create("keys", 0, JointSpec.KEYS);
    private static final VoxelShape SHAPE = Block.box(1.0, 1.0, 1.0, 15.0, 15.0, 15.0);

    private final JointKind kind;

    public JointBlock(JointKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, kind == JointKind.TURNTABLE || kind == JointKind.CYLINDER ? Direction.UP : Direction.NORTH).setValue(ROLLED, false).setValue(KEYS, 0));
    }

    public JointKind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROLLED, KEYS);
    }

    /** Cresce para longe de onde foi clicada; a de chassi fica sempre deitada. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, kind == JointKind.CHASSIS && side.getAxis().isVertical() ? context.getHorizontalDirection() : side);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction front = state.getValue(FACING);
        boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        // em pe, o eixo gira junto: o de leste a oeste vira de norte a sul
        return state.setValue(FACING, rotation.rotate(front)).setValue(ROLLED, state.getValue(ROLLED) ^ (kind == JointKind.ARM && front.getAxis().isVertical() && quarter));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    public static JointSpec spec(BlockState state) {
        return new JointSpec(((JointBlock) state.getBlock()).kind, state.getValue(ROLLED), state.getValue(KEYS));
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.joint(spec(state), LevelStructureView.toFace(state.getValue(FACING)));
    }

    @Override
    public double massKg(BlockState state) {
        return kind.massKg();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind == JointKind.CHASSIS || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        BlockState now = player.isShiftKeyDown() ? kind == JointKind.ARM ? state.cycle(ROLLED) : state : state.cycle(KEYS);
        if (now == state) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, now, Block.UPDATE_ALL);
            Effects.play(level, pos, ModSounds.ADJUST, 0.5F, 1.2F);
            player.displayClientMessage(player.isShiftKeyDown() ? Component.translatable("vehicle.mechanica.joint." + (now.getValue(ROLLED) ? "sideways" : "upright")) : keys(now.getValue(KEYS)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component keys(int choice) {
        return choice == 0 ? Component.translatable("vehicle.mechanica.joint.keys.auto")
                : Component.translatable("vehicle.mechanica.joint.keys" + (choice % 2 == 0 ? ".reversed" : ""), Component.translatable("vehicle.mechanica.joint.pair." + (choice - 1) / 2));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(kind.key()).withStyle(ChatFormatting.GRAY));
        if (kind.slides()) {
            lines.add(Component.translatable("vehicle.mechanica.joint.push", Math.round(kind.oilTorque() / 9.80665 / 1000.0), Math.round(kind.limit())).withStyle(ChatFormatting.DARK_GREEN));
        } else if (Double.isFinite(kind.torque())) {
            lines.add(Component.translatable("vehicle.mechanica.joint.torque", Math.round(kind.torque() / 9.80665 / 1000.0), Math.round(kind.oilTorque() / 9.80665 / 1000.0)).withStyle(ChatFormatting.DARK_GREEN));
        }
        if (kind != JointKind.CHASSIS) {
            lines.add(Component.translatable("vehicle.mechanica.joint.click").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
