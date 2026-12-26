package com.mechanica.structures.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lataria e casco de barco: chapas leves que seguram o veiculo como a armacao e se pintam com corante. A frente da lataria inclinada e o
 * lado baixo; a do casco inclinado e a proa, que avanca por cima da agua.
 */
public final class BodyPanelBlock extends HorizontalDirectionalBlock implements FixedMass {
    public enum Form { FULL, SLOPE, WINDSHIELD, BOW, WINDOW }

    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    private static final int STEPS = 4;

    private final Form form;
    private final double massKg;
    private final MapCodec<BodyPanelBlock> codec;

    public BodyPanelBlock(Form form, double massKg, BlockBehaviour.Properties properties) {
        super(properties);
        this.form = form;
        this.massKg = massKg;
        this.codec = simpleCodec(p -> new BodyPanelBlock(form, massKg, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(COLOR, DyeColor.WHITE));
    }

    @Override
    protected MapCodec<BodyPanelBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLOR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Entre duas janelas nao ha vidro. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbor, net.minecraft.core.Direction side) {
        return form == Form.WINDOW && neighbor.is(this) || super.skipRendering(state, neighbor, side);
    }

    /** Nao deixa a agua passar. */
    boolean sealed() {
        return form != Form.WINDSHIELD;
    }

    boolean sloped() {
        return form == Form.SLOPE || form == Form.BOW;
    }

    /** Um corante pinta uma peca. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye) || dye.getDyeColor() == state.getValue(COLOR)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(COLOR, dye.getDyeColor()), Block.UPDATE_ALL);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.DYE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Cor de um estado (RGB). */
    public static int tint(BlockState state) {
        return state.getValue(COLOR).getTextureDiffuseColor();
    }

    public static int tint(ItemStack stack) {
        DyeColor color = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(COLOR);
        return (color == null ? DyeColor.WHITE : color).getTextureDiffuseColor();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (form == Form.FULL || form == Form.WINDOW) {
            return Shapes.block();
        }
        VoxelShape out = Shapes.empty();
        for (int i = 0; i < STEPS; i++) { // sobe da frente para tras
            double a = 16.0 * i / STEPS;
            double b = 16.0 * (i + 1) / STEPS;
            double low = form == Form.SLOPE ? 0.0 : form == Form.BOW ? 16.0 - b : a;
            double high = form == Form.BOW ? 16.0 : b;
            out = Shapes.or(out, switch (state.getValue(FACING)) {
                case SOUTH -> Block.box(0, low, 16 - b, 16, high, 16 - a);
                case WEST -> Block.box(a, low, 0, b, high, 16);
                case EAST -> Block.box(16 - b, low, 0, 16 - a, high, 16);
                default -> Block.box(0, low, a, 16, high, b);
            });
        }
        return out;
    }

    @Override
    public double massKg(BlockState state) {
        return massKg;
    }
}
