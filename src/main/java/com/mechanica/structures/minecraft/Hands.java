package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.registry.ModSounds;
import com.mechanica.structures.hand.HandGrip;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Ray;
import com.mechanica.world.effect.Effects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** Quem esta segurando qual corpo solto. So no servidor; nada disto e salvo. */
public final class Hands {
    /** Alcance da mao (m). */
    private static final double REACH = 4.5;
    /** Se ha um bloco do corpo ate esta distancia abaixo dos pes (m), a pessoa esta em cima dele. */
    private static final double UNDERFOOT = 0.4;
    private static final Vector3d DOWN = new Vector3d(0.0, -1.0, 0.0);
    private static final String KEY = "hand.mechanica.";

    private record Held(UUID body, HandGrip grip) {}

    private final StructureManager manager;
    private final Map<ServerPlayer, Held> held = new HashMap<>();

    Hands(StructureManager manager) {
        this.manager = manager;
    }

    private static Vector3d eye(ServerPlayer player) {
        return new Vector3d(player.getX(), player.getEyeY(), player.getZ());
    }

    private static Vector3d look(ServerPlayer player) {
        Vec3 v = player.getLookAngle();
        return new Vector3d(v.x, v.y, v.z);
    }

    /** So para comecar a mao precisa estar vazia: um item apanhado do chao nao faz largar. */
    private static boolean free(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isPassenger();
    }

    private List<GridPos> blocks(UUID id) {
        return manager.record(id).map(r -> List.copyOf(r.structure().parts().keySet())).orElse(List.of());
    }

    /** Ninguem se ergue puxando o chao em que pisa. */
    private boolean standsOn(ServerPlayer player, UUID id, RigidBody body) {
        return Ray.pick(blocks(id), body, new Vector3d(player.getX(), player.getY() + UNDERFOOT, player.getZ()), DOWN, 2.0 * UNDERFOOT) != null;
    }

    /** Mao vazia no corpo que esta na mira. @param grab segura; falso = da um empurrao */
    public void touch(ServerPlayer player, UUID id, boolean grab) {
        RigidBody body = manager.loose(id);
        if (body == null || !free(player) || !player.getMainHandItem().isEmpty() || standsOn(player, id, body)) {
            return;
        }
        Vector3d eye = eye(player);
        Vector3d look = look(player);
        Ray.Hit hit = Ray.pick(blocks(id), body, eye, look, REACH);
        if (hit == null) {
            return;
        }
        Vector3d point = new Vector3d(look).mul(hit.distance()).add(eye);
        manager.wake(id);
        if (!StructureAccess.allowed(player, manager.record(id).orElse(null))) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.not_yours"), true);
            return;
        }
        if (!grab) {
            HandGrip.shove(body, point, look);
            Effects.play(player.level(), new Vec3(point.x, point.y, point.z), ModSounds.HALT, 0.35F, 1.6F);
            return;
        }
        held.put(player, new Held(id, new HandGrip(body, point, hit.distance())));
        int hands = hands(id);
        String text = body.massKg() <= HandGrip.LIFT_KG ? "light" : body.massKg() <= hands * HandGrip.LIFT_KG ? "together" : "heavy";
        held.forEach((who, what) -> {
            if (what.body().equals(id)) { // quem ja segurava precisa saber que agora da
                who.displayClientMessage(Component.translatable(KEY + text, Math.round(body.massKg())), true);
            }
        });
    }

    public void release(ServerPlayer player) {
        held.remove(player);
    }

    private int hands(UUID id) {
        return (int) held.values().stream().filter(h -> h.body().equals(id)).count();
    }

    /** Verdadeiro se alguem segura este corpo. */
    boolean hold(UUID id) {
        return held.values().stream().anyMatch(h -> h.body().equals(id));
    }

    /** Antes do passo da fisica. */
    void pull() {
        Map<UUID, Integer> hands = new HashMap<>();
        held.values().forEach(h -> hands.merge(h.body(), 1, Integer::sum));
        held.entrySet().removeIf(e -> {
            ServerPlayer player = e.getKey();
            RigidBody body = manager.loose(e.getValue().body());
            if (body == null || !free(player) || !manager.sees(player) || standsOn(player, e.getValue().body(), body)) {
                return true;
            }
            manager.wake(e.getValue().body());
            return !e.getValue().grip().pull(body, eye(player), look(player), hands.get(e.getValue().body()));
        });
    }
}
