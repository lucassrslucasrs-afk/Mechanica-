package com.mechanica.structures.minecraft;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Acabamento de um veiculo: muda a cara dele, pesa pouco e o segura como a lataria. Um corante o pinta, e um clique de mao vazia troca o
 * acabamento; agachado, a porta em vez disso troca o acabamento e, em pe, abre.
 */
public final class TrimBlock extends HorizontalDirectionalBlock implements FixedMass {
    /** A frente de todas e o norte; as caixas sao de quem esta virado para la (em pixels). */
    public enum Kind {
        BUMPER("bumper", 14.0, 0, 3, 6, 16, 12, 16),
        FENDER("fender", 8.0, 0, 8, 0, 16, 16, 16),
        HOOD("hood", 9.0, 0, 0, 0, 16, 11, 16),
        GRILLE("grille", 8.0, 0, 0, 10, 16, 16, 16),
        DOOR("cab_door", 12.0, 0, 0, 13, 16, 16, 16),
        LADDER("side_ladder", 7.0, 1, 0, 12, 15, 16, 16),
        ROLL_BAR("roll_bar", 16.0, 0, 0, 5, 16, 16, 11),
        RACK("roof_rack", 9.0, 0, 0, 0, 16, 6, 16),
        BRACKET("body_bracket", 5.0, 5, 0, 5, 11, 16, 16),
        DASHBOARD("dashboard", 6.0, 0, 4, 6, 16, 14, 16);

        private final String id;
        private final double massKg;
        private final double[] box;

        Kind(String id, double massKg, double... box) {
            this.id = id;
            this.massKg = massKg;
            this.box = box;
        }

        public String id() {
            return id;
        }

        private VoxelShape shape(Direction front) {
            return switch (front) {
                case SOUTH -> Block.box(16 - box[3], box[1], 16 - box[5], 16 - box[0], box[4], 16 - box[2]);
                case EAST -> Block.box(16 - box[5], box[1], box[0], 16 - box[2], box[4], box[3]);
                case WEST -> Block.box(box[2], box[1], 16 - box[3], box[5], box[4], 16 - box[0]);
                default -> Block.box(box[0], box[1], box[2], box[3], box[4], box[5]);
            };
        }
    }

    public enum Finish implements StringRepresentable {
        PAINT, STEEL, WOOD;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Finish> FINISH = EnumProperty.create("finish", Finish.class);
    /** So da porta. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private final Kind kind;
    private final MapCodec<TrimBlock> codec;

    public TrimBlock(Kind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new TrimBlock(kind, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BodyPanelBlock.COLOR, DyeColor.WHITE).setValue(FINISH, Finish.PAINT).setValue(OPEN, false));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected MapCodec<TrimBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BodyPanelBlock.COLOR, FINISH, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye) || dye.getDyeColor() == state.getValue(BodyPanelBlock.COLOR) && state.getValue(FINISH) == Finish.PAINT) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(BodyPanelBlock.COLOR, dye.getDyeColor()).setValue(FINISH, Finish.PAINT), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean opens = kind == Kind.DOOR && !player.isShiftKeyDown();
            BlockState now = opens ? state.cycle(OPEN) : state.cycle(FINISH);
            level.setBlock(pos, now, Block.UPDATE_ALL);
            level.playSound(null, pos, opens ? now.getValue(OPEN) ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
            if (!opens) {
                player.displayClientMessage(Component.translatable("vehicle.mechanica.finish." + now.getValue(FINISH).getSerializedName()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Cor da tinta; sem ela, a do material. */
    public static int tint(BlockState state) {
        return state.getValue(FINISH) == Finish.PAINT ? BodyPanelBlock.tint(state) : -1;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? kind.shape(state.getValue(FACING).getClockWise()) : kind.shape(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    public double massKg(BlockState state) {
        return kind.massKg;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.trim").withStyle(ChatFormatting.GRAY));
    }
}
