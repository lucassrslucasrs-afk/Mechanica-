package com.mechanica.structures.body;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.selection.GridPos;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Passagem entre a grade de blocos e o corpo rigido. O bloco local (x, y, z) ocupa de (x, y, z) a (x+1, y+1, z+1). */
public final class StructureBody {
    private StructureBody() {}

    /**
     * Encaixe da estrutura na grade.
     *
     * @param origin posicao do mundo para o bloco local (0, 0, 0), como em {@code StructureAssembler.disassemble}
     * @param angleErrorRad quanto o corpo teria que girar para encaixar (inclui inclinacao)
     * @param offsetMeters quanto o bloco local (0, 0, 0) teria que andar para encaixar
     * @param tiltRad so a inclinacao, sem o giro para os lados
     */
    public record Alignment(GridPos origin, QuarterTurn turn, double angleErrorRad, double offsetMeters, double tiltRad) {}

    public static MassProperties massOf(AssembledStructure<?> structure) {
        MassProperties.Accumulator sum = new MassProperties.Accumulator();
        structure.parts().forEach((p, part) -> sum.addBlock(part.traits().massKg(), p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
        return sum.build();
    }

    /** Corpo parado, exatamente onde a estrutura estava no mundo. */
    public static RigidBody create(AssembledStructure<?> structure, GridPos worldOrigin) {
        MassProperties mass = massOf(structure);
        return new RigidBody(mass, BodyState.atRest(new Vector3d(mass.center()).add(worldOrigin.x(), worldOrigin.y(), worldOrigin.z())));
    }

    /** Rotacao correspondente a um giro da grade. Visto de cima, horario e negativo em torno de +Y. */
    public static Quaterniond rotation(QuarterTurn turn) {
        double angle = switch (turn) {
            case NONE -> 0.0;
            case CLOCKWISE -> -Math.PI / 2;
            case HALF -> Math.PI;
            case COUNTERCLOCKWISE -> Math.PI / 2;
        };
        return new Quaterniond().fromAxisAngleRad(0.0, 1.0, 0.0, angle);
    }

    /** Angulo entre o alto da estrutura e o do mundo; virar para os lados nao conta. */
    private static double tilt(RigidBody body) {
        return Math.acos(Math.clamp(body.orientation().transform(new Vector3d(0.0, 1.0, 0.0)).y, -1.0, 1.0));
    }

    /**
     * Poe de pe um corpo tombado, no mesmo lugar e parado.
     *
     * @param forward frente na grade local, que continua apontando para o mesmo lado
     * @param bottom bloco mais baixo da grade local
     */
    public static BodyState upright(RigidBody body, Vector3dc forward, int bottom, double floor) {
        Vector3d nose = body.orientation().transform(forward, new Vector3d());
        double yaw = Math.atan2(nose.x, nose.z) - Math.atan2(forward.x(), forward.z());
        return new BodyState(new Vector3d(body.position().x(), floor + body.mass().center().y() - bottom, body.position().z()),
                new Quaterniond().fromAxisAngleRad(0.0, 1.0, 0.0, yaw), new Vector3d(), new Vector3d());
    }

    /** Encaixe mais proximo. Quem chama decide o erro aceitavel antes de desmontar. */
    public static Alignment align(RigidBody body) {
        QuarterTurn best = QuarterTurn.NONE;
        double closeness = -1.0;
        for (QuarterTurn t : QuarterTurn.values()) {
            double c = Math.abs(rotation(t).dot(body.orientation())); // q e -q sao a mesma rotacao
            if (c > closeness) {
                closeness = c;
                best = t;
            }
        }
        // gira em torno do centro de massa: um veiculo longo e torto fica onde esta, em vez de girar em torno de uma ponta
        Vector3dc corner = rotation(best).transform(new Vector3d(0.5, 0.5, 0.5).sub(body.mass().center())).add(body.position());
        GridPos origin = new GridPos((int) Math.floor(corner.x()), (int) Math.floor(corner.y()), (int) Math.floor(corner.z()));
        double offset = corner.distance(new Vector3d(origin.x() + 0.5, origin.y() + 0.5, origin.z() + 0.5));
        return new Alignment(origin, best, 2.0 * Math.acos(Math.min(1.0, closeness)), offset, tilt(body));
    }
}
