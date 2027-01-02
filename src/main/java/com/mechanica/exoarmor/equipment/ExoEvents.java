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
    /** Energia gasta por uso desde o ultimo passo eletrico (propulsores, ima, reparo), por jogador (J): paga no proximo segundo. */
    private static final Map<Player, Double> DRAW = new WeakHashMap<>();
    /** Alcance do ima de cada jogador neste segundo (0 desligado). */
    private static final Map<Player, Double> MAGNET = new WeakHashMap<>();
    /** Integridade que o reparador ainda pode devolver com as chapas ja gastas, por jogador. */
    private static final Map<Player, Double> REPAIR_CREDIT = new WeakHashMap<>();
    /** Estado exato dos propulsores no servidor, por jogador e peitoral (o item so recebe quando muda o bastante). */
    private static final Map<Player, Held> THRUST = new WeakHashMap<>();
    private record Held(ItemStack chest, com.mechanica.exoarmor.mechanics.ExoThrusters.State state) {}
    /** Quando o jogador usou o impulso pela ultima vez (tick): um por segundo. */
    private static final Map<Player, Long> DASHED = new WeakHashMap<>();
    /** Velocidade de salto a mais por propulsor (blocos/tick): o salto normal e 0,42. */
    public static final double THRUST_JUMP = 0.12;
    /** Altura de queda que cada propulsor freia (blocos). */
    public static final double THRUST_BRAKE = 4.0;
    /** Reparo: 0,5% da estrutura por segundo, 10% por chapa de aco, 150 W. */
    public static final double REPAIR_RATE = 0.005;
    public static final double REPAIR_PER_PLATE = 0.10;
    public static final double REPAIR_WATTS = 150.0;
    /** A bateria auxiliar entrega ate 400 W para a principal abaixo de 90% e recarrega a 150 W acima de 97%. */
    public static final double AUX_FEED = 400.0;
    public static final double AUX_CHARGE = 150.0;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ExoEvents::onHurt);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onFall);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onTick);
        NeoForge.EVENT_BUS.addListener(ExoEvents::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) -> WORKED.put(e.getEntity(), e.getEntity().level().getGameTime()));
        NeoForge.EVENT_BUS.addListener(ExoEvents::onJump);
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
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(event.getEntity());
        worn.forEach((piece, c) -> after.put(piece, ExoWear.hit(piece, c, event.getAmount() / ((1.0 + loadout.plating(piece) / 3.0) * loadout.structure(piece)), worn.size()))); // placa extra e liga melhor: estrutura maior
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
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(event.getEntity());
        double distance = event.getDistance();
        if (event.getEntity() instanceof Player player && thrustReady(player, loadout)) { // propulsores freiam antes do chao, com o que o capacitor tem
            ItemStack chest = ExoStacks.wornChest(player);
            com.mechanica.exoarmor.mechanics.ExoThrusters.State st = thrust(player, chest);
            double kg = carriedKg(player, worn, loadout);
            double brake = Math.min(Math.min(Math.max(0.0, distance - 3.0), THRUST_BRAKE * loadout.thrust()),
                    st.locked() ? 0.0 : st.capacitor() * com.mechanica.exoarmor.mechanics.ExoThrusters.EFFICIENCY / (kg * ExoWear.GRAVITY));
            if (brake > 0.0) {
                setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.fire(st, com.mechanica.exoarmor.mechanics.ExoThrusters.jumpCost(kg, brake), 1.0));
                distance -= brake;
            }
        }
        ExoWear.Landing landing = ExoWear.land(distance, worn, loadout.dampers(), loadout.massKg());
        event.setDistance((float) landing.fallBlocks());
        if (landing.absorbedJoules() > 0.0) {
            ExoStacks.store(event.getEntity(), landing.worn());
            if (event.getEntity() instanceof Player player) {
                REGEN.merge(player, com.mechanica.exoarmor.energy.ExoRegen.landing(landing.absorbedJoules()) * loadout.landingRegen() / 0.30, Double::sum);
            }
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (player.tickCount % 2 == 0 && MAGNET.getOrDefault(player, 0.0) > 0.0) {
            magnet(player, MAGNET.get(player));
        }
        if (player.tickCount % 20 == 0) {
            second(player);
        }
    }

    /** Ima: puxa os itens soltos que cabem no inventario. Os que acabaram de ser jogados (com espera de coleta) ficam. */
    public static void magnet(Player player, double range) {
        int pulled = 0;
        for (net.minecraft.world.entity.item.ItemEntity item : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(range))) {
            if (item.hasPickUpDelay() || !item.isAlive() || (player.getInventory().getFreeSlot() < 0 && player.getInventory().getSlotWithRemainingSpace(item.getItem()) < 0)) {
                continue;
            }
            Vec3 to = player.position().add(0.0, 0.8, 0.0).subtract(item.position());
            if (to.lengthSqr() > range * range) {
                continue;
            }
            item.setDeltaMovement(to.normalize().scale(0.35));
            item.hasImpulse = true;
            pulled++;
        }
        if (pulled > 0) {
            DRAW.merge(player, 3.0 * pulled, Double::sum); // ~30 W por item puxado
        }
    }

    /** Salto com propulsores: velocidade a mais e a energia da altura ganha (m g h) sobre o rendimento. Cliente e servidor fazem o mesmo. */
    private static void onJump(net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.isShiftKeyDown()) {
            return;
        }
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(player);
        if (!thrustReady(player, loadout)) {
            return;
        }
        ItemStack chest = ExoStacks.wornChest(player);
        double base = player.getDeltaMovement().y;
        double boosted = base + THRUST_JUMP * loadout.thrust();
        double cost = com.mechanica.exoarmor.mechanics.ExoThrusters.jumpCost(carriedKg(player, ExoStacks.worn(player), loadout), jumpHeight(boosted) - jumpHeight(base));
        com.mechanica.exoarmor.mechanics.ExoThrusters.State st = thrust(player, chest);
        if (!com.mechanica.exoarmor.mechanics.ExoThrusters.canFire(st, cost)) {
            return; // capacitor vazio ou quente demais: salto normal
        }
        player.setDeltaMovement(player.getDeltaMovement().x, boosted, player.getDeltaMovement().z);
        if (player.level().isClientSide) {
            flames(player, 12);
        } else {
            setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.fire(st, cost, 0.5));
        }
    }

    /** Propulsores instalados, ligados nos ajustes e a eletronica de pe. */
    static boolean thrustReady(Player player, com.mechanica.exoarmor.modules.ExoLoadout loadout) {
        ItemStack chest = ExoStacks.wornChest(player);
        return loadout.thrust() > 0.0 && powered(chest) && ExoStacks.settings(chest).thrusters();
    }

    /** O estado dos propulsores: no servidor o exato da memoria, no cliente o do item. */
    public static com.mechanica.exoarmor.mechanics.ExoThrusters.State thrust(Player player, ItemStack chest) {
        Held h = player.level().isClientSide ? null : THRUST.get(player);
        return h != null && h.chest() == chest ? h.state() : ExoStacks.thrust(chest);
    }

    static void setThrust(Player player, ItemStack chest, com.mechanica.exoarmor.mechanics.ExoThrusters.State s) {
        THRUST.put(player, new Held(chest, s));
        ExoStacks.setThrust(chest, s);
    }

    /** Fogo e fumaca saindo das costas e dos pes. So no cliente. */
    public static void flames(Player player, int count) {
        net.minecraft.util.RandomSource r = player.getRandom();
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians(player.yBodyRot);
            double back = i % 2 == 0 ? 0.35 : 0.0; // metade nas costas, metade nos pes
            double x = player.getX() + Math.sin(a) * back + (r.nextDouble() - 0.5) * 0.3;
            double z = player.getZ() - Math.cos(a) * back + (r.nextDouble() - 0.5) * 0.3;
            double y = player.getY() + (i % 2 == 0 ? 0.9 : 0.05);
            player.level().addParticle(i % 3 == 0 ? net.minecraft.core.particles.ParticleTypes.SMOKE : net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, x, y, z, 0.0, -0.15, 0.0);
        }
    }

    /** Impulso horizontal para onde o jogador olha: ½·m·Δv² do capacitor, um por segundo. O servidor manda a velocidade. */
    public static boolean dash(Player player) {
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(player);
        long now = player.level().getGameTime();
        if (!thrustReady(player, loadout) || now - DASHED.getOrDefault(player, -100L) < 20) {
            return false;
        }
        ItemStack chest = ExoStacks.wornChest(player);
        double dv = com.mechanica.exoarmor.mechanics.ExoThrusters.DASH_PER_UNIT * loadout.thrust();
        double cost = com.mechanica.exoarmor.mechanics.ExoThrusters.dashCost(carriedKg(player, ExoStacks.worn(player), loadout), dv);
        com.mechanica.exoarmor.mechanics.ExoThrusters.State st = thrust(player, chest);
        if (!com.mechanica.exoarmor.mechanics.ExoThrusters.canFire(st, cost)) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        if (flat.lengthSqr() < 1.0e-4) {
            return false;
        }
        flat = flat.normalize().scale(dv / 20.0); // m/s em blocos por tick
        player.setDeltaMovement(player.getDeltaMovement().add(flat.x, 0.12, flat.z));
        player.hurtMarked = true;
        DASHED.put(player, now);
        setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.fire(st, cost, 0.5));
        return true;
    }

    /** Planar: o cliente segura a descida e avisa a cada poucos ticks; o servidor cobra do capacitor e zera a queda controlada. */
    public static boolean hover(Player player, int ticks) {
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(player);
        if (!thrustReady(player, loadout) || ticks <= 0 || ticks > 10) {
            return false;
        }
        ItemStack chest = ExoStacks.wornChest(player);
        double cost = com.mechanica.exoarmor.mechanics.ExoThrusters.hoverCost(carriedKg(player, ExoStacks.worn(player), loadout), ticks / 20.0);
        com.mechanica.exoarmor.mechanics.ExoThrusters.State st = thrust(player, chest);
        if (!com.mechanica.exoarmor.mechanics.ExoThrusters.canFire(st, cost)) {
            return false;
        }
        setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.fire(st, cost, ticks / 20.0));
        player.resetFallDistance();
        return true;
    }

    /** Altura de um salto pela velocidade inicial, com a gravidade e o arrasto do jogo (0,08 e 0,98 por tick). */
    static double jumpHeight(double v) {
        double h = 0.0;
        while (v > 0.0) {
            h += v;
            v = (v - 0.08) * 0.98;
        }
        return h;
    }

    /** Massa que sobe ou desce com o jogador: corpo, armadura, bateria e modulos. */
    static double carriedKg(Player player, Map<ExoPiece, ExoCondition> worn, com.mechanica.exoarmor.modules.ExoLoadout loadout) {
        ItemStack chest = ExoStacks.wornChest(player);
        ExoCell cell = chest.isEmpty() ? null : ExoStacks.cell(chest);
        return ExoWear.BODY_KG + worn.keySet().stream().mapToDouble(ExoPiece::massKg).sum() + (cell == null ? 0.0 : cell.massKg()) + loadout.massKg()
                + com.mechanica.backpack.minecraft.BackpackEquipment.massKg(chest);
    }

    /** A eletronica esta ligada e acima da reserva do perfil: o que os propulsores precisam. Le o ultimo passo, no cliente tambem. */
    public static boolean powered(ItemStack chest) {
        if (chest.isEmpty() || ExoStacks.cell(chest) == null) {
            return false;
        }
        ExoPowerState p = ExoStacks.power(chest);
        return com.mechanica.exoarmor.energy.ExoPower.on(p.mask(), com.mechanica.exoarmor.energy.ExoLoad.PROCESSOR) && p.charge() >= ExoStacks.settings(chest).profile().reserve();
    }

    /** Um segundo da armadura no servidor: peso, energia e desgaste da caminhada. Publico para os testes no jogo. */
    public static void second(Player player) {
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player);
        ItemStack chest = ExoStacks.wornChest(player);
        ExoCell cell = chest.isEmpty() ? null : ExoStacks.cell(chest);
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(player);
        boolean modulesOn = !chest.isEmpty() && ExoStacks.power(chest).modules() > 0.0F && ExoStacks.power(chest).modules() + 0.5F >= loadout.moduleWatts();
        ExoSettings settings = chest.isEmpty() ? ExoSettings.DEFAULT : ExoStacks.settings(chest);
        MAGNET.put(player, modulesOn || loadout.moduleWatts() == 0.0 && powered(chest) ? Math.min(loadout.magnetRange(), settings.magnetRange()) : 0.0);
        if (loadout.autoRepair() && settings.repair() && powered(chest)) {
            repair(player, worn);
            worn = ExoStacks.worn(player);
        }
        // a bateria pesa nas costas; o suporte reforcado passa metade para a estrutura
        double backKg = (cell == null ? 0.0 : cell.massKg() * (loadout.heavyBattery() ? 0.5 : 1.0)) + loadout.massKg()
                + com.mechanica.backpack.minecraft.BackpackEquipment.massKg(chest); // a mochila e o que tem dentro
        Vec3 now = player.position();
        Vec3 before = LAST.put(player, now);
        if (before != null && player.onGround() && before.y - now.y > 0.0 && before.y - now.y < 4.0 && (worn.containsKey(ExoPiece.LEGGINGS) || worn.containsKey(ExoPiece.BOOTS))) {
            double kg = carriedKg(player, worn, loadout);
            REGEN.merge(player, com.mechanica.exoarmor.energy.ExoRegen.descent(kg, before.y - now.y) * loadout.descentRegen() / 0.10, Double::sum); // descida a pe
        }
        double speed = before == null || !player.onGround() ? 0.0 : Math.min(12.0, Math.hypot(now.x - before.x, now.z - before.z));
        double legsAssist = mechanics(player, worn, chest, cell, speed, modulesOn ? loadout : loadout.unpowered(), backKg);
        weight(player, worn, backKg, legsAssist);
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
    private static double electrics(Player player, Map<ExoPiece, ExoCondition> worn, ItemStack chest, ExoCell cell, double actuatorWanted,
            com.mechanica.exoarmor.modules.ExoLoadout loadout) {
        double regen = REGEN.getOrDefault(player, 0.0);
        REGEN.put(player, 0.0);
        double draw = DRAW.getOrDefault(player, 0.0);
        DRAW.put(player, 0.0);
        double thrustUnits = loadout.thrust();
        com.mechanica.exoarmor.mechanics.ExoThrusters.State thrust = chest.isEmpty() ? null : thrust(player, chest);
        if (cell == null) {
            if (thrust != null && (thrustUnits > 0.0 || thrust.kelvin() > ambientKelvin(player) + 1.0)) {
                setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.step(thrust, thrustUnits, 0.0, ambientKelvin(player), loadout.extraCooling(), 1.0));
            }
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
        // bateria auxiliar: segura a principal acima de 90% e recarrega dela quando esta cheia (conversor de 95%)
        double auxCap = loadout.auxCapacity();
        double aux = Math.min(ExoStacks.aux(chest), auxCap);
        double soc = com.mechanica.electrical.storage.Battery.stateOfCharge(cell.tier().spec(), cell.state());
        double feed = 0.0;
        double auxCharge = 0.0;
        if (aux > 0.0 && soc < 0.9) {
            feed = Math.min(aux, AUX_FEED);
            aux -= feed;
        } else if (auxCap > 0.0 && soc > 0.97 && aux < auxCap) {
            auxCharge = Math.min(AUX_CHARGE, (auxCap - aux) / 0.95);
        }
        double fixed = loadout.moduleWatts();
        double capWant = thrustUnits > 0.0 && settings.thrusters() ? com.mechanica.exoarmor.mechanics.ExoThrusters.wants(thrust, thrustUnits, 1.0) : 0.0;
        com.mechanica.exoarmor.energy.ExoElectrics.Extras extras = new com.mechanica.exoarmor.energy.ExoElectrics.Extras(
                load -> load == com.mechanica.exoarmor.energy.ExoLoad.PROCESSOR ? loadout.processorWatts() : load == com.mechanica.exoarmor.energy.ExoLoad.HUD ? loadout.visorWatts() : load.watts(),
                loadout.distributorBonus(), fixed + draw + capWant + auxCharge);
        com.mechanica.exoarmor.energy.ExoElectrics.Step step = com.mechanica.exoarmor.energy.ExoElectrics.step(cell.tier(), cell.state(), wanted, settings.profile(), regen + feed * 0.95, 1.0, actuatorWanted, extras);
        ExoStacks.setCell(chest, cell.with(step.battery()));
        double spare = Math.max(0.0, step.moduleWatts() - fixed - draw);
        double capIn = Math.min(spare, capWant);
        aux += (spare - capIn) * 0.95;
        if (thrustUnits > 0.0 || thrust.kelvin() > ambientKelvin(player) + 1.0) {
            setThrust(player, chest, com.mechanica.exoarmor.mechanics.ExoThrusters.step(thrust, thrustUnits, capIn, ambientKelvin(player), loadout.extraCooling(), 1.0));
        }
        if (auxCap > 0.0 || ExoStacks.aux(chest) > 0.0) {
            if (Math.abs(aux - ExoStacks.aux(chest)) >= 1.0 || aux > auxCap) {
                chest.set(com.mechanica.registry.ModDataComponents.EXO_AUX.get(), Math.min(aux, auxCap));
            }
        }
        int shed = 0;
        for (com.mechanica.exoarmor.energy.ExoLoad l : step.plan().shed()) {
            shed |= l.bit();
        }
        ExoPowerState state = new ExoPowerState(step.plan().mask(), (float) (step.plan().watts() + step.actuatorWatts() + step.moduleWatts()), (float) regen, (float) step.charge(), shed,
                (float) Math.min(step.moduleWatts(), Math.max(fixed, 0.01)));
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
    private static double mechanics(Player player, Map<ExoPiece, ExoCondition> worn, ItemStack chest, ExoCell cell, double speed,
            com.mechanica.exoarmor.modules.ExoLoadout loadout, double backKg) {
        if (chest.isEmpty()) {
            electrics(player, worn, chest, cell, 0.0, loadout);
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
        double carried = ExoWear.felt(worn, backKg);
        java.util.List<com.mechanica.exoarmor.mechanics.ExoActuators.Need> needs = com.mechanica.exoarmor.mechanics.ExoActuators.needs(speed, carried, working, worn.keySet());
        double fly = com.mechanica.exoarmor.mechanics.ExoFlywheel.coast(mech.flywheel(), 1.0);
        com.mechanica.exoarmor.mechanics.ExoActuators.Request request = com.mechanica.exoarmor.mechanics.ExoActuators.request(needs, worn, kelvin, fly, 1.0, loadout);
        double granted = electrics(player, worn, chest, cell, request.electricWanted(), loadout);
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
            event.setNewSpeed((float) (event.getNewSpeed() * (1.0 + ExoStacks.loadout(player).miningAssist() * arms)));
        }
    }

    /**
     * Reparador automatico: a peca mais amassada recupera 0,5% por segundo, gastando chapas de aco do inventario (10% cada) e
     * 150 W. Sem chapa, para.
     */
    static void repair(Player player, Map<ExoPiece, ExoCondition> worn) {
        ExoPiece worst = null;
        for (Map.Entry<ExoPiece, ExoCondition> e : worn.entrySet()) {
            if (e.getValue().integrity() < 1.0 && (worst == null || e.getValue().integrity() < worn.get(worst).integrity())) {
                worst = e.getKey();
            }
        }
        if (worst == null) {
            return;
        }
        double credit = REPAIR_CREDIT.getOrDefault(player, 0.0);
        if (credit < REPAIR_RATE) {
            net.minecraft.world.item.Item plate = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "steel_plate"));
            int slot = -1;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).is(plate)) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) {
                return;
            }
            player.getInventory().removeItem(slot, 1);
            credit += REPAIR_PER_PLATE;
        }
        double gain = Math.min(REPAIR_RATE, 1.0 - worn.get(worst).integrity());
        REPAIR_CREDIT.put(player, credit - gain);
        DRAW.merge(player, REPAIR_WATTS, Double::sum);
        Map<ExoPiece, ExoCondition> after = new EnumMap<>(worn);
        after.put(worst, worn.get(worst).withIntegrity(worn.get(worst).integrity() + gain));
        ExoStacks.store(player, after);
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
