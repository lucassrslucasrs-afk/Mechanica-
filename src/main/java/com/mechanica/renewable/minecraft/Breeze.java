package com.mechanica.renewable.minecraft;

import com.mechanica.renewable.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * O vento num lugar do mundo: a conta de {@link Wind} com a altura acima do mar, o tempo e os blocos que estao na frente, do
 * lado de onde ele vem. Sem ceu (Nether) nao venta.
 */
public final class Breeze {
    /** Passos na direcao do vento em que se procuram blocos que o tiram. */
    private static final int UPWIND = 8;

    /**
     * @param speed m/s, ja sem o que os blocos tiram
     * @param from de onde vem, em radianos a partir do norte no sentido horario
     * @param shelter parte tirada pelos blocos, de 0 a 1
     * @param height metros acima do nivel do mar
     */
    public record Air(double speed, double from, double shelter, double height) {
        public static final Air CALM = new Air(0.0, 0.0, 0.0, 0.0);

        /** Nome do rumo de onde vem: N, NE, L, SE, S, SO, O, NO. */
        public String compass() {
            String[] names = {"N", "NE", "L", "SE", "S", "SO", "O", "NO"};
            return names[(int) Math.floorMod(Math.round(from / (Math.PI / 4.0)), 8L)];
        }
    }

    private Breeze() {}

    /** Para onde aponta quem olha para o vento (de onde ele vem), no plano: x para leste, z para o sul. */
    public static Vec3 toward(double from) {
        return new Vec3(Math.sin(from), 0.0, -Math.cos(from));
    }

    /** Para onde olha um lado horizontal, em radianos a partir do norte no sentido horario. */
    public static double yaw(net.minecraft.core.Direction side) {
        return (side.get2DDataValue() * 0.5 * Math.PI + Math.PI) % (2.0 * Math.PI); // no jogo o sul e 0
    }

    /** Sem ceu de verdade nao ha vento nem sol. */
    public static boolean outdoors(Level level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
    }

    /**
     * Vento no bloco, com o disco de raio {@code radius} (m) encarando o vento.
     */
    public static Air at(ServerLevel level, BlockPos pos, double radius) {
        if (!outdoors(level)) {
            return Air.CALM;
        }
        long seed = level.getSeed();
        double ticks = level.getGameTime();
        double from = Wind.direction(seed, ticks);
        double height = Math.max(1.0, pos.getY() + 0.5 - level.getSeaLevel() + 1.0);
        double shelter = shelter(level, pos, from, radius);
        double v = Wind.speed(seed, ticks, height, level.isRaining(), level.isThundering(), shelter);
        return new Air(v, from, shelter, height);
    }

    /** Parte do vento tirada por blocos solidos na frente do disco, pesando mais os mais perto. */
    static double shelter(ServerLevel level, BlockPos pos, double from, double radius) {
        Vec3 ahead = toward(from);
        Vec3 side = new Vec3(Math.cos(from), 0.0, Math.sin(from));
        int reach = (int) Math.ceil(Math.max(0.5, radius));
        int step = Math.max(1, reach / 2);
        double hit = 0.0;
        double all = 0.0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int k = 1; k <= UPWIND; k++) {
            double weight = 1.0 / k;
            for (int u = -reach; u <= reach; u += step) {
                for (int v = -reach; v <= reach; v += step) {
                    double x = pos.getX() + 0.5 + ahead.x * (k + radius * 0.2) + side.x * u;
                    double z = pos.getZ() + 0.5 + ahead.z * (k + radius * 0.2) + side.z * u;
                    at.set(Math.floor(x), pos.getY() + v, Math.floor(z));
                    if (!level.isLoaded(at)) {
                        continue;
                    }
                    all += weight;
                    if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        hit += weight;
                    }
                }
            }
        }
        return all == 0.0 ? 0.0 : Math.clamp(1.6 * hit / all, 0.0, 1.0);
    }

    /**
     * Primeiro bloco solido no caminho das pas, ou nulo se o disco esta livre.
     *
     * @param center meio do disco
     * @param facing para onde o disco olha, em radianos a partir do norte
     */
    public static BlockPos blocking(Level level, BlockPos center, double facing, double radius, BlockPos ignore) {
        Vec3 side = new Vec3(Math.cos(facing), 0.0, Math.sin(facing));
        int r = (int) Math.floor(radius);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int u = -r; u <= r; u++) {
            for (int v = -r; v <= r; v++) {
                if (u * u + v * v > radius * radius || u == 0 && v == 0) {
                    continue;
                }
                at.set(Math.floor(center.getX() + 0.5 + side.x * u), center.getY() + v, Math.floor(center.getZ() + 0.5 + side.z * u));
                if (at.equals(ignore) || !level.isLoaded(at)) {
                    continue;
                }
                if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                    return at.immutable();
                }
            }
        }
        return null;
    }
}
