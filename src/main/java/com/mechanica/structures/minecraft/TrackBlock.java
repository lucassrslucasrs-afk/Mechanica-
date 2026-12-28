package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.TrackRole;
import com.mechanica.structures.vehicle.WheelSpec;
import com.mechanica.world.effect.Effects;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Roda de esteira. Varias em fila, viradas para o mesmo lado e com uma roda de ponta em cada extremo, levam uma esteira so: um clique com
 * ela em qualquer uma a encaixa em todas, e agachado, de mao vazia, ela sai. O bloco guarda a esteira e de que lados ela continua.
 */
public final class TrackBlock extends WheelBlock {
    /** 0 = sem esteira, e depois a posicao em {@link Tire#TRACKS}. */
    public static final IntegerProperty BELT = IntegerProperty.create("belt", 0, Tire.TRACKS.size());
    /** A esteira continua para a esquerda ou para a direita de quem olha para onde ela aponta. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    public static final int LONGEST = 12;

    private final TrackRole role;
    private final MapCodec<TrackBlock> codec;

    public TrackBlock(TrackRole role, BlockBehaviour.Properties properties) {
        super(false, properties);
        this.role = role;
        this.codec = simpleCodec(p -> new TrackBlock(role, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BELT, 0).setValue(LEFT, false).setValue(RIGHT, false));
    }

    public TrackRole role() {
        return role;
    }

    /** Nula sem esteira. */
    public static Tire belt(BlockState state) {
        return state.getValue(BELT) == 0 ? null : Tire.TRACKS.get(state.getValue(BELT) - 1);
    }

    /** O mesmo bloco com esta esteira, para montar cenas. */
    public static BlockState with(BlockState state, Tire belt, boolean left, boolean right) {
        return state.setValue(BELT, Tire.TRACKS.indexOf(belt) + 1).setValue(LEFT, left).setValue(RIGHT, right);
    }

