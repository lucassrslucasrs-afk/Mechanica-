package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.motor.MotorDesign;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.VehiclePart;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.world.access.AccessControl;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Motor eletrico montado peca por peca numa carcaca aberta. O rotor escolhido decide o rendimento e o arranque. */
public final class AssembledMotorBlock extends RotaryMachineBlock implements VehiclePart {
    /** O rotor instalado. */
    public enum Fitted implements StringRepresentable {
        NONE(null, null),
        COPPER(MotorDesign.Rotor.COPPER, ModItems.COPPER_ROTOR),
        MAGNET(MotorDesign.Rotor.MAGNET, ModItems.MAGNET_ROTOR);

        private final MotorDesign.Rotor rotor;
        private final Supplier<? extends Item> item;

        Fitted(MotorDesign.Rotor rotor, Supplier<? extends Item> item) {
            this.rotor = rotor;
            this.item = item;
        }

        MotorDesign.Rotor rotor() {
            return rotor;
        }

        Item item() {
            return item.get();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Nulo se o item nao e um rotor. */
        static Fitted of(ItemStack stack) {
            return stack.is(COPPER.item()) ? COPPER : stack.is(MAGNET.item()) ? MAGNET : null;
        }
    }

    static final int BEARINGS = 0;
    static final int STATOR = 1;
    static final int ROTOR_STEP = 2;
    static final int CONTROLLER = 3;
    /** Etapas prontas: rolamentos, estator, rotor e controlador. */
    public static final int COMPLETE = 4;
    public static final IntegerProperty PARTS = IntegerProperty.create("parts", 0, COMPLETE);
    public static final EnumProperty<Fitted> ROTOR = EnumProperty.create("rotor", Fitted.class);
    /** Quanto cada etapa soma ao numero do desenho na mochila com o rotor de imas. */
    private static final int MAGNET_LOOK = 10;
    private static final double[] MASS_SHARE = {0.3, 0.06, 0.34, 0.24, 0.06};

    private final MotorDesign.Casing casing;
    /** Conjuntos de cada peca: a carcaca industrial leva dois. */
    private final int sets;
    private final double massKg;
    private final MapCodec<AssembledMotorBlock> codec;

    public AssembledMotorBlock(MotorDesign.Casing casing, int sets, double massKg, BlockBehaviour.Properties properties) {
        super(properties);
        this.casing = casing;
        this.sets = sets;
        this.massKg = massKg;
        this.codec = simpleCodec(p -> new AssembledMotorBlock(casing, sets, massKg, p));
        registerDefaultState(defaultBlockState().setValue(PARTS, 0).setValue(ROTOR, Fitted.NONE));
    }

    @Override
    protected MapCodec<AssembledMotorBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PARTS, ROTOR);
    }

    /** O motor pronto; nulo se falta algo. */
    MotorDesign design(BlockState state) {
        Fitted rotor = state.getValue(ROTOR);
        return state.getValue(PARTS) < COMPLETE || rotor == Fitted.NONE ? null : new MotorDesign(casing, rotor.rotor());
    }

    /** As pecas de uma etapa. @param rotor o que esta ou estava instalado */
    ItemStack pieces(int step, Fitted rotor) {
        return switch (step) {
            case BEARINGS -> new ItemStack(ModItems.BEARING.get(), 2 * sets);
            case STATOR -> new ItemStack(ModItems.STATOR.get(), sets);
            case ROTOR_STEP -> new ItemStack(rotor.item(), sets);
            default -> new ItemStack(ModItems.MOTOR_CONTROLLER.get(), sets);
        };
    }

    /** O que falta agora, em palavras; na vez do rotor, os dois servem. */
    Component wanted(int step) {
        Component text = name(pieces(step, Fitted.COPPER));
        return step == ROTOR_STEP ? Component.translatable("electric.mechanica.build.either", text, name(pieces(step, Fitted.MAGNET))) : text;
    }

    private static Component name(ItemStack stack) {
        return stack.getCount() == 1 ? stack.getHoverName() : Component.literal(stack.getCount() + "x ").append(stack.getHoverName());
    }

    static boolean isPart(ItemStack stack) {
        return stack.is(ModItems.BEARING.get()) || stack.is(ModItems.STATOR.get()) || stack.is(ModItems.MOTOR_CONTROLLER.get()) || Fitted.of(stack) != null;
    }

    @Override
    public double massKg(BlockState state) {
        double share = 0.0;
        for (int i = 0; i <= state.getValue(PARTS); i++) {
            share += MASS_SHARE[i];
        }
        return massKg * share;
    }

    /** Num veiculo, com vento e alta tensao, ele da o dobro. */
    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        MotorDesign design = design(state);
        return design == null ? null : VehicleBlock.engine(EngineSize.of(design));
    }

    /** Dados de qualquer bloco: num motor destes, a chave fica desligada, para ele nao voltar ligado de um veiculo. */
    public static CompoundTag stopped(CompoundTag data, BlockState state) {
        if (state.getBlock() instanceof AssembledMotorBlock) {
            data.putBoolean(AssembledMotorBlockEntity.ON, false);
        }
        return data;
    }

    /** Lado do eixo. */
    public static Direction shaftSide(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    // ---------- cliques ----------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!isPart(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AssembledMotorBlockEntity motor && AccessControl.check(player, motor)) {
            motor.install(stack, player);
            player.displayClientMessage(motor.report(), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Mao vazia liga e desliga; agachado, tira a ultima peca. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AssembledMotorBlockEntity motor && AccessControl.check(player, motor)) {
            player.displayClientMessage(player.isShiftKeyDown() ? motor.takeOut(player) : motor.turnKey(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ---------- item ----------

    private static <T extends Comparable<T>> T packed(ItemStack stack, net.minecraft.world.level.block.state.properties.Property<T> property, T otherwise) {
        T value = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(property);
        return value == null ? otherwise : value;
    }

    public static int parts(ItemStack stack) {
        return packed(stack, PARTS, 0);
    }

    /** Numero do desenho do item. */
    public static int look(ItemStack stack) {
        return parts(stack) + (packed(stack, ROTOR, Fitted.NONE) == Fitted.MAGNET ? MAGNET_LOOK : 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        int done = parts(stack);
        Fitted rotor = packed(stack, ROTOR, Fitted.NONE);
        lines.add((done < COMPLETE || rotor == Fitted.NONE ? Component.translatable("vehicle.mechanica.build.item", done, COMPLETE, wanted(Math.min(done, CONTROLLER)))
                : AssembledMotorBlockEntity.ratings(new MotorDesign(casing, rotor.rotor()))).withStyle(ChatFormatting.GRAY));
    }

    // ---------- bloco ----------

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AssembledMotorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ASSEMBLED_MOTOR.get(), RotaryMachineBlockEntity::serverTick);
    }
}
