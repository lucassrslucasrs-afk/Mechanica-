package com.mechanica.structures.minecraft;

import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cabo de aco, barra de reboque e mola pesada: clique num olhal (ou guincho, no mundo ou num veiculo) e depois em outro. A
 * ligacao fica com o comprimento de agora. Agachado, clicar num olhal solta o que esta preso nele.
 */
public final class TetherItem extends Item {
    private static final String FIRST = "mechanica_tether_first";
    private final TetherKind kind;

    public TetherItem(TetherKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public TetherKind kind() {
        return kind;
    }

    public static String id(TetherKind kind) {
        return switch (kind) {
            case CABLE -> "steel_cable";
            case TOW_BAR -> "tow_bar";
            case SPRING -> "heavy_spring";
            case ROPE -> "rope";
        };
    }

    public static Item item(TetherKind kind) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(com.mechanica.core.MechanicaConstants.MOD_ID, id(kind)));
    }

    /** Da para prender aqui: olhal ou guincho; a corda tambem amarra em cerca e mourao. */
    public static boolean holds(BlockState state) {
        return state.getBlock() instanceof AnchorBlock || state.getBlock() instanceof WinchBlock;
    }

    public static boolean holds(BlockState state, TetherKind kind) {
        return holds(state) || kind == TetherKind.ROPE && (state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.WallBlock);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!holds(ctx.getLevel().getBlockState(ctx.getClickedPos()), kind)) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel level && ctx.getPlayer() instanceof Player player) {
            click(level, player, ctx.getItemInHand(), Tether.End.world(LevelStructureView.toGridPos(ctx.getClickedPos())));
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    /** Um clique numa ponta (do mundo ou de um veiculo). */
    static void click(ServerLevel level, Player player, ItemStack stack, Tether.End here) {
        StructureManager manager = StructureManager.get(level);
        if (player.isShiftKeyDown()) {
            List<Tether> gone = manager.unlink(here);
            for (Tether t : gone) {
                ItemStack back = new ItemStack(item(t.kind()));
                if (!player.getInventory().add(back)) {
                    player.drop(back, false);
                }
            }
            player.displayClientMessage(Component.translatable("tether.mechanica.unlinked", gone.size()), true);
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        Tether.End first = first(stack);
        if (first == null) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("pos", new int[] {here.pos().x(), here.pos().y(), here.pos().z()});
            if (here.structure() != null) {
                t.putUUID("structure", here.structure());
            }
            t.putString("dim", level.dimension().location().toString());
            CompoundTag root = new CompoundTag();
            root.put(FIRST, t);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
            player.displayClientMessage(Component.translatable("tether.mechanica.first"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.2F);
            return;
        }
        stack.remove(DataComponents.CUSTOM_DATA);
        Tether made = manager.link(((TetherItem) stack.getItem()).kind, first, here);
        if (made == null) {
            player.displayClientMessage(Component.translatable("tether.mechanica.too_far", Math.round(((TetherItem) stack.getItem()).kind.maxLength())), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.translatable("tether.mechanica.linked", String.format(Locale.ROOT, "%.1f", made.length())), true);
        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    static Tether.End first(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag root = data.copyTag();
        if (!root.contains(FIRST)) {
            return null;
        }
        CompoundTag t = root.getCompound(FIRST);
        int[] p = t.getIntArray("pos");
        if (p.length != 3) {
            return null;
        }
        UUID s = t.hasUUID("structure") ? t.getUUID("structure") : null;
        return new Tether.End(s, new GridPos(p[0], p[1], p[2]));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return first(stack) != null; // brilha enquanto espera a segunda ponta
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tether.mechanica." + kind.name().toLowerCase(Locale.ROOT), Math.round(kind.maxLength()), Math.round(kind.breakingForce() / 1000)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tether.mechanica.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
