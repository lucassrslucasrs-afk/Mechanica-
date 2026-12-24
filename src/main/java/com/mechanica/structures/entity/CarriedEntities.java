package com.mechanica.structures.entity;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3d;

/** Cliente: os outros que estao de pe numa estrutura sao desenhados presos a ela, e nao na posicao atrasada que chegou da rede. */
public final class CarriedEntities {
    /** Sem noticias por este tempo (ticks), volta ao normal. */
    private static final int FORGET = 40;
    /** Parte do caminho ate o lugar novo andada por tick. */
    private static final double APPROACH = 0.4;
    /** Mais devagar que isto (blocos por tick), as pernas ficam paradas. */
    private static final double WALKING = 0.02;

    private static final class Place {
        int structure;
        Vector3d target;
        Vector3d shown;
        int age;
    }

    private static final Map<Entity, Place> PLACES = new WeakHashMap<>();

    private CarriedEntities() {}

    /** @param local ponto sob os pes, na grade da estrutura */
    public static void put(Entity rider, int structure, Vector3d local) {
        Place p = PLACES.computeIfAbsent(rider, r -> new Place());
        if (p.structure != structure) {
            p.shown = null;
        }
        p.structure = structure;
        p.target = local;
        p.age = 0;
    }

    /** Depois do tick da entidade. */
    public static void hold(Entity rider) {
        Place p = PLACES.get(rider);
        if (p == null) {
            return;
        }
        if (++p.age > FORGET || rider.isPassenger() || !(rider.level().getEntity(p.structure) instanceof StructureEntity s) || s.replica() == null) {
            PLACES.remove(rider);
            return;
        }
        if (p.shown == null) { // comeca de onde ele aparece agora, sem salto
            p.shown = s.replica().current().toLocal(new Vector3d(rider.getX(), rider.getY(), rider.getZ()), new Vector3d());
        }
        Vector3d step = new Vector3d(p.target).sub(p.shown).mul(APPROACH);
        p.shown.add(step);
        Vector3d at = s.replica().current().toWorld(p.shown, new Vector3d());
        rider.setPos(at.x, at.y, at.z);
        rider.setOnGround(true);
        if (rider instanceof LivingEntity living && step.length() < WALKING) {
            living.walkAnimation.setSpeed(0.0F); // quem anda e o veiculo
        }
    }
}
