package com.mechanica.physics.collision;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;

/**
 * Reduz centenas de contatos de um piso a poucos. Para contatos de mesma normal, os pontos extremos dao o mesmo apoio
 * que todos: o corpo so tomba para fora do contorno deles.
 */
final class ContactReducer {
    private static final double SAME_NORMAL = 0.99;
    private static final int DIRECTIONS = 8;
    /** Faixa de profundidade considerada "a mesma" (m). */
    private static final double SAME_DEPTH = 0.02;

    private ContactReducer() {}

    static List<Contact> reduce(List<Contact> contacts) {
        if (contacts.size() <= 4) {
            return contacts;
        }
        List<List<Contact>> groups = new ArrayList<>();
        for (Contact c : contacts) {
            List<Contact> home = null;
            for (List<Contact> g : groups) {
                Contact first = g.get(0);
                if (first.normal.dot(c.normal) > SAME_NORMAL && first.surface.equals(c.surface)) {
                    home = g;
                    break;
                }
            }
            if (home == null) {
                home = new ArrayList<>();
                groups.add(home);
            }
            home.add(c);
        }
        List<Contact> out = new ArrayList<>();
        for (List<Contact> g : groups) {
            if (g.size() <= 4) {
                out.addAll(g);
            } else {
                extremes(g, out);
            }
        }
        return out;
    }

    private static void extremes(List<Contact> group, List<Contact> out) {
        Contact deepest = group.get(0);
        for (Contact c : group) {
            if (c.separation < deepest.separation) {
                deepest = c;
            }
        }
        Vector3d n = deepest.normal;
        Vector3d u = Math.abs(n.x) < 0.7 ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0);
        u.cross(n).normalize();
        Vector3d v = n.cross(u, new Vector3d());
        List<Contact> kept = new ArrayList<>();
        kept.add(deepest);
        for (int pass = 0; pass < 2; pass++) { // primeiro os que ja tocam, depois todos
            double limit = pass == 0 ? deepest.separation + SAME_DEPTH : Double.POSITIVE_INFINITY;
            for (int i = 0; i < DIRECTIONS; i++) {
                double angle = 2.0 * Math.PI * i / DIRECTIONS + 0.1; // fora dos eixos: evita empates na grade
                double cu = Math.cos(angle);
                double cv = Math.sin(angle);
                Contact far = null;
                double reach = Double.NEGATIVE_INFINITY;
                for (Contact c : group) {
                    double d = cu * offset(c, deepest, u) + cv * offset(c, deepest, v);
                    if (c.separation <= limit && d > reach) {
                        reach = d;
                        far = c;
                    }
                }
                if (!near(kept, far)) {
                    kept.add(far);
                }
            }
        }
        out.addAll(kept);
    }

    private static double offset(Contact c, Contact origin, Vector3d axis) {
        return (c.point.x - origin.point.x) * axis.x + (c.point.y - origin.point.y) * axis.y + (c.point.z - origin.point.z) * axis.z;
    }

    private static boolean near(List<Contact> kept, Contact c) {
        for (Contact k : kept) {
            if (k == c || k.point.distance(c.point) < 1.0e-3) {
                return true;
            }
        }
        return false;
    }
}
