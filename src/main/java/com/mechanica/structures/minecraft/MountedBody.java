package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.structures.bearing.Mount;
import net.minecraft.server.level.ServerLevel;

/** Uma estrutura presa num mancal ou pistao: a cada tick segue o eixo dele, e para se bater em algo. */
final class MountedBody {
    private final Mount mount;
    private final RigidBody body;
    private final int bodyId;
    private final int blocks;
    private double depth;
    private double speed;
    private double target;
    private boolean blocked;
    private boolean atEnd;
    private boolean misfit;

    MountedBody(Mount mount, RigidBody body, int bodyId, int blocks) {
        this.mount = mount;
        this.body = body;
        this.bodyId = bodyId;
        this.blocks = blocks;
        this.target = mount.value();
        body.setDriven(true);
        place(mount.value(), 0.0);
    }

    Mount mount() {
        return mount;
    }

    MassProperties mass() {
        return body.mass();
    }

    int blocks() {
        return blocks;
    }

    /** Velocidade agora: rad/s no mancal, m/s no pistao. */
    double speed() {
        return speed;
    }

    /** Verdadeiro se bateu em algo ou esta no fim do curso. */
    boolean stopped() {
        return blocked || atEnd;
    }

    /** Verdadeiro se um bloco do mundo a impede de andar. */
    boolean blocked() {
        return blocked;
    }

    /** Verdadeiro se tentou voltar a ser blocos e o lugar estava ocupado. */
    boolean misfit() {
        return misfit;
    }

    /** Torque que o eixo sente (N·m). */
    double shaftTorque() {
        return mount.shaftTorque(body.mass(), speed, blocked || atEnd || mount.homing());
    }

    /** O lugar estava ocupado: continua presa. */
    void refuse() {
        mount.setHoming(false);
        misfit = true;
    }

    private void place(double value, double now) {
        body.moveTo(mount.pose(body.mass().center(), value, now));
    }

    /** Volta para onde pode ser desmontada, agora. */
    void snap() {
        mount.moveTo(mount.rest(mount.value()));
        stay();
    }

    /** O bloco que a segura, ou nulo se ele foi quebrado, levado ou virado. */
    MountBlockEntity holder(ServerLevel level) {
        return level.getBlockEntity(LevelStructureView.toBlockPos(mount.anchor())) instanceof MountBlockEntity b && b.fits(mount) ? b : null;
    }

    /**
     * Antes do passo da fisica: decide quanto andar.
     *
     * @return falso se a estrutura deve voltar a ser blocos: quem a segura sumiu, ou ela acabou de encaixar
     */
    boolean plan(ServerLevel level, CollisionWorld collisions, double dt) {
        if (!level.isLoaded(LevelStructureView.toBlockPos(mount.anchor())) || collisions.unloaded(bodyId)) {
            stay();
            return true;
        }
        MountBlockEntity holder = holder(level);
        if (holder == null || mount.homing() && mount.atRest()) {
            stay();
            return false;
        }
        double drive = holder.drive();
        double next = mount.next(mount.speed(drive), holder.reach(), dt);
        if (next == mount.value()) {
            stay();
            atEnd = drive != 0.0;
            blocked &= atEnd;
            return true;
        }
        place(next, 0.0);
        double deeper = collisions.terrainDepth(bodyId);
        if (!mount.homing() && deeper > mount.maxDepth() && deeper > depth) { // para o outro lado ainda pode
            stay();
            blocked = true;
            return true;
        }
        depth = deeper;
        blocked = false;
        atEnd = false;
        misfit = false;
        target = next;
        speed = (next - mount.value()) / dt;
        place(mount.value(), speed);
        return true;
    }

    private void stay() {
        target = mount.value();
        speed = 0.0;
        place(target, 0.0);
    }

    /** Depois do passo: o lugar exato, sem o erro do caminho. */
    void finish() {
        mount.moveTo(target);
        place(mount.value(), speed);
    }
}
