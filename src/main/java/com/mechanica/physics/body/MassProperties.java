package com.mechanica.physics.body;

import com.mechanica.api.structure.IPhysicalBody;
import com.mechanica.physics.math.MathUtil;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Massa, centro de massa e tensor de inercia no referencial LOCAL do corpo (os eixos da grade de blocos). A inercia e em
 * torno do centro de massa e pode ter termos fora da diagonal. Imutavel.
 */
public final class MassProperties implements IPhysicalBody {
    private final double mass;
    private final Vector3d center;
    private final Matrix3d inertia;
    private final Matrix3d inverseInertia;

    private MassProperties(double mass, Vector3dc center, Matrix3dc inertia) {
        if (!(mass > 0.0) || !Double.isFinite(mass)) {
            throw new IllegalArgumentException("Massa deve ser > 0 e finita: " + mass);
        }
        MathUtil.requireFinite(center, "center");
        // positiva definida (menores principais) = corpo com extensao real
        boolean solid = inertia.m00() > 0.0 && inertia.m00() * inertia.m11() - inertia.m01() * inertia.m10() > 0.0
                && inertia.determinant() > 0.0 && Double.isFinite(inertia.determinant());
        if (!solid) {
            throw new IllegalArgumentException("Tensor de inercia invalido");
        }
        this.mass = mass;
        this.center = new Vector3d(center);
        this.inertia = new Matrix3d(inertia);
        this.inverseInertia = inertia.invert(new Matrix3d());
    }

    /** Caixa homogenea alinhada aos eixos locais. */
    public static MassProperties box(double massKg, Vector3dc center, double sizeX, double sizeY, double sizeZ) {
        if (!(sizeX > 0.0 && sizeY > 0.0 && sizeZ > 0.0)) {
            throw new IllegalArgumentException("Dimensoes devem ser > 0");
        }
        double k = massKg / 12.0;
        return new MassProperties(massKg, center, new Matrix3d().scaling(k * (sizeY * sizeY + sizeZ * sizeZ),
                k * (sizeX * sizeX + sizeZ * sizeZ), k * (sizeX * sizeX + sizeY * sizeY)));
    }

    @Override
    public double massKg() {
        return mass;
    }

    public Vector3dc center() {
        return center;
    }

    /** Em torno do centro de massa, nos eixos locais (kg·m²). */
    public Matrix3dc inertia() {
        return inertia;
    }

    public Matrix3dc inverseInertia() {
        return inverseInertia;
    }

    /** Os dois corpos como um so (carga embarcada, bloco acrescentado). */
    public MassProperties plus(MassProperties other) {
        return new Accumulator().add(this, 1.0).add(other, 1.0).build();
    }

    /** A mesma massa, girada e levada para outro lugar da grade. */
    public MassProperties moved(Quaterniondc turn, Vector3dc shift) {
        Matrix3d r = new Matrix3d().set(turn);
        Matrix3d tensor = new Matrix3d(r).mul(inertia).mul(r.transpose(new Matrix3d()));
        return new MassProperties(mass, turn.transform(new Vector3d(center)).add(shift), tensor);
    }

    /** Desfaz {@link #plus}: retira uma parte que esta no corpo. */
    public MassProperties minus(MassProperties part) {
        return new Accumulator().add(this, 1.0).add(part, -1.0).build();
    }

    /**
     * Soma muitas partes em uma passada. Acumula em torno da primeira parte, e nao da origem, para nao perder precisao
     * quando a estrutura esta longe dela.
     */
    public static final class Accumulator {
        private Vector3d reference;
        private double mass;
        private double mx;
        private double my;
        private double mz;
        private double xx;
        private double yy;
        private double zz;
        private double xy;
        private double xz;
        private double yz;

        public Accumulator add(MassProperties part) {
            return add(part, 1.0);
        }

        /** Cubo homogeneo de 1 m, o caso de um bloco inteiro. */
        public Accumulator addBlock(double massKg, double centerX, double centerY, double centerZ) {
            if (!(massKg > 0.0) || !Double.isFinite(massKg)) {
                throw new IllegalArgumentException("Massa deve ser > 0 e finita: " + massKg);
            }
            point(massKg, centerX, centerY, centerZ);
            double own = massKg / 6.0;
            xx += own;
            yy += own;
            zz += own;
            return this;
        }

        private Accumulator add(MassProperties part, double sign) {
            Vector3d c = part.center;
            point(sign * part.mass, c.x, c.y, c.z);
            xx += sign * part.inertia.m00();
            yy += sign * part.inertia.m11();
            zz += sign * part.inertia.m22();
            xy += sign * part.inertia.m01();
            xz += sign * part.inertia.m02();
            yz += sign * part.inertia.m12();
            return this;
        }

        /** Teorema dos eixos paralelos. */
        private void point(double m, double cx, double cy, double cz) {
            if (reference == null) {
                reference = new Vector3d(cx, cy, cz);
            }
            double x = cx - reference.x;
            double y = cy - reference.y;
            double z = cz - reference.z;
            mass += m;
            mx += m * x;
            my += m * y;
            mz += m * z;
            xx += m * (y * y + z * z);
            yy += m * (x * x + z * z);
            zz += m * (x * x + y * y);
            xy -= m * x * y;
            xz -= m * x * z;
            yz -= m * y * z;
        }

        public MassProperties build() {
            if (reference == null) {
                throw new IllegalStateException("Nenhuma parte");
            }
            if (!(mass > 0.0)) {
                throw new IllegalArgumentException("Massa resultante deve ser > 0: " + mass);
            }
            double x = mx / mass;
            double y = my / mass;
            double z = mz / mass;
            double ixy = xy + mass * x * y;
            double ixz = xz + mass * x * z;
            double iyz = yz + mass * y * z;
            Matrix3d tensor = new Matrix3d(
                    xx - mass * (y * y + z * z), ixy, ixz,
                    ixy, yy - mass * (x * x + z * z), iyz,
                    ixz, iyz, zz - mass * (x * x + y * y));
            return new MassProperties(mass, new Vector3d(reference).add(x, y, z), tensor);
        }
    }
}
