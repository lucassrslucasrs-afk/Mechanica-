package com.mechanica.structures.vehicle;

import com.mechanica.structures.selection.GridPos;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Uma articulacao de um veiculo montado, de um ou mais blocos no mesmo eixo.
 *
 * @param parent lado que segura, em {@link Limbs}
 * @param child lado que se mexe
 * @param pivot ponto do eixo, na grade de blocos
 * @param axis em volta de que o lado que se mexe gira; positivo ergue, ou leva para a direita
 * @param sense 1 se a frente do bloco gira para o lado positivo do eixo do bloco quando o angulo cresce, e -1 se para o outro
 * @param channel par de teclas que a move, de 0 a 3
 * @param way 1, ou -1 com as teclas trocadas
 */
public record Joint(JointKind kind, List<GridPos> blocks, int parent, int child, Vector3dc pivot, Vector3dc axis, double sense, int channel, int way) {
    public Joint {
        blocks = List.copyOf(blocks);
        pivot = new Vector3d(pivot);
        axis = new Vector3d(axis);
    }

    /** Peso que ela ergue (N m). */
    double strength() {
        return kind.torque() * blocks.size();
    }

    /** O mesmo com oleo na pressao cheia. */
    double oilStrength() {
        return kind.oilTorque() * blocks.size();
    }
}
