package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.propulsion.MicroTurbine;
import com.mechanica.backpack.propulsion.PropulsionKind;
import com.mechanica.backpack.propulsion.PropulsionState;
import com.mechanica.backpack.propulsion.PropulsionSystem;
import com.mechanica.backpack.propulsion.SteamBoiler;
import com.mechanica.industrial.minecraft.FuelCanisterItem;
import com.mechanica.registry.ModDataComponents;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A propulsao no servidor, tick a tick. O estado do modulo fica em memoria enquanto o jogador voa e volta para o item a cada
 * 5 s de voo, ao parar e a cada 5 s parado (a caldeira esquenta mesmo parada). Abastece sozinho dos compartimentos: balde
 * d'agua (5 kg, volta o balde vazio), combustivel solido para a fornalha, galao para o tanque. A energia eletrica vem do
 * controlador da mochila ({@link BackpackPower}) e e cobrada na conta seguinte dele.
 *
 * <p>Validacao: o empuxo e decidido aqui, com os recursos daqui. So enquanto ele sai o servidor zera a contagem de "voando sem
 * permissao" e a queda; um cliente que subisse sem empuxo de verdade continua sendo pego pelo jogo.
 */
public final class BackpackPropulsion {
    private BackpackPropulsion() {}

    /** Um balde d'agua enche a caldeira (kg). */
    public static final double BUCKET_KG = 5.0;
    private static final Map<ServerPlayer, Runtime> RUN = new WeakHashMap<>();
    private static Field floating;

    static final class Runtime {
        BackpackData seenData;
        int slot = -1;
        PropulsionKind kind;
        BackpackModuleData data;
        boolean limited;
        boolean wasActive;
        long lastSave;
        BackpackNetwork.Input input = new BackpackNetwork.Input(false, 0.0F, 0.0F);
        double want;
        float shown = -1.0F;
        long shownAt;
        long inputTick = -100;
        double thrust;
        PropulsionSystem.Result last;
        double budgetW;
        double budgetJ;
        double charge;
        double pendingJ;
    }

    static Runtime runtime(ServerPlayer p) {
        return RUN.computeIfAbsent(p, k -> new Runtime());
    }

    public static void input(ServerPlayer p, BackpackNetwork.Input in) {
        Runtime r = runtime(p);
        r.input = in;
        r.inputTick = p.level().getGameTime();
    }

    /** O controlador eletrico passa o que sobrou de potencia e energia para as ventoinhas. */
    static void budget(ServerPlayer p, double watts, double joules, double charge) {
        Runtime r = runtime(p);
        r.budgetW = Math.max(0.0, watts);
        r.budgetJ = Math.max(0.0, joules);
        r.charge = charge;
    }

    /** Energia que a propulsao gastou desde a ultima conta (negativa: o alternador devolveu). Zera ao ler. */
    static double takePending(ServerPlayer p) {
        Runtime r = RUN.get(p);
        if (r == null) {
            return 0.0;
        }
        double j = r.pendingJ;
        r.pendingJ = 0.0;
        return j;
    }

    /** O registro do modulo neste espaco como ele esta agora (o da memoria, se e este que voa). */
    static BackpackModuleData current(ServerPlayer p, int slot, BackpackModuleData stored) {
        Runtime r = RUN.get(p);
        return r != null && r.slot == slot && r.data != null ? r.data : stored;
    }

    /** Uma ordem mudou o modulo (escolhas ou reparo): a memoria passa a ser esta. */
    static void replace(ServerPlayer p, BackpackModuleData d) {
        Runtime r = RUN.get(p);
        if (r != null && r.kind != null) {
            r.data = d;
        }
    }

    public static PropulsionSystem.Result last(ServerPlayer p) {
        Runtime r = RUN.get(p);
        return r == null ? null : r.last;
    }

