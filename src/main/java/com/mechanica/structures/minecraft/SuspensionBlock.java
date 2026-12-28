package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.Damper;
import com.mechanica.structures.vehicle.Rig;
import com.mechanica.structures.vehicle.Spring;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.WheelSpec;
import com.mechanica.world.effect.Effects;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
 * Roda com uma suspensao montada por pecas: mola, amortecedor e pneu se encaixam com um clique. Agachado e de mao vazia, sai uma por vez.
 * O bloco guarda a mola e se ha amortecedor, para desenhar; qual amortecedor e o desgaste de tudo ficam nos dados dele.
 */
public abstract class SuspensionBlock extends WheelBlock {
    public static final BooleanProperty DAMPER = BooleanProperty.create("damper");

    private final SuspensionKind kind;

    protected SuspensionBlock(SuspensionKind kind, BlockBehaviour.Properties properties) {
        super(false, properties);
        this.kind = kind;
        BlockState bare = defaultBlockState().setValue(DAMPER, false);
        registerDefaultState(fitted() == null ? bare : bare.setValue(fitted(), 0));
    }

    public static SuspensionBlock of(SuspensionKind kind, BlockBehaviour.Properties properties) {
        return switch (kind) {
            case LEAF -> new Leaf(kind, properties);
            case TORSION -> new Torsion(kind, properties);
            case AIR, HYDRAULIC -> new Air(kind, properties);
            default -> new Coil(kind, properties);
        };
    }

    /** Mola encaixada: 0 = nenhuma, e depois a posicao em {@link SuspensionKind#springs}. Nulo se ela nao leva mola. Chamado antes de o construtor acabar. */
    protected abstract IntegerProperty fitted();

    /** De mola helicoidal. */
    private static final class Coil extends SuspensionBlock {
        private static final IntegerProperty FITTED = IntegerProperty.create("spring", 0, 5);

        private Coil(SuspensionKind kind, BlockBehaviour.Properties properties) {
            super(kind, properties);
        }

        @Override
        protected IntegerProperty fitted() {
            return FITTED;
        }
    }

    private static final class Leaf extends SuspensionBlock {
        private static final IntegerProperty FITTED = IntegerProperty.create("spring", 0, 1);

        private Leaf(SuspensionKind kind, BlockBehaviour.Properties properties) {
            super(kind, properties);
        }

        @Override
        protected IntegerProperty fitted() {
            return FITTED;
        }
    }

    private static final class Torsion extends SuspensionBlock {
        private static final IntegerProperty FITTED = IntegerProperty.create("spring", 0, 1);

        private Torsion(SuspensionKind kind, BlockBehaviour.Properties properties) {
            super(kind, properties);
        }

        @Override
        protected IntegerProperty fitted() {
            return FITTED;
        }
    }

    private static final class Air extends SuspensionBlock {
        private Air(SuspensionKind kind, BlockBehaviour.Properties properties) {
            super(kind, properties);
        }

        @Override
        protected IntegerProperty fitted() {
            return null;
        }
    }