    @Override
    protected MapCodec<TrackBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BELT, LEFT, RIGHT);
    }

    /** @param data dados do bloco, ou nulo */
    @Override
    WheelSpec spec(BlockState state, CompoundTag data) {
        return new WheelSpec(role, belt(state)).with(VehiclePartBlockEntity.brake(data), VehiclePartBlockEntity.parking(data));
    }

    @Override
    public double massKg(BlockState state) {
        return role.massKg() + (belt(state) == null ? 0.0 : belt(state).massKg());
    }

    /** Encostada noutra, aponta para o mesmo lado que ela: a fila sai reta. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState touched = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        return touched.getBlock() instanceof TrackBlock ? defaultBlockState().setValue(FACING, touched.getValue(FACING)) : super.getStateForPlacement(context);
    }

    // ---------- a fila ----------

    private static boolean beside(BlockState a, BlockState b) {
        return a.getBlock() instanceof TrackBlock && b.getBlock() instanceof TrackBlock && a.getValue(FACING) == b.getValue(FACING);
    }

    /** As rodas em fila com esta, da esquerda para a direita. @param joined so ate onde a esteira dela vai */
    static List<BlockPos> row(Level level, BlockPos pos, boolean joined) {
        Direction left = level.getBlockState(pos).getValue(FACING).getCounterClockWise();
        BlockPos first = pos;
        while (continues(level, first, left, joined)) {
            first = first.relative(left);
        }
        List<BlockPos> out = new ArrayList<>(List.of(first));
        while (continues(level, out.get(out.size() - 1), left.getOpposite(), joined)) {
            out.add(out.get(out.size() - 1).relative(left.getOpposite()));
        }
        return out;
    }

    private static boolean continues(Level level, BlockPos pos, Direction side, boolean joined) {
        BlockState here = level.getBlockState(pos);
        BlockState next = level.getBlockState(pos.relative(side));
        if (!beside(here, next)) {
            return false;
        }
        return !joined || here.getValue(BELT) != 0 && here.getValue(BELT).equals(next.getValue(BELT)) && here.getValue(side == here.getValue(FACING).getCounterClockWise() ? LEFT : RIGHT);
    }

    /** Tira a esteira desta roda e das ligadas a ela. @return o item dela, ou vazio */
    private static ItemStack strip(Level level, BlockPos pos) {
        Tire belt = belt(level.getBlockState(pos));
        if (belt == null) {
            return ItemStack.EMPTY;
        }
        double wear = 0.0;
        List<BlockPos> row = row(level, pos, true);
        boolean cut = level.getBlockState(row.get(0)).getValue(LEFT); // a ponta sumiu e ja levou a esteira
        for (BlockPos p : row) {
            if (level.getBlockEntity(p) instanceof VehiclePartBlockEntity b) {
                wear = Math.max(wear, b.wear());
                b.setWear(0.0);
            }
            level.setBlock(p, level.getBlockState(p).setValue(BELT, 0).setValue(LEFT, false).setValue(RIGHT, false), Block.UPDATE_ALL);
        }
        return cut ? ItemStack.EMPTY : WornItem.stack(ModItems.TRACKS.get(belt).get(), wear);
    }

    /** Por que nao da para por uma esteira nesta fila, ou nulo se da. */
    private static Component refuses(Level level, List<BlockPos> row) {
        if (row.size() < 2 || row.size() > LONGEST) {
            return Component.translatable("vehicle.mechanica.track.length", LONGEST);
        }
        boolean ends = role(level, row.get(0)).end() && role(level, row.get(row.size() - 1)).end();
        return ends ? null : Component.translatable("vehicle.mechanica.track.ends");
    }

    private static TrackRole role(Level level, BlockPos pos) {
        return ((TrackBlock) level.getBlockState(pos).getBlock()).role;
    }

    // ---------- cliques ----------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BrakeItem) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!(stack.getItem() instanceof TrackItem item)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            List<BlockPos> row = row(level, pos, false);
            Component problem = refuses(level, row);
            if (problem != null) {
                player.displayClientMessage(problem, true);
                return ItemInteractionResult.CONSUME;
            }
            double wear = WornItem.wear(stack);
            stack.consume(1, player);
            for (BlockPos p : row) {
                ItemStack old = strip(level, p);
                if (!old.isEmpty() && !player.hasInfiniteMaterials()) {
                    player.getInventory().placeItemBackInInventory(old);
                }
            }
            for (int i = 0; i < row.size(); i++) {
                level.setBlock(row.get(i), with(level.getBlockState(row.get(i)), item.belt(), i > 0, i < row.size() - 1), Block.UPDATE_ALL);
                if (level.getBlockEntity(row.get(i)) instanceof VehiclePartBlockEntity b) {
                    b.setWear(wear);
                }
            }
            Effects.play(level, pos, ModSounds.HOLD, 0.9F, 0.7F);
            player.displayClientMessage(describe(level, pos), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                ItemStack old = strip(level, pos);
                if (!old.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(old);
                    Effects.play(level, pos, ModSounds.ADJUST, 0.8F, 0.7F);
                } else {
                    takeBrake(state, level, pos, player);
                }
            }
            player.displayClientMessage(describe(level, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Que esteira ha, quanto se gastou e o que falta na fila. */
    private static Component describe(Level level, BlockPos pos) {
        List<BlockPos> row = row(level, pos, false);
        Tire belt = belt(level.getBlockState(pos));
        MutableComponent out;
        if (belt == null) {
            Component problem = refuses(level, row);
            out = Component.translatable("vehicle.mechanica.track.bare", row.size(), problem == null ? Component.translatable("vehicle.mechanica.track.ready") : problem);
        } else {
            double wear = level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b ? b.wear() : 0.0;
            out = Component.translatable("vehicle.mechanica.track.fitted", ModItems.TRACKS.get(belt).get().getDescription(), row.size(), Math.round(100.0 * wear));
            if (row.stream().noneMatch(p -> role(level, p) == TrackRole.TENSIONER)) {
                out.append(Component.translatable("vehicle.mechanica.track.loose"));
            }
        }
        return out.append(brakes(level, pos));
    }

    // ---------- quebrar ----------

    /** Quebrar uma roda solta a esteira inteira, uma vez so. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        super.playerWillDestroy(level, pos, state, player);
        if (level.isClientSide || state.getValue(BELT) == 0) {
            return state;
        }
        ItemStack belt = strip(level, pos);
        if (!player.hasInfiniteMaterials()) {
            Block.popResource(level, pos, belt);
        }
        return level.getBlockState(pos);
    }

    /** Quebrada por uma maquina ou explosao, so a primeira da fila leva a esteira junto. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> out = new ArrayList<>(super.getDrops(state, params));
        if (belt(state) != null && !state.getValue(LEFT) && !out.isEmpty()) {
            out.add(WornItem.stack(ModItems.TRACKS.get(belt(state)).get(), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof VehiclePartBlockEntity b ? b.wear() : 0.0));
        }
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica." + role.id()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.track.share", Math.round(100.0 * role.share())).withStyle(ChatFormatting.DARK_GREEN));
    }
}
