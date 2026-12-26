package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.Mobility;
import com.mechanica.structures.selection.StructureView;
import com.mechanica.world.access.AccessControl;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Cola forte. Dois cliques marcam os cantos de uma caixa, e tudo que se encosta dentro dela fica colado. Agachado, cancela a
 * marcacao ou solta o bloco clicado.
 */
public final class StrongGlueItem extends Item {
    /** Maior lado da caixa (blocos). */
    private static final int MAX_BOX = 64;
    /** Maior volume (blocos). */
    private static final int MAX_VOLUME = 24 * 24 * 24;
    private static final Face[] FORWARD = {Face.UP, Face.SOUTH, Face.EAST};
    private static final String KEY = "glue.mechanica.";
    /** Primeiro canto de cada jogador; some quando ele sai. */
    private static final Map<Player, GlobalPos> CORNERS = new WeakHashMap<>();

    public StrongGlueItem(Item.Properties properties) {
        super(properties);
    }

    /** Comprida o bastante para um caminhao, sem deixar a conta crescer demais. */
    public static boolean fits(GridBox box) {
        long volume = (box.max().x() - box.min().x() + 1L) * (box.max().y() - box.min().y() + 1L) * (box.max().z() - box.min().z() + 1L);
        return box.extent() <= MAX_BOX && volume <= MAX_VOLUME;
    }

    /** Canto ja marcado neste mundo, ou nulo. */
    static BlockPos corner(Player player) {
        GlobalPos p = CORNERS.get(player);
        return p == null || p.dimension() != player.level().dimension() ? null : p.pos();
    }

    /** Antes do bloco: colar um bau nao pode abri-lo. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && context.getLevel() instanceof ServerLevel level) {
            player.displayClientMessage(player.isShiftKeyDown() ? release(level, player, context.getClickedPos()) : click(level, player, stack, context), true);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static Component release(ServerLevel level, Player player, BlockPos pos) {
        if (CORNERS.remove(player) != null) {
            return Component.translatable(KEY + "cancelled");
        }
        if (!mayGlue(level, player, pos)) {
            return Component.translatable(KEY + "denied");
        }
        return Component.translatable(KEY + "released", GlueData.get(level).unglue(LevelStructureView.toGridPos(pos)));
    }

    private static Component click(ServerLevel level, Player player, ItemStack stack, UseOnContext context) {
        BlockPos pos = context.getClickedPos().immutable();
        BlockPos first = corner(player);
        if (first == null) {
            CORNERS.put(player, GlobalPos.of(level.dimension(), pos));
            return Component.translatable(KEY + "corner");
        }
        GridBox box = GridBox.between(LevelStructureView.toGridPos(first), LevelStructureView.toGridPos(pos));
        if (!fits(box)) {
            return Component.translatable(KEY + "too_large", MAX_BOX, MAX_VOLUME);
        }
        CORNERS.remove(player);
        int count = GlueData.get(level).add(bonds(level, player, box));
        if (count == 0) {
            return Component.translatable(KEY + "nothing");
        }
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        return Component.translatable(KEY + "done", count);
    }

    /** Uma cola entre cada par de blocos encostados que podem se mover. */
    private static List<Bond> bonds(ServerLevel level, Player player, GridBox box) {
        StructureView view = StructureManager.get(level).view();
        Set<GridPos> blocks = new HashSet<>();
        for (BlockPos p : BlockPos.betweenClosed(LevelStructureView.toBlockPos(box.min()), LevelStructureView.toBlockPos(box.max()))) {
            GridPos pos = LevelStructureView.toGridPos(p);
            if (view.isLoaded(pos) && movable(view.traits(pos)) && mayGlue(level, player, p)) {
                blocks.add(pos);
            }
        }
        List<Bond> out = new ArrayList<>();
        for (GridPos pos : blocks) {
            for (Face face : FORWARD) {
                if (blocks.contains(pos.relative(face))) {
                    out.add(new Bond(pos, face));
                }
            }
        }
        return out;
    }

    private static boolean movable(BlockTraits t) {
        return t.mobility() == Mobility.MOVABLE || t.mobility() == Mobility.TERRAIN;
    }

    private static boolean mayGlue(ServerLevel level, Player player, BlockPos pos) {
        BlockEntity block = level.getBlockEntity(pos);
        return player.mayBuild() && level.mayInteract(player, pos) && (block == null || AccessControl.allowed(player, block));
    }
}