    @Override
    protected MapCodec<? extends SuspensionBlock> codec() {
        return simpleCodec(p -> of(kind, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TIRE, DAMPER);
        if (fitted() != null) {
            builder.add(fitted());
        }
    }

    public SuspensionKind kind() {
        return kind;
    }

    /** Nulo se falta. */
    public Spring spring(BlockState state) {
        return fitted() == null || state.getValue(fitted()) == 0 ? null : kind.springs().get(state.getValue(fitted()) - 1);
    }

    /** O mesmo bloco com esta mola e com ou sem amortecedor, para montar cenas. */
    public BlockState with(BlockState state, Spring spring, boolean damper) {
        BlockState out = state.setValue(DAMPER, damper);
        return fitted() == null ? out : out.setValue(fitted(), spring == null ? 0 : kind.springs().indexOf(spring) + 1);
    }

    /** @param data dados do bloco, ou nulo */
    @Override
    WheelSpec spec(BlockState state, CompoundTag data) {
        Damper damper = !state.getValue(DAMPER) ? null : VehiclePartBlockEntity.damper(data);
        return new WheelSpec(tire(state), new Rig(kind, spring(state), damper, VehiclePartBlockEntity.setting(data))).with(VehiclePartBlockEntity.brake(data), VehiclePartBlockEntity.parking(data));
    }

    private static VehiclePartBlockEntity parts(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VehiclePartBlockEntity b ? b : null;
    }

    // ---------- cliques ----------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof SpringItem item) {
            if (!kind.springs().contains(item.spring())) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("vehicle.mechanica.rig.wrong", stack.getHoverName(), getName()), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                double wear = WornItem.wear(stack);
                Spring old = spring(state);
                ItemStack back = old == null ? ItemStack.EMPTY : WornItem.stack(ModItems.SPRINGS.get(old).get(), parts(level, pos).springWear());
                fit(stack, back, level.getBlockState(pos).setValue(fitted(), kind.springs().indexOf(item.spring()) + 1), level, pos, player);
                parts(level, pos).setSpringWear(wear);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof DamperItem item) {
            if (!level.isClientSide) {
                double wear = WornItem.wear(stack);
                ItemStack back = !state.getValue(DAMPER) ? ItemStack.EMPTY : damperStack(parts(level, pos));
                fit(stack, back, state.setValue(DAMPER, true), level, pos, player);
                parts(level, pos).setDamper(item.damper(), wear, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    private static ItemStack damperStack(VehiclePartBlockEntity parts) {
        return WornItem.stack(ModItems.DAMPERS.get(parts.damper()).get(), parts.damperWear());
    }

    /** Gasta o que esta na mao, devolve o que sai e troca o bloco. */
    private static void fit(ItemStack stack, ItemStack back, BlockState now, Level level, BlockPos pos, Player player) {
        Component name = stack.getHoverName();
        stack.consume(1, player);
        if (!back.isEmpty() && !player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(back);
        }
        level.setBlock(pos, now, Block.UPDATE_ALL);
        Effects.play(level, pos, ModSounds.HOLD, 0.7F, 1.0F);
        player.displayClientMessage(Component.translatable("vehicle.mechanica.tire.fitted", name), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        VehiclePartBlockEntity parts = parts(level, pos);
        if (level.isClientSide || parts == null) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isShiftKeyDown() && takeBrake(state, level, pos, player)) {
            player.displayClientMessage(describe(state, parts), true);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && tire(state).isPlain() && (state.getValue(DAMPER) || spring(state) != null)) { // o pneu sai primeiro
            boolean damper = state.getValue(DAMPER);
            player.getInventory().placeItemBackInInventory(damper ? damperStack(parts) : WornItem.stack(ModItems.SPRINGS.get(spring(state)).get(), parts.springWear()));
            level.setBlock(pos, damper ? state.setValue(DAMPER, false) : state.setValue(fitted(), 0), Block.UPDATE_ALL);
            if (damper) {
                parts.setDamper(null, 0.0, 1);
            } else {
                parts.setSpringWear(0.0);
            }
            Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.8F);
        } else if (player.isShiftKeyDown()) {
            resize(state, level, pos, player);
        } else if (state.getValue(DAMPER) && parts.damper() == Damper.ADJUSTABLE) {
            parts.setDamper(Damper.ADJUSTABLE, parts.damperWear(), (parts.setting() + 1) % Damper.SETTINGS);
            Effects.play(level, pos, ModSounds.ADJUST, 0.6F, 0.9F + 0.15F * parts.setting());
        }
        player.displayClientMessage(describe(level.getBlockState(pos), parts), true);
        return InteractionResult.SUCCESS;
    }

    private Component describe(BlockState state, VehiclePartBlockEntity parts) {
        Component none = Component.translatable("vehicle.mechanica.rig.none");
        Spring spring = spring(state);
        Component first = kind == SuspensionKind.AIR || kind == SuspensionKind.HYDRAULIC ? Component.translatable(kind == SuspensionKind.AIR ? "vehicle.mechanica.rig.bag" : "vehicle.mechanica.rig.strut")
                : spring == null ? none : worn(ModItems.SPRINGS.get(spring).get(), parts.springWear());
        Component second = !state.getValue(DAMPER) ? none : worn(ModItems.DAMPERS.get(parts.damper()).get(), parts.damperWear());
        if (state.getValue(DAMPER) && parts.damper() == Damper.ADJUSTABLE) {
            second = second.copy().append(", ").append(Component.translatable("vehicle.mechanica.rig.setting." + parts.setting()));
        }
        Tire tire = tire(state);
        Component third = tire.isPlain() ? Component.translatable("vehicle.mechanica.rig.plain", tire.diameter()) : worn(ModItems.TIRES.get(tire).get(), parts.wear());
        return Component.translatable("vehicle.mechanica.rig", first, second, third).append(brakes(parts.getLevel(), parts.getBlockPos()));
    }

    private static Component worn(Item item, double wear) {
        return wear < 0.01 ? item.getDescription() : Component.translatable("vehicle.mechanica.rig.worn", item.getDescription(), Math.round(100.0 * wear));
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> out = new ArrayList<>(super.getDrops(state, params));
        if (!out.isEmpty() && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof VehiclePartBlockEntity parts) {
            if (spring(state) != null) {
                out.add(WornItem.stack(ModItems.SPRINGS.get(spring(state)).get(), parts.springWear()));
            }
            if (state.getValue(DAMPER)) {
                out.add(damperStack(parts));
            }
        }
        return out;
    }

    @Override
    public double massKg(BlockState state) {
        Spring spring = spring(state);
        return super.massKg(state) + kind.massKg() + (spring == null ? 0.0 : spring.massKg()) + (state.getValue(DAMPER) ? Damper.REINFORCED.massKg() : 0.0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.rig." + kind.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        if (kind == SuspensionKind.AIR || kind == SuspensionKind.HYDRAULIC) {
            lines.add(Component.translatable("vehicle.mechanica.rig.holds", String.format(Locale.ROOT, "%.0f", (kind == SuspensionKind.AIR ? SuspensionKind.BAG_KG : SuspensionKind.STRUT_KG) / 1000.0)).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("vehicle.mechanica.rig.factor", String.format(Locale.ROOT, "%.0f", 100.0 * kind.strength()), String.format(Locale.ROOT, "%.0f", 100.0 * kind.travel())).withStyle(ChatFormatting.GRAY));
        }
    }
}
