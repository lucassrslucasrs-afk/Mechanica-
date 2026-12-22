package com.mechanica.physics.collision;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Movimento de uma entidade (caixa alinhada ao mundo, como as do Minecraft) contra uma estrutura em qualquer orientacao.
 * Corrige so a entidade; o efeito na estrutura fica com quem chama, com {@link Result#support()}.
 */
public final class EntityCollision {
    private static final double MAX_STEP = 0.2;
    private static final int MAX_STEPS = 64;
    private static final int PUSHES = 8;
    /** Folga deixada entre a entidade e a superficie (m). */
    private static final double SKIN = 1.0e-4;
    /** Inclinacao maxima em que da para ficar de pe: 45 graus. */
    private static final double WALKABLE = Math.sqrt(0.5);

    private final BoxCollision boxes = new BoxCollision();
    private final OrientedBox entity = new OrientedBox();
    private final OrientedBox cell = new OrientedBox();
    private final Vector3d temp = new Vector3d();

    /**
     * @param motion deslocamento realmente possivel (m)
     * @param onGround verdadeiro se a entidade esta de pe na estrutura
     * @param support ponto da estrutura em que ela pisa, no mundo; nulo se nao pisa
     */
    public record Result(Vector3d motion, boolean onGround, Vector3d support) {}

    /**
     * @param center centro da caixa da entidade
     * @param motion deslocamento desejado neste tick (m), relativo ao mundo
     */
    public Result move(RigidBody body, BodyShape shape, Vector3dc center, double width, double height, Vector3dc motion) {
        if (!(width > 0.0) || !(height > 0.0) || !Double.isFinite(width + height + motion.length())) {
            throw new IllegalArgumentException("Caixa ou movimento invalido");
        }
        entity.half[0] = 0.5 * width;
        entity.half[1] = 0.5 * height;
        entity.half[2] = 0.5 * width;
        entity.faces = OrientedBox.ALL_FACES;
        entity.surface = Surface.DEFAULT;
        cell.setAxes(body.orientation(), temp);
        Vector3d at = new Vector3d(center);
        Vector3d left = new Vector3d(motion);
        Vector3d support = null;
        int steps = (int) Math.clamp(Math.ceil(motion.length() / MAX_STEP), 1, MAX_STEPS);
        for (int i = 0; i < steps; i++) {
            Vector3d part = new Vector3d(left).mul(1.0 / (steps - i));
            left.sub(part);
            at.add(part);
            for (int push = 0; push < PUSHES; push++) {
                Contact deepest = deepest(body, shape, at);
                if (deepest == null) {
                    break;
                }
                Vector3d n = deepest.normal;
                if (n.y > WALKABLE) { // chao: empurra para cima, sem escorregar na inclinacao
                    at.y += (SKIN - deepest.separation) / n.y;
                    support = new Vector3d(deepest.point).fma(-0.5 * deepest.separation, n);
                    left.y = Math.max(0.0, left.y);
                } else {
                    at.fma(SKIN - deepest.separation, n);
                    double into = left.dot(n);
                    if (into < 0.0) {
                        left.fma(-into, n); // desliza ao longo da parede
                    }
                }
            }
        }
        return new Result(at.sub(center), support != null, support);
    }

    /** Contato mais profundo, com a normal da estrutura para a entidade; nulo se nao se tocam. */
    private Contact deepest(RigidBody body, BodyShape shape, Vector3d at) {
        entity.cx = at.x;
        entity.cy = at.y;
        entity.cz = at.z;
        Vector3d local = body.toLocal(at, new Vector3d());
        double rx = entity.extent(cell.axes[0], cell.axes[1], cell.axes[2]);
        double ry = entity.extent(cell.axes[3], cell.axes[4], cell.axes[5]);
        double rz = entity.extent(cell.axes[6], cell.axes[7], cell.axes[8]);
        List<Contact> found = new ArrayList<>();
        for (int x = CollisionWorld.floor(local.x - rx); x <= CollisionWorld.floor(local.x + rx); x++) {
            for (int y = CollisionWorld.floor(local.y - ry); y <= CollisionWorld.floor(local.y + ry); y++) {
                for (int z = CollisionWorld.floor(local.z - rz); z <= CollisionWorld.floor(local.z + rz); z++) {
                    for (Collider c : shape.at(new GridPos(x, y, z))) {
                        body.toWorld(temp.set(c.x(), c.y(), c.z()), temp);
                        cell.cx = temp.x;
                        cell.cy = temp.y;
                        cell.cz = temp.z;
                        cell.half[0] = c.hx();
                        cell.half[1] = c.hy();
                        cell.half[2] = c.hz();
                        cell.faces = c.faces();
                        cell.surface = c.surface();
                        boxes.collide(cell, entity, 0.0, found);
                    }
                }
            }
        }
        Contact deepest = null;
        for (Contact c : found) {
            if (c.separation < 0.0 && (deepest == null || c.separation < deepest.separation)) {
                deepest = c;
            }
        }
        return deepest;
    }
}
