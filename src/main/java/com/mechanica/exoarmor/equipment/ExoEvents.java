package com.mechanica.exoarmor.equipment;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.core.ExoWear;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** O que acontece com a exoarmadura no servidor: golpes amassam as chapas, quedas gastam os amortecedores, andar gasta as juntas. */
public final class ExoEvents {
    private ExoEvents() {}

    static final ResourceLocation WEIGHT = ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "exo_weight");
    /** Andado desde a ultima gravacao, por jogador: so grava quando o desgaste acumulado vale a pena (~25 m). */
    private static final Map<Player, Double> WALKED = new WeakHashMap<>();
    private static final Map<Player, Vec3> LAST = new WeakHashMap<>();
    private static final double SAVE_EVERY_METERS = 25.0;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ExoEvents::onHurt);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onFall);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onTick);
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(event.getEntity());
        if (worn.isEmpty()) {
            return;
        }
        Map<ExoPiece, ExoCondition> after = new EnumMap<>(ExoPiece.class);
        worn.forEach((piece, c) -> after.put(piece, ExoWear.hit(piece, c, event.getAmount(), worn.size())));
        ExoStacks.store(event.getEntity(), after);
    }

    private static void onFall(LivingFallEvent event) {
        if (event.getEntity().level().isClientSide || event.getDistance() <= 0.0F) {
            return;
        }
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(event.getEntity());
        if (worn.isEmpty()) {
            return;
        }
        ExoWear.Landing landing = ExoWear.land(event.getDistance(), worn);
        event.setDistance((float) landing.fallBlocks());
        if (landing.absorbedJoules() > 0.0) {
            ExoStacks.store(event.getEntity(), landing.worn());
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player);
        weight(player, worn);
        Vec3 now = player.position();
        Vec3 before = LAST.put(player, now);
        if (before == null || worn.isEmpty() || !player.onGround()) {
            return;
        }
        double step = Math.min(20.0, Math.hypot(now.x - before.x, now.z - before.z)); // teleporte nao conta
        double total = WALKED.merge(player, step, Double::sum);
        if (total < SAVE_EVERY_METERS) {
            return;
        }
        WALKED.put(player, 0.0);
        Map<ExoPiece, ExoCondition> after = new EnumMap<>(worn);
        for (ExoPiece legs : new ExoPiece[] {ExoPiece.LEGGINGS, ExoPiece.BOOTS}) {
            if (worn.containsKey(legs)) {
                after.put(legs, ExoWear.walk(worn.get(legs), total));
            }
        }
        ExoStacks.store(player, after);
    }

    /** Sem assistencia motorizada, o peso da armadura deixa o jogador mais lento. */
    private static void weight(Player player, Map<ExoPiece, ExoCondition> worn) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double penalty = worn.isEmpty() ? 0.0 : ExoWear.speedPenalty(worn);
        if (penalty <= 0.0) {
            speed.removeModifier(WEIGHT);
        } else {
            speed.addOrUpdateTransientModifier(new AttributeModifier(WEIGHT, -penalty, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Para os testes: a lentidao aplicada agora (0 sem modificador). */
    public static double slowdown(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier m = speed == null ? null : speed.getModifier(WEIGHT);
        return m == null ? 0.0 : -m.amount();
    }

}
