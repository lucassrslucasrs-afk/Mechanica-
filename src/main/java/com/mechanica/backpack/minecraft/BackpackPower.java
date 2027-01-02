package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.energy.BackpackCell;
import com.mechanica.backpack.energy.BackpackGrid;
import com.mechanica.backpack.energy.BackpackLoad;
import com.mechanica.backpack.energy.BackpackSettings;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * O sistema eletrico da mochila montada, no servidor. A cada 5 s (ou logo depois de uma mudanca nas escolhas) o controlador
 * faz a conta de energia de uma vez ({@link BackpackGrid}) e grava as cargas nas baterias; entre uma conta e outra, a lanterna
 * acompanha o jogador e o magnetizador puxa os itens conforme o que ficou ligado. Assim as baterias (e os 55 espacos que vao
 * junto na rede) mudam no maximo a cada 5 s.
 */
public final class BackpackPower {
    private BackpackPower() {}

    public static final int STEP_TICKS = 100;
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();
    private static final Map<ServerPlayer, Boolean> DIRTY = new WeakHashMap<>();
    private static final Map<ServerPlayer, Light> LIGHTS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Boolean> DARK = new WeakHashMap<>();

    private record Light(ResourceKey<Level> level, BlockPos pos) {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                tick(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                light(p, 0);
            }
        });
    }

    /** As escolhas mudaram: refazer a conta no proximo tick. */
    public static void touch(ServerPlayer p) {
        DIRTY.put(p, true);
    }

    public static void tick(ServerPlayer p) {
        ItemStack chest = BackpackEquipment.worn(p);
        BackpackData d = chest.isEmpty() ? null : BackpackEquipment.data(chest);
        if (d == null || d.generation() < 2) {
            BackpackPropulsion.forget(p);
            light(p, 0);
            if (!chest.isEmpty() && chest.has(ModDataComponents.BACKPACK_STATUS.get())) {
                chest.remove(ModDataComponents.BACKPACK_STATUS.get());
            }
            LAST.remove(p);
            return;
        }
        long now = p.level().getGameTime();
        Long last = LAST.get(p);
        if (last == null || now - last >= STEP_TICKS || DIRTY.remove(p) != null) {
            double dt = last == null ? 0.0 : Math.min(10.0, (now - last) / 20.0);
            step(p, chest, dt);
            LAST.put(p, now);
        }
        BackpackCodecs.Status st = chest.getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
        BackpackSettings s = d.settings();
        if ((st.onMask() & BackpackLoad.MAGNET.bit()) != 0 && p.tickCount % 4 == 0) {
            magnet(p, s.magnetRadius());
        }
        BackpackPropulsion.tick(p, chest, BackpackEquipment.data(chest));
        if (p.tickCount % 5 == 0) {
            light(p, (st.onMask() & BackpackLoad.LANTERN.bit()) != 0 ? BackpackLoad.lanternLight(s.lanternLevel()) : 0);
        }
    }

    /** Uma conta do controlador. Publico para os testes no jogo. */
    public static BackpackGrid.Step step(ServerPlayer p, ItemStack chest, double dt) {
        BackpackData d = BackpackEquipment.data(chest);
        BackpackGeneration gen = d.gen();
        NonNullList<ItemStack> items = Access.items(p, chest);
        List<Integer> poolSlots = new ArrayList<>();
        List<BackpackGrid.Cell> pool = new ArrayList<>();
        int auxSlot = -1;
        BackpackGrid.Cell aux = null;
        boolean lantern = false;
        boolean magnet = false;
        boolean changed = false;
        int main = BackpackLayout.Compartment.ENERGY.slot();
        for (int i = main; i < BackpackLayout.SIZE; i++) {
            if (i != main && BackpackLayout.kind(i) != BackpackLayout.Kind.UPGRADE || !BackpackLayout.unlocked(i, gen)) {
                continue;
            }
            ItemStack s = items.get(i);
            if (s.getItem() instanceof BackpackBatteryItem b && b.minGeneration() <= gen.level()) {
                if (BackpackBatteryItem.state(s).serial() == 0L) { // identidade individual, dada na primeira vez que liga
                    s = s.copy();
                    BackpackBatteryItem.identify(s, p.getRandom());
                    items.set(i, s);
                    changed = true;
                }
                BackpackGrid.Cell c = new BackpackGrid.Cell(b.cell(), BackpackBatteryItem.state(s).charge());
                if (b.cell().auxiliary()) {
                    if (aux == null && i != main) {
                        aux = c;
                        auxSlot = i;
                    }
                } else {
                    pool.add(c);
                    poolSlots.add(i);
                }
            } else if (s.getItem() instanceof BackpackUpgradeItem u && i != main) {
                lantern |= u.kind() == BackpackUpgradeItem.Kind.LANTERN;
                magnet |= u.kind() == BackpackUpgradeItem.Kind.MAGNET;
            }
        }
        double used = BackpackPropulsion.takePending(p); // o que as ventoinhas ja gastaram desde a conta anterior
        if (used != 0.0) {
            List<Double> after = BackpackGrid.drain(pool, aux, used);
            for (int k = 0; k < pool.size(); k++) {
                pool.set(k, new BackpackGrid.Cell(pool.get(k).type(), after.get(k)));
            }
            if (aux != null) {
                aux = new BackpackGrid.Cell(aux.type(), after.get(pool.size()));
            }
        }
        BackpackSettings s = d.settings();
        BackpackGrid.Step step = BackpackGrid.step(pool, aux, BackpackGrid.demand(s, lantern, magnet, dark(p)), s.order(), dt);
        for (int k = 0; k < poolSlots.size(); k++) {
            changed |= setCharge(items, poolSlots.get(k), step.charges().get(k));
        }
        if (auxSlot >= 0) {
            changed |= setCharge(items, auxSlot, step.auxCharge());
        }
        if (changed) {
            Access.commit(p, chest, items);
        }
        double charge = 0.0;
        double cap = 0.0;
        for (int k = 0; k < pool.size(); k++) {
            charge += step.charges().get(k);
            cap += pool.get(k).type().capacity();
        }
        chest.set(ModDataComponents.BACKPACK_STATUS.get(), new BackpackCodecs.Status(step.onMask(), (float) step.watts(), (float) charge, (float) cap,
                (float) step.auxCharge(), aux == null ? 0.0F : (float) BackpackCell.AUXILIARY.capacity(), step.overload()));
        DARK.put(p, step.on(BackpackLoad.LANTERN));
        double out = 0.0;
        double total = step.auxCharge();
        for (int k = 0; k < pool.size(); k++) {
            total += step.charges().get(k);
            if (step.charges().get(k) > 0.0) {
                out += pool.get(k).type().maxOutput();
            }
        }
        if (aux != null && step.auxCharge() > 0.0) {
            out += aux.type().maxOutput();
        }
        BackpackPropulsion.budget(p, out - step.watts(), total, cap <= 0.0 ? 0.0 : charge / cap);
        return step;
    }

    private static boolean setCharge(NonNullList<ItemStack> items, int slot, double charge) {
        ItemStack s = items.get(slot);
        BackpackCodecs.Cell c = BackpackBatteryItem.state(s);
        if (Math.abs(c.charge() - charge) < 0.5) {
            return false;
        }
        ItemStack copy = s.copy();
        copy.set(ModDataComponents.BACKPACK_CELL.get(), c.withCharge(charge));
        items.set(slot, copy);
        return true;
    }

    /**
     * Escuro para a lanterna automatica. Acende com menos de 8 de luz no lugar (sol do momento e blocos); acesa, so apaga quando
     * a luz do ceu passa de 10, porque a luz da propria lanterna nao pode contar.
     */
    static boolean dark(ServerPlayer p) {
        Level level = p.level();
        BlockPos at = p.blockPosition().above();
        int sky = level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken();
        if (Boolean.TRUE.equals(DARK.get(p))) {
            return sky <= 10;
        }
        return Math.max(sky, level.getBrightness(LightLayer.BLOCK, at)) < 8;
    }

    /** Puxa os itens soltos no raio que o jogador ve (paredes bloqueiam) e que ele pode pegar. */
    public static int magnet(ServerPlayer p, int radius) {
        Vec3 eye = p.getEyePosition();
        Vec3 to = p.position().add(0.0, 0.8, 0.0);
        int pulled = 0;
        int seen = 0;
        for (ItemEntity item : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(radius), e -> e.isAlive() && !e.hasPickUpDelay())) {
            if (++seen > 64) {
                break; // muitos itens de uma vez: o resto na proxima passada
            }
            if (item.getPersistentData().getBoolean("PreventRemoteMovement")) {
                continue; // convencao entre mods: itens que nao devem ser puxados
            }
            Vec3 d = to.subtract(item.position());
            if (d.lengthSqr() > radius * radius || d.lengthSqr() < 0.5) {
                continue;
            }
            if (p.getInventory().getFreeSlot() < 0 && p.getInventory().getSlotWithRemainingSpace(item.getItem()) < 0) {
                continue;
            }
            HitResult hit = p.level().clip(new ClipContext(item.position().add(0.0, 0.25, 0.0), eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item));
            if (hit.getType() == HitResult.Type.BLOCK) {
                continue;
            }
            item.setDeltaMovement(d.normalize().scale(Math.min(0.45, 0.15 + 0.03 * Math.sqrt(d.lengthSqr()))));
            item.hasImpulse = true;
            pulled++;
        }
        return pulled;
    }

    /** Poe a luz na cabeca do jogador (ou tira, com nivel 0). */
    public static void light(ServerPlayer p, int level) {
        ServerLevel w = p.serverLevel();
        Light old = LIGHTS.get(p);
        BlockPos want = null;
        if (level > 0) {
            for (BlockPos c : new BlockPos[] {p.blockPosition().above(), p.blockPosition()}) {
                BlockState here = w.getBlockState(c);
                if (here.isAir() || here.is(ModBlocks.BACKPACK_LIGHT.get())) {
                    want = c;
                    break;
                }
            }
        }
        if (old != null && (want == null || !old.pos().equals(want) || old.level() != w.dimension())) {
            ServerLevel ow = p.server.getLevel(old.level());
            if (ow != null && ow.getBlockState(old.pos()).is(ModBlocks.BACKPACK_LIGHT.get())) {
                ow.removeBlock(old.pos(), false);
            }
            LIGHTS.remove(p);
        }
        if (want != null) {
            BlockState s = ModBlocks.BACKPACK_LIGHT.get().defaultBlockState().setValue(BackpackLightBlock.LEVEL, level);
            if (!w.getBlockState(want).equals(s)) {
                w.setBlock(want, s, 3);
            }
            LIGHTS.put(p, new Light(w.dimension(), want));
        }
    }

    /** Algum jogador com a lanterna acesa esta usando esta luz. */
    static boolean claimed(ServerLevel level, BlockPos pos) {
        for (Light l : LIGHTS.values()) {
            if (l.level() == level.dimension() && l.pos().equals(pos)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Os espacos da mochila para mudar as baterias: se a tela dela esta aberta, a mudanca passa pela tela (senao a tela gravaria
     * por cima a carga antiga); fechada, vai direto no peitoral.
     */
    static final class Access {
        private Access() {}

        static NonNullList<ItemStack> items(ServerPlayer p, ItemStack chest) {
            BackpackInventory open = open(p, chest);
            if (open != null) {
                NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.SIZE, ItemStack.EMPTY);
                for (int i = 0; i < BackpackLayout.SIZE; i++) {
                    out.set(i, open.getItem(i));
                }
                return out;
            }
            return BackpackEquipment.data(chest).items();
        }

        static void commit(ServerPlayer p, ItemStack chest, NonNullList<ItemStack> items) {
            BackpackInventory open = open(p, chest);
            if (open != null) {
                for (int i = 0; i < BackpackLayout.SIZE; i++) {
                    if (open.getItem(i) != items.get(i)) {
                        open.setItem(i, items.get(i)); // grava no peitoral tambem
                    }
                }
                return;
            }
            chest.set(ModDataComponents.BACKPACK.get(), BackpackEquipment.data(chest).withItems(items));
        }

        private static BackpackInventory open(ServerPlayer p, ItemStack chest) {
            return p.containerMenu instanceof BackpackMenu m && m.container() instanceof BackpackInventory inv && inv.holder() == chest ? inv : null;
        }
    }
}
