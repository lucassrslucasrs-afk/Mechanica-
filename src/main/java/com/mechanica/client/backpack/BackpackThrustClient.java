package com.mechanica.client.backpack;

import com.mechanica.backpack.minecraft.BackpackNetwork;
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

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre e) -> {
            if (e.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) {
                tick(Minecraft.getInstance(), p);
            }
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Ids.id("backpack_thrust"), BackpackThrustClient::render));
    }

    /** Arma sem os dois toques (para a vitrine). */
    public static void arm() {
        armed = true;
    }

    public static boolean armed() {
        return armed;
    }

    private static void disarm() {
        if (armed) {
            armed = false;
            PacketDistributor.sendToServer(new BackpackNetwork.Input(false, false, 0.0F, 0.0F));
        }
    }

    private static void tick(Minecraft mc, LocalPlayer p) {
        BackpackNetwork.View v = BackpackNetwork.seen;
        boolean jump = mc.options.keyJump.isDown() && mc.screen == null;
        boolean pressed = jump && !jumpWas;
        jumpWas = jump;
        boolean usable = v.kind() >= 0 && v.enabled() && !p.onGround() && !p.isInWater() && !p.isInLava() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger();
        if (pressed) {
            if (usable && p.tickCount - lastPress <= DOUBLE_TAP) {
                armed = !armed;
                if (!armed) {
                    PacketDistributor.sendToServer(new BackpackNetwork.Input(false, false, 0.0F, 0.0F));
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
        float fw = p.input.forwardImpulse;
        float st = p.input.leftImpulse;
        PacketDistributor.sendToServer(new BackpackNetwork.Input(true, jump, fw, st));
        if (v.thrust() <= 0.0F) {
            return;
        }
        double yaw = Math.toRadians(p.getYRot());
        double dx = st * Math.cos(yaw) - fw * Math.sin(yaw);
        double dz = fw * Math.cos(yaw) + st * Math.sin(yaw);
        double n = Math.hypot(dx, dz);
        if (n > 1.0) {
            dx /= n;
            dz /= n;
        }
        Vec3 m = p.getDeltaMovement();
        double[] nv = ThrustMotion.apply(m.x, m.y, m.z, v.thrust(), v.massKg(), jump, dx, dz);
        p.setDeltaMovement(nv[0], nv[1], nv[2]);
        p.resetFallDistance();
        exhaust(p, v);
    }

    /** Vapor leve para a caldeira, chama para a turbina; as ventoinhas so levantam um pouco de ar. */
    private static void exhaust(LocalPlayer p, BackpackNetwork.View v) {
        if (p.tickCount % 2 != 0) {
            return;
        }
        double a = Math.toRadians(p.yBodyRot);
        double bx = p.getX() + Math.sin(a) * 0.35;
        double bz = p.getZ() - Math.cos(a) * 0.35;
        PropulsionKind kind = PropulsionKind.values()[Math.clamp(v.kind(), 0, 3)];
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
        Component head = Component.translatable("backpack.mechanica.thrust.kind." + k).append(" · ")
                .append(Component.translatable(v.enabled() ? "backpack.mechanica.thrust.status." + st.name().toLowerCase(Locale.ROOT) : "backpack.mechanica.thrust.off"))
                .append(armed ? " ▲" : "");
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