    /** Chamado a cada tick do jogador pelo {@link BackpackPower}. */
    static void tick(ServerPlayer p, ItemStack chest, BackpackData d) {
        Runtime r = runtime(p);
        if (d != r.seenData) {
            find(p, r, chest, d);
        }
        if (r.kind == null) {
            if (p.tickCount % 20 == 0) {
                send(p, BackpackNetwork.View.NONE);
            }
            return;
        }
        long now = p.level().getGameTime();
        if (p.tickCount % 20 == 0) {
            refill(p, r, chest);
        }
        boolean fresh = now - r.inputTick <= 3 && r.input.armed();
        boolean can = r.data.enabled() && fresh && p.isAlive() && !p.isInWater() && !p.isInLava() && !p.isFallFlying() && !p.getAbilities().flying
                && !p.isPassenger() && !p.isSpectator();
        double health = r.data.health();
        double want = can ? Math.min(Math.min(r.input.throttle(), r.data.intensity() / 100.0), Math.min(r.data.thrustMode().cap(), health)) : 0.0;
        r.want = want;
        double joules = Math.max(0.0, r.budgetJ - r.pendingJ);
        PropulsionSystem.Supply supply = new PropulsionSystem.Supply(r.budgetW, joules, r.charge, r.data.enabled() && r.data.state().burnJ() > 0.0, r.data.electricFirst());
        PropulsionSystem.Result res = PropulsionSystem.step(r.kind, r.data.state(), want, supply, r.limited, 0.05);
        r.last = res;
        r.limited = res.limited();
        r.data = r.data.withState(res.state());
        r.pendingJ += res.electricJ();
        r.thrust = res.thrust();
        boolean active = res.thrust() > 0.0;
        if (active) {
            p.resetFallDistance();
            if (r.input.lift() > 0.2F) {
                notFloating(p);
            }
        }
        wear(r, res, supply);
        broadcast(p, r, res.thrust() / r.kind.maxThrust(), now);
        if (r.pendingJ > 0.25 * r.budgetJ + 1.0 || r.pendingJ < -20_000.0) {
            BackpackPower.touch(p); // cobrar antes que a conta da bateria fique para tras
        }
        if (active && now - r.lastSave >= 100 || r.wasActive && !active || now - r.lastSave >= BackpackPower.STEP_TICKS) {
            save(p, r, chest);
            r.lastSave = now;
        }
        r.wasActive = active;
        if (fresh || active || p.tickCount % 10 == 0) {
            send(p, view(p, r, d));
        }
    }

    /** Desgaste do passo: uso, calor e sobrecarga de cada peca. */
    private static void wear(Runtime r, PropulsionSystem.Result res, PropulsionSystem.Supply supply) {
        PropulsionState st = res.state();
        boolean steam = r.kind == PropulsionKind.STEAM;
        boolean venting = steam && st.boilerK() >= SteamBoiler.VALVE_K - 0.01 && st.water() > 0.0;
        boolean overA = venting || res.limited();
        boolean overB = res.electricJ() > 0.0 && res.electricJ() / 0.05 > 0.9 * supply.watts();
        double[] w = com.mechanica.backpack.propulsion.PropulsionWear.step(r.kind, r.data.wearA(), r.data.wearB(), res.thrust() / r.kind.maxThrust(),
                steam && st.boilerK() > 373.15, overA, overB, 0.05);
        r.data = r.data.withWear(w[0], w[1]);
    }

    /** Conta para quem esta perto que o jogador esta empurrando (so quando muda, ou a cada segundo enquanto empurra). */
    private static void broadcast(ServerPlayer p, Runtime r, double fraction, long now) {
        float f = Math.round(fraction * 20.0) / 20.0F;
        if (f != r.shown || f > 0.0F && now - r.shownAt >= 20) {
            r.shown = f;
            r.shownAt = now;
            BackpackNetwork.Active msg = new BackpackNetwork.Active(p.getId(), f, r.kind.ordinal());
            for (ServerPlayer other : p.serverLevel().players()) { // so quem esta perto e tem o mod
                if (other != p && other.distanceToSqr(p) < 128.0 * 128.0 && other.connection != null && other.connection.hasChannel(BackpackNetwork.Active.TYPE)) {
                    PacketDistributor.sendToPlayer(other, msg);
                }
            }
        }
    }

