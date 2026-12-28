package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.Suspension;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Tire;
import net.minecraft.network.chat.MutableComponent;
import com.mechanica.structures.vehicle.WheelSize;
import com.mechanica.structures.vehicle.WheelSpec;
import com.mechanica.world.effect.Effects;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Roda com suspensao. O eixo aponta para {@code facing}, de lado em relacao a frente do veiculo. Um clique com a mao vazia troca a
 * suspensao, e com um pneu ou freio, o encaixa. Agachado, tira o pneu, depois os freios ou, na roda simples, troca o tamanho. O trem de pouso e uma roda pequena numa perna que se recolhe para dentro do bloco.
 */
public class WheelBlock extends HorizontalDirectionalBlock implements VehiclePart, EntityBlock {
    /** Indice em {@link Tire}. */
    public static final IntegerProperty TIRE = IntegerProperty.create("tire", 0, Tire.TIRES.size() - 1);
    /** Indice em {@link Suspension}. */
    public static final IntegerProperty SPRING = IntegerProperty.create("spring", 0, Suspension.values().length - 1);
    private static final double LEG_KG = 35.0;
    /** A parte de baixo rola sobre degraus de meio bloco em vez de bater neles. */
    private static final VoxelShape SOLID = Block.box(0, 8, 0, 16, 16, 16);
    /** As maiores passam por cima de um bloco inteiro. */
    private static final VoxelShape HIGH = Block.box(0, 12, 0, 16, 16, 16);

    private final boolean folds;
    private final MapCodec<WheelBlock> codec;

    public WheelBlock(boolean folds, BlockBehaviour.Properties properties) {
        super(properties);
        this.folds = folds;
        this.codec = simpleCodec(p -> new WheelBlock(folds, p));
        BlockState bare = stateDefinition.any().setValue(FACING, Direction.NORTH);
        bare = bare.hasProperty(TIRE) ? bare.setValue(TIRE, 0) : bare;
        registerDefaultState(bare.hasProperty(SPRING) ? bare.setValue(SPRING, 0) : bare);
    }

    /** O que da para saber so pelo bloco; os dados dele dizem mais numa suspensao por pecas. */
    public static WheelSpec spec(BlockState state) {
        return ((WheelBlock) state.getBlock()).spec(state, null);
    }

    static Tire tire(BlockState state) {
        return state.hasProperty(TIRE) ? Tire.values()[state.getValue(TIRE)] : spec(state).tire();
    }

    /** @param data dados do bloco, ou nulo */
    WheelSpec spec(BlockState state, CompoundTag data) {
        return new WheelSpec(tire(state), Suspension.values()[state.getValue(SPRING)], folds).with(VehiclePartBlockEntity.brake(data), VehiclePartBlockEntity.parking(data));
    }

    VehicleBlock vehicleBlock(BlockState state, CompoundTag data) {
        return VehicleBlock.wheel(spec(state, data));
    }

    /** E um trem de pouso. */
    public static boolean folds(BlockState state) {
        return state.getBlock() instanceof WheelBlock w && w.folds;
    }

