package com.mechanica.world.access;

import com.mechanica.config.MachineAccess;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.Owner;
import com.mechanica.data.PersistentBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Permissoes das maquinas, sempre decididas no servidor. A protecao do spawn e os mods de terreno agem antes, no clique e na
 * quebra comuns do jogo; esta regra se soma a eles.
 */
public final class AccessControl {
    private static final int OPERATOR_LEVEL = 2;
    /** Distancia maxima para ler a tela de um bloco. */
    private static final double SCREEN_REACH = 8.0;

    private AccessControl() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(AccessControl::onBreak);
        NeoForge.EVENT_BUS.addListener(AccessControl::onExplosion);
    }

    /** Anota quem colocou o bloco. */
    public static void claim(Level level, BlockPos pos, LivingEntity placer) {
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof PersistentBlockEntity block) {
            block.setOwner(new Owner(player.getUUID(), player.getScoreboardName()));
        }
    }

    public static boolean allowed(Player player, BlockEntity block) {
        return !(block instanceof PersistentBlockEntity ours) || allowed(player, ours.owner());
    }

    /** @param owner nulo se o bloco nao tem dono */
    public static boolean allowed(Player player, Owner owner) {
        MachineAccess mode = mode();
        if (mode == MachineAccess.OPEN || owner == null) {
            return true;
        }
        return mode.allows(true, owner.id().equals(player.getUUID()), sameTeam(player, owner), player.hasPermissions(OPERATOR_LEVEL));
    }

    /** O mesmo para um bloco que age sozinho, em nome de quem o colocou. @param actor nulo se ninguem o colocou */
    public static boolean allowed(Level level, Owner actor, BlockEntity block) {
        MachineAccess mode = mode();
        if (mode == MachineAccess.OPEN || !(block instanceof PersistentBlockEntity ours) || ours.owner() == null) {
            return true;
        }
        if (actor == null) {
            return false;
        }
        PlayerTeam team = level.getScoreboard().getPlayersTeam(actor.name());
        return mode.allows(true, ours.owner().id().equals(actor.id()), team != null && team == level.getScoreboard().getPlayersTeam(ours.owner().name()), false);
    }

    /** O mesmo que {@link #allowed}, avisando o jogador da recusa. Um bloco com dados ilegiveis so um administrador no criativo
     * pode mexer: quebra-lo apagaria a copia preservada. */
    public static boolean check(Player player, BlockEntity block) {
        if (block instanceof PersistentBlockEntity ours && ours.hasUnreadableData()) {
            player.displayClientMessage(Component.translatable("machine.mechanica.unreadable"), true);
            return player.isCreative() && player.hasPermissions(OPERATOR_LEVEL);
        }
        boolean allowed = allowed(player, block);
        if (!allowed) {
            player.displayClientMessage(Component.translatable("machine.mechanica.not_yours", ((PersistentBlockEntity) block).owner().name()), true);
        }
        return allowed;
    }

    /** Pode continuar lendo a tela deste bloco? Vale para cada pedido, nao so ao abrir. */
    public static boolean canWatch(Player player, BlockPos pos) {
        return player.level().isLoaded(pos) && player.distanceToSqr(Vec3.atCenterOf(pos)) <= SCREEN_REACH * SCREEN_REACH
                && allowed(player, player.level().getBlockEntity(pos));
    }

    private static MachineAccess mode() {
        return MechanicaConfig.serverSettings().machineAccess();
    }

    /** Pelo nome, porque o dono pode estar desconectado. */
    private static boolean sameTeam(Player player, Owner owner) {
        PlayerTeam team = player.getScoreboard().getPlayersTeam(player.getScoreboardName());
        return team != null && team == player.getScoreboard().getPlayersTeam(owner.name());
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        BlockEntity block = event.getLevel().getBlockEntity(event.getPos());
        if (block != null && !check(event.getPlayer(), block)) {
            event.setCanceled(true);
        }
    }

    /** Sem isto bastaria uma dinamite para passar pela regra. */
    private static void onExplosion(ExplosionEvent.Detonate event) {
        boolean locked = mode() != MachineAccess.OPEN;
        event.getAffectedBlocks().removeIf(pos -> event.getLevel().getBlockEntity(pos) instanceof PersistentBlockEntity block
                && (block.hasUnreadableData() || locked && block.owner() != null));
    }
}
