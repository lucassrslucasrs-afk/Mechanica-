package com.mechanica.mechanical.grid;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.mechanical.Gearing;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;

/**
 * Dentes em volta de um bloco, que engrenam com os de blocos no mesmo plano.
 *
 * @param axis eixo em que a engrenagem gira
 */
public record Cog(Axis axis, Size size) {
    /** Parte da potencia que passa por um par de engrenagens. */
    public static final double EFFICIENCY = 0.98;

    public enum Size {
        SMALL(8),
        LARGE(16);

        private final int teeth;

        Size(int teeth) {
            this.teeth = teeth;
        }

        public int teeth() {
            return teeth;
        }
    }

    /** Posicao vizinha e o tamanho que a engrenagem dali precisa ter para os dentes se tocarem. */
    record Contact(GridPos pos, Size size) {}

    /** Duas pequenas se tocam lado a lado; uma pequena e uma grande, na diagonal. Duas grandes nao se tocam. */
    List<Contact> contacts(GridPos pos) {
        List<Face> around = new ArrayList<>();
        for (Face f : Face.values()) {
            if (f.axis() != axis) {
                around.add(f);
            }
        }
        List<Contact> out = new ArrayList<>();
        for (Face f : around) {
            if (size == Size.SMALL) {
                out.add(new Contact(pos.relative(f), Size.SMALL));
            }
            for (Face g : around) {
                if (f.axis().ordinal() < g.axis().ordinal()) {
                    out.add(new Contact(pos.relative(f).relative(g), size == Size.SMALL ? Size.LARGE : Size.SMALL));
                }
            }
        }
        return out;
    }

    /** Velocidade da outra dividida pela desta. */
    double ratioTo(Cog other) {
        return Gearing.gearMesh(size.teeth(), other.size.teeth());
    }
}
