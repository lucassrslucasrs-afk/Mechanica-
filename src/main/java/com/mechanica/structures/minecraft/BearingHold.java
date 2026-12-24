package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.structures.bearing.Swing;
import com.mechanica.structures.bearing.WormGear;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Uma estrutura presa num mancal: a cada tick segue o eixo dele, e para se bater em algo. */
final class BearingHold {
    /** Quanto a estrutura pode entrar no terreno (m). O canto de um bloco que gira encostado numa parede ja entra 0,21. */
    private static final double MAX_DEPTH = 0.3;

    private final Swing swing;
    private final RigidBody body;
    private final int bodyId;
    private final int blocks;
    private double depth;
    private double omega;
    private double target;
    private boolean blocked;
    private boolean misfit;

    BearingHold(Swing swing, RigidBody body, int bodyId, int blocks) {
        this.swing = swing;
        this.body = body;
        this.bodyId = bodyId;
        this.blocks = blocks;
        this.target = swing.angle();
        body.setDriven(true);
        place(swing.angle(), 0.0);
    }

    Swing swing() {
        return swing;
    }

    MassProperties mass() {
        return body.mass();
    }

    int blocks() {
        return blocks;
    }

    /** Rotacao da estrutura agora (rad/s). */
    double omega() {
        return omega;
    }

    /** Verdadeiro se um bloco do mundo a impede de girar. */
    boolean blocked() {
        return blocked;
    }

    /** Verdadeiro se tentou voltar a ser blocos e o lugar estava ocupado. */
    boolean misfit() {
        return misfit;
    }

    /** O lugar estava ocupado: continua presa. */
    void refuse() {
        swing.setHoming(false);
        misfit = true;
    }

    private void place(double angle, double speed) {
        body.moveTo(swing.hinge().pose(body.mass().center(), angle, speed));
    }

    /** Volta para onde pode ser desmontada, agora. */
    void snap() {
        swing.moveTo(swing.hinge().rest(swing.angle()));
        target = swing.angle();
        omega = 0.0;
        place(target, 0.0);
    }

    /** O mancal deste giro, ou nulo se ele foi quebrado, levado ou virado. */
    SwivelBearingBlockEntity bearing(ServerLevel level) {
        return level.getBlockEntity(LevelStructureView.toBlockPos(swing.hinge().bearing())) instanceof SwivelBearingBlockEntity b
                && b.front() == swing.hinge().facing() ? b : null;
    }

    /**
     * Antes do passo da fisica: decide quanto girar.
     *
     * @return falso se a estrutura deve voltar a ser blocos: o mancal sumiu, ou ela acabou de encaixar
     */
    boolean plan(ServerLevel level, CollisionWorld collisions, double dt) {
        BlockPos at = LevelStructureView.toBlockPos(swing.hinge().bearing());
        if (!level.isLoaded(at) || collisions.unloaded(bodyId)) {
            stay(false);
            return true;
        }
        SwivelBearingBlockEntity bearing = bearing(level);
        if (bearing == null || swing.homing() && swing.atRest()) {
            stay(false);
            return false;
        }
        double next = swing.next(WormGear.output(bearing.shaftRate()), bearing.travel(), dt);
        if (next == swing.angle()) {
            stay(blocked && bearing.shaftRate() != 0.0);
            return true;
        }
        place(next, 0.0);
        double deeper = collisions.terrainDepth(bodyId);
        if (!swing.homing() && deeper > MAX_DEPTH && deeper > depth) { // para o outro lado ainda pode
            stay(true);
            return true;
        }
        depth = deeper;
        blocked = false;
        misfit = false;
        target = next;
        omega = (next - swing.angle()) / dt;
        place(swing.angle(), omega);
        return true;
    }

    private void stay(boolean stopped) {
        blocked = stopped;
        target = swing.angle();
        omega = 0.0;
        place(target, 0.0);
    }

    /** Depois do passo: o angulo exato, sem o erro do caminho. */
    void finish() {
        swing.moveTo(target);
        place(swing.angle(), omega);
    }
}
