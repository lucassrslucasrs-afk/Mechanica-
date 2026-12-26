package com.mechanica.structures.entity;

import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.sync.Rider;
import com.mechanica.structures.sync.StructureReplica;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * Estruturas vivas de cada mundo e colisao das outras entidades com elas. O jogo procura entidades so em secoes vizinhas,
 * o que nao serve para uma estrutura de dezenas de blocos; daqui a lista propria.
 *
 * <p>Num mundo local, cliente e servidor usam esta classe em threads diferentes, cada um com o seu {@code Level}.
 */
public final class StructureTracker {
    private static final Map<Level, Set<StructureEntity>> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Entity, Rider> RIDERS = Collections.synchronizedMap(new WeakHashMap<>());

    /** Queda por tick de quem esta de pe no chao, no jogo (m). */
    private static final double RESTING = 0.0784;
    /** Mais devagar que isto (m/s ou rad/s), esta parada. */
    private static final double MOVING = 0.02;

    private StructureTracker() {}

    static void touch(StructureEntity e) {
        BY_LEVEL.computeIfAbsent(e.level(), l -> Collections.newSetFromMap(new WeakHashMap<>())).add(e);
    }

    private static List<StructureReplica> replicas(Level level) {
        Set<StructureEntity> set = BY_LEVEL.get(level);
        if (set == null || set.isEmpty()) {
            return List.of();
        }
        set.removeIf(Entity::isRemoved);
        List<StructureReplica> out = new ArrayList<>();
        for (StructureEntity e : set) {
            if (e.replica() != null) {
                out.add(e.replica());
            }
        }
        return out;
    }

    /** A estrutura que o mancal ou pistao deste lugar segura, ou nulo. */
    public static StructureEntity heldBy(Level level, BlockPos anchor) {
        Set<StructureEntity> set = BY_LEVEL.get(level);
        if (set != null) {
            for (StructureEntity e : set) {
                if (!e.isRemoved() && e.replica() != null && e.heldBy(anchor)) {
                    return e;
                }
            }
        }
        return null;
    }

    /** Verdadeiro se o ponto esta no seco, dentro do casco de um barco: a agua que o mundo tem ali nao conta. */
    public static boolean sheltered(Level level, double x, double y, double z) {
        return shelter(level, x, y, z) != null;
    }

    /** O barco em cujo casco seco o ponto esta, ou nulo. */
    public static StructureEntity shelter(Level level, double x, double y, double z) {
        Set<StructureEntity> set = BY_LEVEL.get(level);
        if (set == null || set.isEmpty()) {
            return null;
        }
        for (StructureEntity e : set) {
            if (!e.isRemoved() && e.shelters(x, y, z)) {
                return e;
            }
        }
        return null;
    }

    /** Cliente, no comeco de cada tick. */
    public static void advance(Level level) {
        Set<StructureEntity> set = BY_LEVEL.get(level);
        if (set != null) {
            set.removeIf(Entity::isRemoved);
            set.forEach(StructureEntity::advance);
        }
    }

    /** Onde uma entidade pisa. @param local ponto sob os pes, na grade da estrutura */
    public record Standing(StructureEntity structure, Vector3d local) {}

    /** Nulo se nao esta de pe numa estrutura que se move. */
    public static Standing standing(Entity entity) {
        Rider rider = RIDERS.get(entity);
        if (rider == null || rider.support() == null || entity.isPassenger()) {
            return null;
        }
        BodyState state = rider.support().state();
        if (state.velocity().length() < MOVING && state.angularVelocity().length() < MOVING) {
            return null;
        }
        for (StructureEntity e : BY_LEVEL.getOrDefault(entity.level(), Set.of())) {
            if (e.replica() == rider.support()) {
                return new Standing(e, rider.foothold());
            }
        }
        return null;
    }

    /** Chamar depois do tick da entidade, no lado que manda no movimento dela. */
    public static void collide(Entity entity) {
        if (entity instanceof StructureEntity || entity.noPhysics || entity.isPassenger() || entity.isSpectator()) {
            return;
        }
        List<StructureReplica> structures = replicas(entity.level());
        if (structures.isEmpty()) {
            return;
        }
        double half = 0.5 * entity.getBbHeight();
        Vector3d before = new Vector3d(entity.xo, entity.yo + half, entity.zo);
        Vector3d after = new Vector3d(entity.getX(), entity.getY() + half, entity.getZ());
        Rider.Result r = RIDERS.computeIfAbsent(entity, e -> new Rider())
                .tick(structures, before, after, entity.getBbWidth(), entity.getBbHeight());
        if (!r.changed()) {
            return;
        }
        Vector3d c = r.center();
        entity.setPos(c.x, c.y - half, c.z);
        Vec3 v = entity.getDeltaMovement();
        if (r.onGround()) {
            entity.setOnGround(true);
            entity.resetFallDistance();
            // nao zera a queda: o jogo soma a gravidade depois de andar, e quem parasse de cair so pisaria em um tick sim, outro nao
            entity.setDeltaMovement(v.x, Math.max(-RESTING, v.y), v.z);
        } else {
            // parede ou teto: corta so a parte do movimento que foi barrada
            entity.setDeltaMovement(barred(v.x, c.x - after.x), barred(v.y, c.y - after.y), barred(v.z, c.z - after.z));
        }
    }

    private static double barred(double velocity, double correction) {
        return velocity * correction < 0.0 ? 0.0 : velocity;
    }
}