    @Override
    protected MapCodec<? extends WheelBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TIRE, SPRING);
    }

    /** Num lado do veiculo, o eixo sai dele; embaixo, fica de lado para quem coloca. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getClockWise());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            if (player.isShiftKeyDown() && !folds) {
                if (!takeBrake(state, level, pos, player)) {
                    resize(state, level, pos, player);
                }
            } else {
                level.setBlock(pos, state.cycle(SPRING), Block.UPDATE_ALL);
                Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 1.0F);
            }
            WheelSpec spec = spec(level.getBlockState(pos));
            Component spring = Component.translatable("vehicle.mechanica.suspension." + spec.suspension().name().toLowerCase(Locale.ROOT));
            player.displayClientMessage((spec.tire().isPlain() ? Component.translatable("vehicle.mechanica.wheel", spec.tire().diameter(), spring)
                    : Component.translatable("vehicle.mechanica.wheel.fitted", name(spec.tire()), Math.round(100.0 * wear(level, pos)), spring)).append(brakes(level, pos)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Texto com os freios encaixados, para vir depois do resto. */
    static MutableComponent brakes(Level level, BlockPos pos) {
        MutableComponent out = Component.empty();
        if (level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b && b.brakes() != 0) {
            out.append(". ");
            if (b.brake() != null) {
                Component name = ModItems.BRAKES.get(b.brake()).get().getDescription();
                out.append(b.brakeWear() < 0.01 ? name : Component.translatable("vehicle.mechanica.rig.worn", name, Math.round(100.0 * b.brakeWear())));
            }
            if (b.parking()) {
                out.append(b.brake() == null ? "" : ", ").append(ModItems.BRAKES.get(Brake.PARKING).get().getDescription());
            }
        }
        return out;
    }

    /** Agachado e sem pneu, tira um freio por vez: primeiro o de estacionamento. @return havia algum */
    static boolean takeBrake(BlockState state, Level level, BlockPos pos, Player player) {
        if (state.hasProperty(TIRE) && !tire(state).isPlain() || !(level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b) || b.brakes() == 0) {
            return false;
        }
        Brake out = b.parking() ? Brake.PARKING : b.brake();
        player.getInventory().placeItemBackInInventory(WornItem.stack(ModItems.BRAKES.get(out).get(), b.parking() ? 0.0 : b.brakeWear()));
        b.setBrakes(b.parking() ? b.brake() : null, b.parking() ? b.brakeWear() : 0.0, false);
        Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.8F);
        return true;
    }

    /** Encaixa um freio, no lugar do que estiver ali. */
    private static void fitBrake(ItemStack stack, Brake brake, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b)) {
            return;
        }
        boolean hand = brake == Brake.PARKING;
        double wear = WornItem.wear(stack);
        Component name = stack.getHoverName();
        ItemStack back = hand ? b.parking() ? WornItem.stack(ModItems.BRAKES.get(brake).get(), 0.0) : ItemStack.EMPTY
                : b.brake() == null ? ItemStack.EMPTY : WornItem.stack(ModItems.BRAKES.get(b.brake()).get(), b.brakeWear());
        stack.consume(1, player);
        if (!back.isEmpty() && !player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(back);
        }
        b.setBrakes(hand ? b.brake() : brake, hand ? b.brakeWear() : wear, hand || b.parking());
        Effects.play(level, pos, ModSounds.HOLD, 0.7F, 1.0F);
        player.displayClientMessage(Component.translatable("vehicle.mechanica.tire.fitted", name), true);
    }

    /** Tira o pneu ou, na roda simples, troca o tamanho. */
    static void resize(BlockState state, Level level, BlockPos pos, Player player) {
        Tire tire = tire(state);
        if (!tire.isPlain()) {
            give(player, tire, level, pos);
        }
        level.setBlock(pos, state.setValue(TIRE, tire.isPlain() ? (state.getValue(TIRE) + 1) % WheelSize.values().length : 0), Block.UPDATE_ALL);
        Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.8F);
    }

    private static Component name(Tire tire) {
        return ModItems.TIRES.get(tire).get().getDescription();
    }

    private static double wear(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b ? b.wear() : 0.0;
    }

    /** Devolve o pneu, com o desgaste dele, e deixa a roda sem nenhum. */
    private static void give(Player player, Tire tire, Level level, BlockPos pos) {
        player.getInventory().placeItemBackInInventory(TireItem.stack(tire, wear(level, pos)));
        if (level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b) {
            b.setWear(0.0);
        }
    }

    /** Encaixa um pneu no lugar do que estiver ali. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!folds && stack.getItem() instanceof BrakeItem item) {
            if (!level.isClientSide) {
                fitBrake(stack, item.brake(), level, pos, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (folds || !(stack.getItem() instanceof TireItem item)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            Tire old = spec(state).tire();
            double wear = WornItem.wear(stack);
            stack.consume(1, player);
            if (!old.isPlain() && !player.hasInfiniteMaterials()) {
                give(player, old, level, pos);
            }
            level.setBlock(pos, state.setValue(TIRE, item.tire().ordinal()), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b) {
                b.setWear(wear);
            }
            Effects.play(level, pos, ModSounds.HOLD, 0.7F, 0.8F);
            player.displayClientMessage(Component.translatable("vehicle.mechanica.tire.fitted", name(item.tire())), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A roda, e o pneu que estiver nela. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> out = new ArrayList<>(super.getDrops(state, params));
        Tire tire = spec(state).tire();
        if (!tire.isPlain() && !tire.track() && !out.isEmpty()) {
            out.add(TireItem.stack(tire, params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof VehiclePartBlockEntity b ? b.wear() : 0.0));
        }
        if (!out.isEmpty() && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof VehiclePartBlockEntity b) {
            if (b.brake() != null) {
                out.add(WornItem.stack(ModItems.BRAKES.get(b.brake()).get(), b.brakeWear()));
            }
            if (b.parking()) {
                out.add(WornItem.stack(ModItems.BRAKES.get(Brake.PARKING).get(), 0.0));
            }
        }
        return out;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return folds ? Shapes.block() : spec(state).tire().diameter() == 1 ? SOLID : HIGH;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return vehicleBlock(state, null);
    }

    @Override
    public double massKg(BlockState state) {
        return spec(state).tire().massKg() + (folds ? LEG_KG : 0.0);
    }
}
