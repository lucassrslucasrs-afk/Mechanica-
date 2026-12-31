package com.mechanica.client.exoarmor;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.energy.ExoLoad;
import com.mechanica.exoarmor.energy.ExoPower;
import com.mechanica.exoarmor.equipment.ExoCell;
import com.mechanica.exoarmor.equipment.ExoNetwork;
import com.mechanica.exoarmor.equipment.ExoPowerState;
import com.mechanica.exoarmor.equipment.ExoSettings;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.registry.Ids;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Visor do capacete: so aparece com o visor ligado (energia, processador e capacete inteiro). Mostra o perfil, a bateria, o
 * consumo, o que ficou desligado, a integridade das pecas, a temperatura (com o sensor termico) e o que esta na mira (com a
 * identificacao). Tudo vem do peitoral, que o servidor atualiza.
 */
public final class ExoHud {
    private ExoHud() {}

    static final KeyMapping PROFILE = new KeyMapping("key.mechanica.exo_profile", GLFW.GLFW_KEY_COMMA, "key.categories.mechanica");
    static final KeyMapping NIGHT = new KeyMapping("key.mechanica.exo_night", GLFW.GLFW_KEY_PERIOD, "key.categories.mechanica");
    static final KeyMapping STORAGE = new KeyMapping("key.mechanica.exo_storage", GLFW.GLFW_KEY_SEMICOLON, "key.categories.mechanica");
    static final KeyMapping MENU = new KeyMapping("key.mechanica.exo_menu", GLFW.GLFW_KEY_J, "key.categories.mechanica");
    static final KeyMapping DASH = new KeyMapping("key.mechanica.exo_dash", GLFW.GLFW_KEY_R, "key.categories.mechanica");
    /** Ticks de planar ainda nao avisados ao servidor. */
    private static int hovered;
    private static final int TEXT = 0xFFD8F6FB;
    private static final int DIM = 0xFF7FB8C4;
    private static final int ALERT = 0xFFFF6A5A;
    private static final int WARN = 0xFFF2C230;
    private static final int GOOD = 0xFF6CD8C8;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(PROFILE);
            e.register(NIGHT);
            e.register(STORAGE);
            e.register(MENU);
            e.register(DASH);
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Ids.id("exo_visor"), ExoHud::render));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> keys());
    }

    private static void keys() {
        while (PROFILE.consumeClick()) {
            PacketDistributor.sendToServer(new ExoNetwork.Command(ExoNetwork.Action.PROFILE));
        }
        while (NIGHT.consumeClick()) {
            PacketDistributor.sendToServer(new ExoNetwork.Command(ExoNetwork.Action.NIGHT_VISION));
        }
        while (STORAGE.consumeClick()) {
            PacketDistributor.sendToServer(new ExoNetwork.Command(ExoNetwork.Action.STORAGE));
        }
        Minecraft mc = Minecraft.getInstance();
        while (MENU.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                if (mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem() instanceof com.mechanica.exoarmor.equipment.ExoArmorItem) {
                    mc.setScreen(new ExoScreen());
                } else {
                    mc.player.displayClientMessage(Component.translatable("exoarmor.mechanica.need_helmet"), true);
                }
            }
        }
        while (DASH.consumeClick()) {
            if (mc.player != null && ExoStacks.loadout(mc.player).thrust() > 0.0) {
                PacketDistributor.sendToServer(new ExoNetwork.Command(ExoNetwork.Action.DASH));
                com.mechanica.exoarmor.equipment.ExoEvents.flames(mc.player, 16);
            }
        }
        hover(mc);
    }

    /**
     * Planar: no ar, caindo, com o pulo apertado, os propulsores seguram a descida em 2 m/s enquanto o capacitor tiver
     * energia. O movimento e do cliente; o servidor cobra a cada 5 ticks e zera a queda controlada.
     */
    private static void hover(Minecraft mc) {
        net.minecraft.client.player.LocalPlayer p = mc.player;
        if (p == null || mc.screen != null || p.onGround() || p.isFallFlying() || p.getAbilities().flying || p.isInWater() || !mc.options.keyJump.isDown()) {
            flush();
            return;
        }
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(p);
        ItemStack chest = ExoStacks.wornChest(p);
        double sink = -com.mechanica.exoarmor.mechanics.ExoThrusters.HOVER_SINK / 20.0;
        if (loadout.thrust() <= 0.0 || chest.isEmpty() || !ExoStacks.settings(chest).thrusters() || !com.mechanica.exoarmor.equipment.ExoEvents.powered(chest)
                || p.getDeltaMovement().y > sink) {
            flush();
            return;
        }
        com.mechanica.exoarmor.mechanics.ExoThrusters.State st = ExoStacks.thrust(chest);
        double kg = 70.0 + ExoStacks.worn(p).keySet().stream().mapToDouble(ExoPiece::massKg).sum() + loadout.massKg()
                + (ExoStacks.cell(chest) == null ? 0.0 : ExoStacks.cell(chest).massKg());
        double spent = com.mechanica.exoarmor.mechanics.ExoThrusters.hoverCost(kg, (hovered + 1) / 20.0);
        if (!com.mechanica.exoarmor.mechanics.ExoThrusters.canFire(st, spent)) {
            flush();
            return;
        }
        p.setDeltaMovement(p.getDeltaMovement().x, sink, p.getDeltaMovement().z);
        p.resetFallDistance();
        if (++hovered >= 5) {
            flush();
        }
        if (p.tickCount % 2 == 0) {
            com.mechanica.exoarmor.equipment.ExoEvents.flames(p, 4);
        }
    }

    private static void flush() {
        if (hovered > 0) {
            PacketDistributor.sendToServer(new ExoNetwork.Command(ExoNetwork.Action.HOVER, hovered));
            hovered = 0;
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        ItemStack chest = ExoStacks.wornChest(mc.player);
        if (chest.isEmpty()) {
            return;
        }
        ExoPowerState power = ExoStacks.power(chest);
        if (!ExoPower.on(power.mask(), ExoLoad.HUD) || ExoStacks.cell(chest) == null) {
            return;
        }
        ExoSettings settings = ExoStacks.settings(chest);
        ExoCell cell = ExoStacks.cell(chest);
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(mc.player);
        List<Component> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int pct = Math.round(power.charge() * 100);
        add(lines, colors, Component.translatable("exoarmor.mechanica.hud.title", Component.translatable("exoarmor.mechanica.profile." + settings.profile().id())), TEXT);
        add(lines, colors, Component.translatable("exoarmor.mechanica.hud.battery", pct, Math.round(power.watts()), Math.round(power.regen())),
                power.charge() < settings.profile().reserve() ? ALERT : power.charge() < 0.3 ? WARN : GOOD);
        StringBuilder pieces = new StringBuilder();
        boolean bad = false;
        for (ExoPiece p : ExoPiece.values()) {
            ExoCondition c = worn.get(p);
            if (c != null) {
                pieces.append(Component.translatable("exoarmor.mechanica.hud.piece." + p.name().toLowerCase(java.util.Locale.ROOT)).getString())
                        .append(' ').append(Math.round(c.integrity() * 100)).append("%  ");
                bad |= c.integrity() < 0.3 || c.mechanism() < 0.2;
            }
        }
        add(lines, colors, Component.literal(pieces.toString().trim()), bad ? WARN : DIM);
        com.mechanica.exoarmor.equipment.ExoMechState mech = ExoStacks.mech(chest);
        add(lines, colors, Component.translatable("exoarmor.mechanica.hud.mech", Math.round(mech.watts()), Math.round(mech.legs() * 100),
                Math.round(mech.flywheel() / com.mechanica.exoarmor.mechanics.ExoFlywheel.CAPACITY * 100)), mech.legs() < 0.5F ? WARN : TEXT);
        float hottest = 0.0F;
        for (ExoPiece p : worn.keySet()) {
            hottest = Math.max(hottest, mech.kelvinOf(p.ordinal()));
        }
        if (mech.joint() >= 0) {
            com.mechanica.exoarmor.mechanics.ExoJoint j = com.mechanica.exoarmor.mechanics.ExoJoint.values()[mech.joint()];
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.joint", Component.translatable("exoarmor.mechanica.joint." + j.name().toLowerCase(java.util.Locale.ROOT)),
                    String.format(java.util.Locale.ROOT, "%.1f", mech.torque()), Math.round(mech.rpm()), Math.round(hottest - 273.15F)), DIM);
        }
        if (hottest > com.mechanica.exoarmor.mechanics.ExoActuators.DERATE_START) {
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.hot", Math.round(hottest - 273.15F)), ALERT);
        }
        if (ExoPower.on(power.mask(), ExoLoad.THERMAL)) {
            float biome = mc.level.getBiome(mc.player.blockPosition()).value().getBaseTemperature();
            int celsius = Math.round(biome * 25.0F); // escala do jogo: 0,8 (planicie) ~ 20 C, 2,0 (deserto) ~ 50 C
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.thermal", celsius, Math.round(cell.state().temperatureKelvin() - 273.15)), DIM);
        }
        com.mechanica.exoarmor.modules.ExoLoadout loadout = ExoStacks.loadout(mc.player);
        boolean modulesOn = power.modules() + 0.5F >= loadout.moduleWatts();
        if (!modulesOn) {
            loadout = loadout.unpowered();
        }
        int used = 0;
        int slots = 0;
        for (Map.Entry<ExoPiece, com.mechanica.exoarmor.modules.ExoParts> e : loadout.parts().entrySet()) {
            used += e.getValue().modules().size();
            slots += e.getKey().moduleSlots();
        }
        if (used > 0) {
            double auxCap = loadout.auxCapacity();
            Component aux = auxCap > 0.0 ? Component.translatable("exoarmor.mechanica.hud.aux", Math.round(ExoStacks.aux(chest) / auxCap * 100)) : Component.empty();
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.modules", used, slots, Math.round(loadout.massKg()), aux), modulesOn ? DIM : WARN);
        }
        if (loadout.thrust() > 0.0) {
            com.mechanica.exoarmor.mechanics.ExoThrusters.State th = ExoStacks.thrust(chest);
            double cap = th.capacitor() / com.mechanica.exoarmor.mechanics.ExoThrusters.capacity(loadout.thrust());
            add(lines, colors, Component.translatable(th.locked() ? "exoarmor.mechanica.hud.thrust_locked" : "exoarmor.mechanica.hud.thrust", Math.round(cap * 100), Math.round(th.kelvin() - 273.15)),
                    th.locked() ? ALERT : th.kelvin() > com.mechanica.exoarmor.mechanics.ExoThrusters.WARN_KELVIN || !ExoStacks.settings(chest).thrusters() ? WARN : DIM);
        }
        if (power.shed() != 0) {
            StringBuilder off = new StringBuilder();
            for (ExoLoad l : ExoLoad.values()) {
                if (ExoPower.on(power.shed(), l)) {
                    off.append(Component.translatable("exoarmor.mechanica.load." + l.name().toLowerCase(java.util.Locale.ROOT)).getString()).append(", ");
                }
            }
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.shed", off.substring(0, off.length() - 2)), WARN);
        }
        for (ExoPiece p : ExoPiece.values()) {
            ExoCondition c = worn.get(p);
            if (c != null && c.wrecked()) {
                add(lines, colors, Component.translatable("exoarmor.mechanica.hud.wrecked", Component.translatable("exoarmor.mechanica.hud.piece." + p.name().toLowerCase(java.util.Locale.ROOT))), ALERT);
            } else if (c != null && c.seized()) {
                add(lines, colors, Component.translatable("exoarmor.mechanica.hud.seized", Component.translatable("exoarmor.mechanica.hud.piece." + p.name().toLowerCase(java.util.Locale.ROOT))), ALERT);
            }
        }
        ExoCondition helmet = worn.get(ExoPiece.HELMET);
        double fail = helmet == null ? 0.0 : Math.max(0.0, (0.4 - helmet.integrity()) / 0.4);
        if (fail > 0.0) { // capacete amassado: o visor falha, linhas somem e voltam
            java.util.Random r = new java.util.Random(mc.level.getGameTime() / 10);
            for (int i = lines.size() - 1; i >= 1; i--) {
                if (r.nextDouble() < fail * 0.7) {
                    lines.remove(i);
                    colors.remove(i);
                }
            }
            add(lines, colors, Component.translatable("exoarmor.mechanica.hud.sensor_fail"), ALERT);
        }
        int w = 0;
        for (Component c : lines) {
            w = Math.max(w, mc.font.width(c));
        }
        int x = 6;
        // canto de cima a esquerda; dirigindo, o painel do veiculo fica la e o visor desce para o meio da esquerda
        int y = mc.player.isPassenger() ? Math.max(6, g.guiHeight() / 2 + 24) : 6;
        g.fill(x - 3, y - 3, x + w + 3, y + lines.size() * 10 + 1, 0x7010202A);
        g.fill(x - 3, y - 3, x - 2, y + lines.size() * 10 + 1, 0xC04FD6E6);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), x, y + i * 10, colors.get(i), false);
        }
        if (ExoPower.on(power.mask(), ExoLoad.ENTITY_ID) && (fail <= 0.0 || new java.util.Random(mc.level.getGameTime() / 10 + 7).nextDouble() > fail)) {
            target(g, mc, loadout);
        }
    }

    private static void add(List<Component> lines, List<Integer> colors, Component c, int color) {
        lines.add(c);
        colors.add(color);
    }

    /** Identificacao: o que esta na mira ate 24 blocos, com vida e distancia, logo abaixo da mira. */
    private static void target(GuiGraphics g, Minecraft mc, com.mechanica.exoarmor.modules.ExoLoadout loadout) {
        double range = loadout.idRange();
        Entity seen = null;
        HitResult hit = mc.hitResult;
        if (hit instanceof EntityHitResult e) {
            seen = e.getEntity();
        } else {
            Entity cam = mc.getCameraEntity();
            net.minecraft.world.phys.Vec3 eye = cam.getEyePosition();
            net.minecraft.world.phys.Vec3 end = eye.add(cam.getViewVector(1.0F).scale(range));
            EntityHitResult far = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(cam, eye, end,
                    cam.getBoundingBox().expandTowards(cam.getViewVector(1.0F).scale(range)).inflate(1.0), en -> !en.isSpectator() && en.isPickable(), range * range);
            seen = far == null ? null : far.getEntity();
        }
        if (loadout.advancedSensor()) { // sensor avancado: hostis em volta, mesmo sem nada na mira
            int hostile = mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(16.0), en -> en instanceof net.minecraft.world.entity.monster.Enemy && en.isAlive()).size();
            if (hostile > 0) {
                Component warn = Component.translatable("exoarmor.mechanica.hud.hostiles", hostile);
                int w = mc.font.width(warn);
                g.drawString(mc.font, warn, g.guiWidth() / 2 - w / 2, g.guiHeight() / 2 + 24, ALERT, true);
            }
        }
        if (seen == null) {
            return;
        }
        String health = seen instanceof LivingEntity l ? String.format(java.util.Locale.ROOT, "  %.0f/%.0f", l.getHealth(), l.getMaxHealth()) : "";
        if (loadout.advancedSensor() && seen instanceof LivingEntity l && l.getArmorValue() > 0) {
            health += "  arm " + l.getArmorValue(); // armadura do alvo
        }
        Component text = Component.translatable("exoarmor.mechanica.hud.target", seen.getDisplayName(), health, Math.round(seen.distanceTo(mc.player)));
        int w = mc.font.width(text);
        int x = g.guiWidth() / 2 - w / 2;
        int y = g.guiHeight() / 2 + 12;
        g.fill(x - 3, y - 2, x + w + 3, y + 10, 0x7010202A);
        g.drawString(mc.font, text, x, y, TEXT, false);
    }
}
