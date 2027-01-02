package com.mechanica.client.backpack;

import com.mechanica.backpack.minecraft.BackpackControls;
import com.mechanica.backpack.minecraft.BackpackNetwork;
import com.mechanica.backpack.propulsion.ThrustMode;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import com.mechanica.backpack.propulsion.PropulsionKind;
import com.mechanica.backpack.propulsion.PropulsionSystem;
import com.mechanica.backpack.propulsion.ThrustMotion;
import com.mechanica.registry.Ids;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A propulsao no cliente. No ar, dois toques no pulo armam; com ela armada, segurar o pulo sobe e as teclas de andar empurram
 * para os lados; soltar o pulo corta a subida; dois toques de novo ou pousar desarmam. O empuxo usado e o que o servidor
 * mandou (ele decide com os recursos); o cliente so o transforma em movimento, como o jogo faz com o resto do jogador.
 */
public final class BackpackThrustClient {
    private BackpackThrustClient() {}

    private static final int DOUBLE_TAP = 7;
    private static boolean armed;
    private static boolean jumpWas;
    private static int lastPress = -100;
    private static int burstLeft;

    static final KeyMapping TOGGLE = new KeyMapping("key.mechanica.backpack_thrust", GLFW.GLFW_KEY_H, "key.categories.mechanica");
    static final KeyMapping MODE = new KeyMapping("key.mechanica.backpack_mode", GLFW.GLFW_KEY_M, "key.categories.mechanica");
    static final KeyMapping CENTRAL = new KeyMapping("key.mechanica.backpack_central", GLFW.GLFW_KEY_BACKSLASH, "key.categories.mechanica");

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre e) -> {
            if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) {
                tick(Minecraft.getInstance(), p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> keysAndOthers(Minecraft.getInstance()));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Ids.id("backpack_thrust"), BackpackThrustClient::render));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions e) -> e.registerLayerDefinition(BackpackLayer.LAYER, BackpackMesh::create));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers e) -> {
            for (net.minecraft.client.resources.PlayerSkin.Model skin : e.getSkins()) {
                if (e.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r) {
                    r.addLayer(new BackpackLayer(r, e.getEntityModels().bakeLayer(BackpackLayer.LAYER)));
                }
            }
        });
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(TOGGLE);
            e.register(MODE);
            e.register(CENTRAL);
        });
    }

    /** Arma sem os dois toques (para a vitrine). */
    public static void arm() {
        armed = true;
        burstLeft = ThrustMode.BURST_TICKS;
    }

    public static boolean armed() {
        return armed;
    }

    private static void disarm() {
        if (armed) {
            armed = false;
            burstLeft = 0;
            PacketDistributor.sendToServer(new BackpackNetwork.Input(false, 0.0F, 0.0F));
        }
    }

    private static void keysAndOthers(Minecraft mc) {
        while (TOGGLE.consumeClick()) {
            PacketDistributor.sendToServer(new BackpackNetwork.Command(BackpackControls.THRUST_TOGGLE));
        }
        while (MODE.consumeClick()) {
            PacketDistributor.sendToServer(new BackpackNetwork.Command(BackpackControls.THRUST_MODE));
        }
        while (CENTRAL.consumeClick()) {
            if (mc.player != null && !com.mechanica.backpack.minecraft.BackpackEquipment.worn(mc.player).isEmpty()) {
                mc.setScreen(new BackpackCentralScreen());
            }
        }
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        // vapor e chama dos outros jogadores, pelo que o servidor avisou
        BackpackNetwork.OTHERS.entrySet().removeIf(e -> !(mc.level.getEntity(e.getKey()) instanceof net.minecraft.world.entity.player.Player));
        for (BackpackNetwork.Active a : BackpackNetwork.OTHERS.values()) {
            if (mc.level.getEntity(a.entity()) instanceof net.minecraft.world.entity.player.Player other && other != mc.player) {
                exhaust(other, a.kind(), a.fraction());
            }
        }
    }

    private static void tick(Minecraft mc, LocalPlayer p) {
        BackpackNetwork.View v = BackpackNetwork.seen;
        boolean jump = mc.options.keyJump.isDown() && mc.screen == null;
        boolean pressed = jump && !jumpWas;
        jumpWas = jump;
        boolean usable = v.kind() >= 0 && v.enabled() && !p.onGround() && !p.isInWater() && !p.isInLava() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger();
        ThrustMode mode = ThrustMode.values()[Math.clamp(v.mode(), 0, ThrustMode.values().length - 1)];
        if (pressed) {
            if (usable && p.tickCount - lastPress <= DOUBLE_TAP) {
                if (armed) {
                    disarm();
                } else {
                    armed = true;
                    burstLeft = mode == ThrustMode.BURST ? ThrustMode.BURST_TICKS : 0;
                }
                lastPress = -100;
            } else {
                lastPress = p.tickCount;
            }
        }
        if (!usable) {
            disarm();
            return;
        }
        if (!armed) {
            return;
        }
        PropulsionKind kind = PropulsionKind.values()[Math.clamp(v.kind(), 0, 3)];
        float fw = p.input.forwardImpulse;
        float st = p.input.leftImpulse;
        double yaw = Math.toRadians(p.getYRot());
        double dx = st * Math.cos(yaw) - fw * Math.sin(yaw);
        double dz = fw * Math.cos(yaw) + st * Math.sin(yaw);
        double n = Math.hypot(dx, dz);
        if (n > 1.0) {
            dx /= n;
            dz /= n;
        }
        double full = ThrustMotion.twr(kind.maxThrust(), v.massKg()) * ThrustMotion.GAME_GRAVITY;
        double avail = Math.min(ThrustMotion.twr(v.available(), v.massKg()) * ThrustMotion.GAME_GRAVITY, full * v.intensity() / 100.0);
        Vec3 m = p.getDeltaMovement();
        double[] a = mode.accel(jump, p.input.shiftKeyDown, dx, dz, m.x, m.y, m.z, avail, burstLeft);
        double size = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        PacketDistributor.sendToServer(new BackpackNetwork.Input(true, full <= 0.0 ? 0.0F : (float) (size / full), size <= 0.0 ? 0.0F : (float) (a[1] / size)));
        double delivered = v.requested() > 1.0F ? Math.min(1.0, v.thrust() / v.requested()) : 0.0;
        if (delivered > 0.0 && size > 0.0) {
            double[] nv = mode.apply(m.x, m.y, m.z, new double[] {a[0] * delivered, a[1] * delivered, a[2] * delivered});
            p.setDeltaMovement(nv[0], nv[1], nv[2]);
            p.resetFallDistance();
            exhaust(p, v.kind(), (float) (v.thrust() / kind.maxThrust()));
        }
        if (burstLeft > 0 && --burstLeft == 0) {
            disarm(); // o impulso curto acaba sozinho
        }
    }

    /** Vapor leve para a caldeira, chama para a turbina; as ventoinhas so levantam um pouco de ar. */
    static void exhaust(net.minecraft.world.entity.player.Player p, int kindIndex, float fraction) {
        if (p.tickCount % 2 != 0 || fraction <= 0.02F) {
            return;
        }
        double a = Math.toRadians(p.yBodyRot);
        double bx = p.getX() + Math.sin(a) * 0.35;
        double bz = p.getZ() - Math.cos(a) * 0.35;
        PropulsionKind kind = PropulsionKind.values()[Math.clamp(kindIndex, 0, 3)];
        for (int side = -1; side <= 1; side += 2) {
            double sx = bx + Math.cos(a) * 0.18 * side;
            double sz = bz + Math.sin(a) * 0.18 * side;
            switch (kind) {
                case STEAM -> p.level().addParticle(ParticleTypes.CLOUD, sx, p.getY() + 0.7, sz, 0.0, -0.08, 0.0);
                case ELECTRIC -> p.level().addParticle(ParticleTypes.WHITE_ASH, sx, p.getY() + 0.6, sz, 0.0, -0.2, 0.0);
                default -> {
                    p.level().addParticle(ParticleTypes.FLAME, sx, p.getY() + 0.7, sz, 0.0, -0.15, 0.0);
                    p.level().addParticle(ParticleTypes.SMOKE, sx, p.getY() + 0.6, sz, 0.0, -0.05, 0.0);
                }
            }
        }
    }

    /** Uma linha discreta sobre a barra: modulo, estado, pressao ou tanque, e empuxo/peso. */
    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        BackpackNetwork.View v = BackpackNetwork.seen;
        if (mc.player == null || mc.options.hideGui || v.kind() < 0) {
            return;
        }
        PropulsionKind kind = PropulsionKind.values()[Math.clamp(v.kind(), 0, 3)];
        PropulsionSystem.Status st = PropulsionSystem.Status.values()[Math.clamp(v.status(), 0, PropulsionSystem.Status.values().length - 1)];
        String k = kind.name().toLowerCase(Locale.ROOT);
        net.minecraft.network.chat.MutableComponent head = Component.translatable("backpack.mechanica.thrust.kind." + k).append(" · ")
                .append(Component.translatable(v.enabled() ? "backpack.mechanica.thrust.status." + st.name().toLowerCase(Locale.ROOT) : "backpack.mechanica.thrust.off"))
                .append(" · ").append(Component.translatable("backpack.mechanica.mode." + ThrustMode.values()[Math.clamp(v.mode(), 0, 4)].name().toLowerCase(Locale.ROOT)))
                .append(armed ? " ▲" : "");
        if (Math.min(v.wearA(), v.wearB()) < com.mechanica.backpack.propulsion.PropulsionWear.SERVICE) {
            head = head.copy().append(Component.translatable("backpack.mechanica.thrust.service"));
        }
        String detail = switch (kind) {
            case STEAM -> String.format(Locale.ROOT, "%.1f bar · %.0f °C · %.1f kg", v.bar(), v.boilerC(), v.water());
            case ELECTRIC -> "";
            default -> String.format(Locale.ROOT, "%.2f kg · %.0f °C", v.tankKg(), v.engineC());
        };
        double twr = ThrustMotion.twr(v.available(), v.massKg());
        int color = st == PropulsionSystem.Status.ACTIVE || st == PropulsionSystem.Status.READY ? 0xFF6FE08A
                : st == PropulsionSystem.Status.OVERHEAT || st.name().startsWith("NO_") ? 0xFFFF6A50 : 0xFFF2C230;
        int x = 6;
        int y = g.guiHeight() - 60; // acima dos coracoes e da fome, em qualquer escala
        g.drawString(mc.font, head, x, y - 11, color, true);
        g.drawString(mc.font, (detail.isEmpty() ? "" : detail + " · ") + String.format(Locale.ROOT, "%.0f N · %.2f×", v.available(), twr), x, y - 1, 0xFFD6E4DC, true);
    }
}
