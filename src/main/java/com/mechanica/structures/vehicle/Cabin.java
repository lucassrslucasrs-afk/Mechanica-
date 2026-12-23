package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridPos;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Assentos de uma estrutura. O do piloto e o mais perto de um painel de comando; a frente do veiculo e para onde ele olha.
 *
 * @param pilot indice do assento do piloto, ou -1 se nenhum esta perto de um painel
 */
public record Cabin(List<Seat> seats, int pilot) {
    public static final Cabin NONE = new Cabin(List.of(), -1);
    /** Distancia maxima, em blocos, entre o assento do piloto e o painel. */
    private static final int REACH = 2;
    /** Altura do assento dentro do bloco (m). */
    private static final double SEAT_HEIGHT = 0.5;

    public Cabin {
        seats = List.copyOf(seats);
        if (pilot < -1 || pilot >= seats.size()) {
            throw new IllegalArgumentException("Piloto inexistente: " + pilot);
        }
    }

    /** A ordem dos assentos nao depende da ordem de entrada: cliente e servidor precisam dos mesmos indices. */
    public static Cabin of(Collection<Seat> found, Set<GridPos> controllers) {
        List<Seat> seats = found.stream().sorted(Comparator.comparing(Seat::pos)).toList();
        int pilot = -1;
        int best = REACH + 1;
        for (int i = 0; i < seats.size(); i++) {
            for (GridPos c : controllers) {
                GridPos s = seats.get(i).pos();
                int d = Math.abs(s.x() - c.x()) + Math.abs(s.y() - c.y()) + Math.abs(s.z() - c.z());
                if (d < best) {
                    best = d;
                    pilot = i;
                }
            }
        }
        return new Cabin(seats, pilot);
    }

    public boolean hasPilotSeat() {
        return pilot >= 0;
    }

    /** Eixos do veiculo; exige assento de piloto. */
    public FlightAxes axes() {
        if (!hasPilotSeat()) {
            throw new IllegalStateException("Sem assento de piloto");
        }
        GridPos d = new GridPos(0, 0, 0).relative(seats.get(pilot).facing());
        return new FlightAxes(new Vector3d(d.x(), d.y(), d.z()), new Vector3d(0, 1, 0));
    }

    /** Onde quem senta fica apoiado, no mundo. */
    public Vector3d seatPoint(int seat, RigidBody body) {
        GridPos p = seats.get(seat).pos();
        return body.toWorld(new Vector3d(p.x() + 0.5, p.y() + SEAT_HEIGHT, p.z() + 0.5), new Vector3d());
    }

    /** Assento na mira, ou -1. @param look direcao unitaria no mundo */
    public int pick(RigidBody body, Vector3dc eye, Vector3dc look, double reach) {
        Vector3d from = body.toLocal(eye, new Vector3d());
        Vector3d dir = body.orientation().transformInverse(look, new Vector3d());
        int best = -1;
        double nearest = reach;
        for (int i = 0; i < seats.size(); i++) {
            GridPos p = seats.get(i).pos();
            double d = Ray.enter(from, dir, p.x(), p.y(), p.z(), p.x() + 1.0, p.y() + 1.0, p.z() + 1.0);
            if (d <= nearest) {
                nearest = d;
                best = i;
            }
        }
        return best;
    }

    /** Direcao horizontal da grade no mundo, em graus do jogo (0 = sul, 90 = oeste). */
    public static double yawDegrees(RigidBody body, Face facing) {
        GridPos d = new GridPos(0, 0, 0).relative(facing);
        Vector3d v = body.orientation().transform(new Vector3d(d.x(), d.y(), d.z()));
        return Math.toDegrees(Math.atan2(-v.x, v.z));
    }
}
