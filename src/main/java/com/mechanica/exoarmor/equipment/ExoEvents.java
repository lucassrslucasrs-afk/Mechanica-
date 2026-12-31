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
import net.minecraft.world.item.ItemStack;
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
    /** Energia que os geradores mandaram desde o ultimo passo eletrico, por jogador (J). */
    private static final Map<Player, Double> REGEN = new WeakHashMap<>();
    /** Visao noturna da armadura: mais de 10 s para nao piscar, renovada a cada segundo enquanto houver energia. */
    private static final int NIGHT_TICKS = 220;
    /** Quando o jogador quebrou ou bateu pela ultima vez (tick do jogo): os bracos trabalham por 2 s depois disso. */
    private static final Map<Player, Long> WORKED = new WeakHashMap<>();
    /** Desgaste dos atuadores ainda nao gravado, por jogador: grava quando passa de 0,01%. */
    private static final Map<Player, Map<ExoPiece, Double>> PENDING_WEAR = new WeakHashMap<>();
    private static final double WEAR_STEP = 1.0e-4;
    /** Quanto a mineracao fica mais rapida com os atuadores dos bracos no maximo: ajuda, nao torna instantaneo. */
    public static final double MINING_ASSIST = 0.30;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ExoEvents::onHurt);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onFall);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onTick);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) -> WORKED.put(e.getEntity(), e.getEntity().level().getGameTime()));
        ExoBatteries.register();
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
            if (event.getEntity() instanceof Player player) {
                REGEN.merge(player, com.mechanica.exoarmor.energy.ExoRegen.landing(landing.absorbedJoules()), Double::sum);
            }
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        second(player);
    }

    /** Um segundo da armadura no servidor: peso, energia e desgaste da caminhada. Publico para os testes no jogo. */
    public static void second(Player player) {
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player);
        ItemStack chest = ExoStacks.wornChest(player);
        ExoCell cell = chest.isEmpty() ? null : ExoStacks.cell(chest);
        Vec3 now = player.position();
        Vec3 before = LAST.put(player, now);
        if (before != null && player.onGround() && before.y - now.y > 0.0 && before.y - now.y < 4.0 && (worn.containsKey(ExoPiece.LEGGINGS) || worn.containsKey(ExoPiece.BOOTS))) {
            double kg = ExoWear.BODY_KG + worn.keySet().stream().mapToDouble(ExoPiece::massKg).sum() + (cell == null ? 0.0 : cell.massKg());
            REGEN.merge(player, com.mechanica.exoarmor.energy.ExoRegen.descent(kg, before.y - now.y), Double::sum); // descida a pe
        }
        double speed = before == null || !player.onGround() ? 0.0 : Math.min(12.0, Math.hypot(now.x - before.x, now.z - before.z));
        double legsAssist = mechanics(player, worn, chest, cell, speed);
        weight(player, worn, cell == null ? 0.0 : cell.massKg(), legsAssist);
        if (before == null || worn.isEmpty() || !player.onGround()) {
            return;
        }
        double step = Math.min(20.0, Math.hypot(now.x - before.x, now.z - before.z)); // teleporte nao conta
        double total = WALKED.merge(player, step, Double::sum);
        if (total < SAVE_EVERY_METERS) {
            return;
        }
        WALKED.put(player, 0.0);
        Map<ExoPiece, ExoCondition> fresh = ExoStacks.worn(player); // ja com o desgaste dos atuadores deste segundo
        Map<ExoPiece, ExoCondition> after = new EnumMap<>(fresh);
        for (ExoPiece legs : new ExoPiece[] {ExoPiece.LEGGINGS, ExoPiece.BOOTS}) {
            if (fresh.containsKey(legs)) {
                after.put(legs, ExoWear.walk(fresh.get(legs), total));
            }
        }
        ExoStacks.store(player, after);
    }

    /**
     * Um segundo da parte eletrica: o que pode ligar (peca vestida, inteira o bastante, interruptor), a bateria paga e os
     * geradores devolvem. Peca com a estrutura abaixo de 15% tem a eletronica danificada e nao liga.
     */
    private static double electrics(Player player, Map<ExoPiece, ExoCondition> worn, ItemStack chest, ExoCell cell, double actuatorWanted) {
        double regen = REGEN.getOrDefault(player, 0.0);
        REGEN.put(player, 0.0);
        if (cell == null) {
            nightVision(player, false);
            return 0.0;
        }
        ExoSettings settings = ExoStacks.settings(chest);
        java.util.Set<com.mechanica.exoarmor.energy.ExoLoad> wanted = java.util.EnumSet.noneOf(com.mechanica.exoarmor.energy.ExoLoad.class);
        for (com.mechanica.exoarmor.energy.ExoLoad load : com.mechanica.exoarmor.energy.ExoLoad.values()) {
            ExoCondition c = worn.get(load.piece());
            if (c != null && c.integrity() >= ELECTRONICS_FAIL && (load != com.mechanica.exoarmor.energy.ExoLoad.NIGHT_VISION || settings.nightVision())) {
                wanted.add(load);
            }
        }
        com.mechanica.exoarmor.energy.ExoElectrics.Step step = com.mechanica.exoarmor.energy.ExoElectrics.step(cell.tier(), cell.state(), wanted, settings.profile(), regen, 1.0, actuatorWanted);
        ExoStacks.setCell(chest, cell.with(step.battery()));
        int shed = 0;
        for (com.mechanica.exoarmor.energy.ExoLoad l : step.plan().shed()) {
            shed |= l.bit();
        }
        ExoPowerState state = new ExoPowerState(step.plan().mask(), (float) (step.plan().watts() + step.actuatorWatts()), (float) regen, (float) step.charge(), shed);
        if (state.differs(ExoStacks.power(chest))) {
            chest.set(com.mechanica.registry.ModDataComponents.EXO_POWER.get(), state);
        }
        nightVision(player, step.plan().on().contains(com.mechanica.exoarmor.energy.ExoLoad.NIGHT_VISION));
        return step.actuatorWatts();
    }

    /**
     * Os atuadores num segundo: o que as pernas e os bracos pedem, o volante paga primeiro, a bateria o resto (pelo perfil);
     * esquenta, gasta e guarda o resultado no peitoral. Devolve a parte do esforco das pernas feita pelos motores.
     */
    private static double mechanics(Player player, Map<ExoPiece, ExoCondition> worn, ItemStack chest, ExoCell cell, double speed) {
        if (chest.isEmpty()) {
            electrics(player, worn, chest, cell, 0.0);
            return 0.0;
        }
        ExoMechState mech = ExoStacks.mech(chest);
        Map<ExoPiece, Double> kelvin = new EnumMap<>(ExoPiece.class);
        double ambient = ambientKelvin(player);
        for (ExoPiece p : worn.keySet()) {
            float k = mech.kelvinOf(p.ordinal());
            kelvin.put(p, k > 0.0F ? k : ambient);
        }
        boolean working = player.level().getGameTime() - WORKED.getOrDefault(player, -1000L) < 40;
        double carried = ExoWear.felt(worn, cell == null ? 0.0 : cell.massKg());
        java.util.List<com.mechanica.exoarmor.mechanics.ExoActuators.Need> needs = com.mechanica.exoarmor.mechanics.ExoActuators.needs(speed, carried, working, worn.keySet());
        double fly = com.mechanica.exoarmor.mechanics.ExoFlywheel.coast(mech.flywheel(), 1.0);
        com.mechanica.exoarmor.mechanics.ExoActuators.Request request = com.mechanica.exoarmor.mechanics.ExoActuators.request(needs, worn, kelvin, fly, 1.0);
        double granted = electrics(player, worn, chest, cell, request.electricWanted());
        com.mechanica.exoarmor.mechanics.ExoActuators.Step step = com.mechanica.exoarmor.mechanics.ExoActuators.finish(request, granted, worn, kelvin, 1.0, ambient);
        fly = Math.max(0.0, fly - step.flywheelUsed());
        java.util.List<Float> temps = new java.util.ArrayList<>();
        for (ExoPiece p : ExoPiece.values()) {
            temps.add(step.kelvin().containsKey(p) ? step.kelvin().get(p).floatValue() : 0.0F);
        }
        com.mechanica.exoarmor.mechanics.ExoActuators.Need peak = step.peak();
        ExoMechState next = new ExoMechState((float) fly, temps, (float) step.mechanicalWatts(), (float) step.legs(), (float) step.arms(),
                peak == null ? -1 : peak.joint().ordinal(), peak == null ? 0.0F : (float) peak.torque(), peak == null ? 0.0F : (float) peak.rpm());
        if (next.differs(mech) || (Math.abs(next.flywheel() - mech.flywheel()) > 0.0F && fly == 0.0)) {
            chest.set(com.mechanica.registry.ModDataComponents.EXO_MECH.get(), next);
        }
        Map<ExoPiece, Double> pending = PENDING_WEAR.computeIfAbsent(player, k -> new EnumMap<>(ExoPiece.class));
        Map<ExoPiece, ExoCondition> wearNow = new EnumMap<>(worn);
        boolean store = false;
        for (Map.Entry<ExoPiece, ExoCondition> e : step.worn().entrySet()) {
            double lost = worn.get(e.getKey()).mechanism() - e.getValue().mechanism() + pending.getOrDefault(e.getKey(), 0.0);
            if (lost >= WEAR_STEP) {
                wearNow.put(e.getKey(), worn.get(e.getKey()).withMechanism(worn.get(e.getKey()).mechanism() - lost));
                pending.put(e.getKey(), 0.0);
                store = true;
            } else {
                pending.put(e.getKey(), lost);
            }
        }
        if (store) {
            ExoStacks.store(player, wearNow);
        }
        return needs.stream().anyMatch(n -> n.joint().leg()) ? step.legs() : mech.legs();
    }

    /** Temperatura do ar pelo bioma (K): a escala do jogo vai de 0 (neve) a 2 (deserto); 0,8 da ~20 C. */
    static double ambientKelvin(Player player) {
        return 273.15 + player.level().getBiome(player.blockPosition()).value().getBaseTemperature() * 25.0;
    }

    /** Assistencia de mineracao: os atuadores dos bracos deixam a quebra ate 30% mais rapida. Cliente e servidor leem o mesmo peitoral. */
    private static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        WORKED.put(player, player.level().getGameTime());
        ItemStack chest = ExoStacks.wornChest(player);
        if (chest.isEmpty() || ExoStacks.arms(chest) == null) {
            return;
        }
        double arms = ExoStacks.mech(chest).arms();
        if (arms > 0.0) {
            event.setNewSpeed((float) (event.getNewSpeed() * (1.0 + MINING_ASSIST * arms)));
        }
    }

    /** Estrutura abaixo da qual a eletronica da peca falha. */
    static final double ELECTRONICS_FAIL = 0.15;

    private static void nightVision(Player player, boolean on) {
        net.minecraft.world.effect.MobEffectInstance current = player.getEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
        if (on) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, NIGHT_TICKS, 0, true, false, true));
        } else if (current != null && current.isAmbient() && current.getDuration() <= NIGHT_TICKS) {
            player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION); // so a nossa; pocao continua
        }
    }

    /** Sem assistencia motorizada, o peso da armadura (e da bateria nas costas) deixa o jogador mais lento. */
    private static void weight(Player player, Map<ExoPiece, ExoCondition> worn, double extraKg, double assist) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double penalty = worn.isEmpty() ? 0.0 : ExoWear.speedPenalty(worn, extraKg) * (1.0 - Math.clamp(assist, 0.0, 1.0)); // o que os motores nao fazem, o jogador sente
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
