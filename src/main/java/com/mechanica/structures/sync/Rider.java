package com.mechanica.structures.sync;

import com.mechanica.physics.collision.EntityCollision;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Relacao de uma entidade com as estruturas: colide com elas e, quando esta em cima de uma, e carregada junto, inclusive
 * nas curvas. Um objeto por entidade.
 */
public final class Rider {
    private static final double UNCHANGED = 1.0e-7;

    private final EntityCollision collision = new EntityCollision();
    private StructureReplica support;
    /** Parte dela em que pisa. */
    private int part;
    /** Ponto da estrutura em que a entidade pisava, na grade dela. */
    private final Vector3d foothold = new Vector3d();

    /**
     * @param center onde o centro da caixa da entidade deve ficar
     * @param changed falso se a estrutura nao interferiu
     */
    public record Result(Vector3d center, boolean changed, boolean onGround) {}

    /** Ponto em que pisa, na grade da estrutura; so vale com {@link #support}. */
    public Vector3d foothold() {
        return support == null ? new Vector3d(foothold) : support.toMain(part, foothold);
    }

    /** Estrutura em que a entidade esta de pe, ou nulo. */
    public StructureReplica support() {
        return support;
    }

    /**
     * Corrige o movimento que o jogo ja fez neste tick.
     *
     * @param before centro antes do tick
     * @param after centro depois do movimento normal
     */
    public Result tick(Iterable<StructureReplica> structures, Vector3dc before, Vector3dc after, double width, double height) {
        Vector3d start = new Vector3d(before);
        if (support != null) {
            // acompanha o deslocamento do ponto em que pisava
            StructureReplica.Part under = support.part(part);
            start.add(under.current().toWorld(foothold, new Vector3d())).sub(under.previous().toWorld(foothold, new Vector3d()));
        }
        Vector3d motion = new Vector3d(after).sub(before);
        StructureReplica standing = null;
        for (StructureReplica s : structures) {
            if (!near(s, start, motion, width, height)) {
                continue;
            }
            for (int i = 0; i < s.parts(); i++) {
                StructureReplica.Part p = s.part(i);
                EntityCollision.Result r = collision.move(p.current(), p.shape(), start, width, height, motion);
                motion = r.motion();
                if (r.onGround()) {
                    standing = s;
                    part = i;
                    // embaixo do centro, e nao do canto que tocou: a entidade nao gira com o conves e escorregaria nas curvas
                    p.current().toLocal(new Vector3d(start.x + motion.x, r.support().y, start.z + motion.z), foothold);
                }
            }
        }
        support = standing;
        Vector3d center = start.add(motion);
        return new Result(center, center.distance(after) > UNCHANGED || standing != null, standing != null);
    }

    private static boolean near(StructureReplica s, Vector3dc start, Vector3dc motion, double width, double height) {
        Vector3d half = s.halfExtents();
        Vector3dc c = s.current().position();
        double reach = motion.length() + 0.5;
        return Math.abs(start.x() - c.x()) < half.x + 0.5 * width + reach && Math.abs(start.y() - c.y()) < half.y + 0.5 * height + reach
                && Math.abs(start.z() - c.z()) < half.z + 0.5 * width + reach;
    }
}
