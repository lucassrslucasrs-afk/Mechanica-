package com.mechanica.industrial.heavy;

/** Angulos de um braco de duas partes para a ponta chegar num lugar, com o cotovelo para cima. */
public final class ArmGeometry {
    /** Altura da articulacao de baixo, acima do bloco (m). */
    public static final double SHOULDER = 1.3;

    private ArmGeometry() {}

    /**
     * @param boom inclinacao da lanca acima do horizonte (rad)
     * @param stick inclinacao do braco da frente acima do horizonte; negativa para baixo
     */
    public record Angles(double boom, double stick) {}

    /**
     * @param reach distancia horizontal da ponta (m)
     * @param height altura da ponta em relacao ao chao do bloco
     */
    public static Angles solve(double reach, double height, double boomLength, double stickLength) {
        double up = height - SHOULDER;
        double longest = boomLength + stickLength;
        double shortest = Math.abs(boomLength - stickLength);
        double d = Math.clamp(Math.hypot(reach, up), Math.max(1.0e-3, shortest), longest);
        double direction = Math.atan2(up, reach);
        double boom = direction + Math.acos(Math.clamp((boomLength * boomLength + d * d - stickLength * stickLength) / (2.0 * boomLength * d), -1.0, 1.0));
        double tipX = d * Math.cos(direction);
        double tipY = d * Math.sin(direction);
        return new Angles(boom, Math.atan2(tipY - boomLength * Math.sin(boom), tipX - boomLength * Math.cos(boom)));
    }
}