    /** Acha o modulo nos espacos de melhoria liberados (so quando o que esta gravado na mochila muda). */
    private static void find(ServerPlayer p, Runtime r, ItemStack chest, BackpackData d) {
        r.seenData = d;
        BackpackGeneration gen = d.gen();
        NonNullList<ItemStack> items = d.items();
        int slot = -1;
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            if (BackpackLayout.unlocked(i, gen) && items.get(i).getItem() instanceof BackpackPropulsionItem m && m.minGeneration() <= gen.level()) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            r.kind = null;
            r.slot = -1;
            return;
        }
        PropulsionKind kind = ((BackpackPropulsionItem) items.get(slot).getItem()).kind();
        if (slot != r.slot || kind != r.kind || r.data == null) {
            r.data = BackpackPropulsionItem.data(items.get(slot)); // modulo novo: o estado vem dele
        } else {
            // o mesmo modulo, com escolhas talvez mudadas pela tela: as escolhas vem do item, o estado e o daqui
            BackpackModuleData item = BackpackPropulsionItem.data(items.get(slot));
            r.data = r.data.withChoicesOf(item);
        }
        r.slot = slot;
        r.kind = kind;
    }

    private static void save(ServerPlayer p, Runtime r, ItemStack chest) {
        NonNullList<ItemStack> items = BackpackPower.Access.items(p, chest);
        ItemStack s = items.get(r.slot);
        if (!(s.getItem() instanceof BackpackPropulsionItem)) {
            return;
        }
        BackpackModuleData stored = BackpackPropulsionItem.data(s);
        if (stored.equals(r.data)) {
            return;
        }
        ItemStack copy = s.copy();
        copy.set(ModDataComponents.BACKPACK_MODULE.get(), r.data);
        items.set(r.slot, copy);
        BackpackPower.Access.commit(p, chest, items);
        r.seenData = chest.get(ModDataComponents.BACKPACK.get()); // a mudanca foi nossa: nao precisa procurar de novo
    }

    /** Agua, combustivel solido e galao dos compartimentos, quando faltam. */
    private static void refill(ServerPlayer p, Runtime r, ItemStack chest) {
        PropulsionState s = r.data.state();
        boolean steam = r.kind == PropulsionKind.STEAM;
        boolean liquid = r.kind == PropulsionKind.FUEL || r.kind == PropulsionKind.HYBRID;
        boolean needWater = steam && s.water() <= SteamBoiler.WATER_MAX - BUCKET_KG + 0.01;
        boolean needBurn = steam && r.data.enabled() && s.burnJ() < 30_000.0;
        boolean needTank = liquid && s.tankKg() < 0.01;
        if (!needWater && !needBurn && !needTank) {
            return;
        }
        NonNullList<ItemStack> items = BackpackPower.Access.items(p, chest);
        boolean changed = false;
        int water = BackpackLayout.Compartment.WATER.slot();
        int fuel = BackpackLayout.Compartment.FUEL.slot();
        if (needWater && items.get(water).is(Items.WATER_BUCKET)) {
            items.set(water, new ItemStack(Items.BUCKET));
            s = s.withWater(Math.min(SteamBoiler.WATER_MAX, s.water() + BUCKET_KG));
            changed = true;
        }
        ItemStack f = items.get(fuel);
        if (needBurn && s.water() > 0.0 && !f.isEmpty() && !(f.getItem() instanceof FuelCanisterItem)) { // sem agua nao acende
            int ticks = f.getBurnTime(RecipeType.SMELTING);
            if (ticks > 0) {
                ItemStack rest = f.getCraftingRemainingItem();
                ItemStack left = f.copy();
                left.shrink(1);
                items.set(fuel, left.isEmpty() ? rest : left);
                if (!left.isEmpty() && !rest.isEmpty() && !p.getInventory().add(rest)) {
                    p.drop(rest, false);
                }
                s = s.withBurn(s.burnJ() + ticks * SteamBoiler.J_PER_BURN_TICK);
                changed = true;
            }
        }
        if (needTank && f.getItem() instanceof FuelCanisterItem can) {
            ItemStack left = f.copy();
            left.shrink(1);
            items.set(fuel, left);
            s = s.withTank(MicroTurbine.TANK_KG, can.kind().heatingValueJPerKg());
            changed = true;
        }
        if (changed) {
            r.data = r.data.withState(s);
            r.seenData = null;
            BackpackPower.Access.commit(p, chest, items);
            save(p, r, chest);
            r.lastSave = p.level().getGameTime();
        }
    }

    private static BackpackNetwork.View view(ServerPlayer p, Runtime r, BackpackData d) {
        PropulsionState s = r.data.state();
        PropulsionSystem.Result res = r.last;
        double available = res == null ? 0.0 : Math.min(res.available(), r.kind.maxThrust() * r.data.health());
        return new BackpackNetwork.View((float) r.thrust, (float) available, (float) carriedKg(p, d), r.kind.ordinal(),
                res == null ? 0 : res.status().ordinal(), (float) SteamBoiler.bar(s.boilerK()), (float) (s.boilerK() - 273.15), (float) s.water(),
                (float) s.tankKg(), (float) (s.engineK() - 273.15), r.data.enabled(), r.data.intensity(), r.data.electricFirst(),
                (float) (r.want * r.kind.maxThrust()), r.data.mode(), (float) r.data.wearA(), (float) r.data.wearB());
    }

    /** Corpo, armadura vestida, bateria da exo e a mochila com tudo (kg). */
    public static double carriedKg(ServerPlayer p, BackpackData d) {
        double kg = com.mechanica.exoarmor.core.ExoWear.BODY_KG;
        for (var e : com.mechanica.exoarmor.equipment.ExoStacks.worn(p).keySet()) {
            kg += e.massKg();
        }
        ItemStack chest = BackpackEquipment.worn(p);
        var cell = chest.isEmpty() ? null : com.mechanica.exoarmor.equipment.ExoStacks.cell(chest);
        return kg + (cell == null ? 0.0 : cell.massKg()) + d.massKg();
    }

    private static void send(ServerPlayer p, BackpackNetwork.View v) {
        if (p.connection != null && p.connection.hasChannel(BackpackNetwork.View.TYPE)) {
            PacketDistributor.sendToPlayer(p, v);
        }
    }

    /** Zera a contagem de ticks "flutuando" do jogo, so enquanto o empuxo sai de verdade. */
    private static void notFloating(ServerPlayer p) {
        try {
            if (floating == null) {
                floating = ServerGamePacketListenerImpl.class.getDeclaredField("aboveGroundTickCount");
                floating.setAccessible(true);
            }
            if (p.connection != null) {
                floating.setInt(p.connection, 0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            floating = null;
        }
    }

    /** Tirou a mochila ou o modulo: guarda o que estava em memoria antes. */
    static void forget(ServerPlayer p) {
        RUN.remove(p);
    }
}
