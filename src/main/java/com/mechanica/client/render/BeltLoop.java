package com.mechanica.client.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Contorno de uma correia em volta de duas polias iguais, no plano delas. A primeira esta na origem.
 */
final class BeltLoop {
    /** Trechos retos de cada meia volta. */
    private static final int ARC = 8;

    /**
     * @param x centro da polia mais perto deste ponto, e nao o ponto em si: a grossura da correia se soma na direcao da normal
     * @param normalX direcao para fora
     * @param along caminho desde o comeco (blocos)
     */
    record Point(double x, double y, double normalX, double normalY, double along) {}

    private BeltLoop() {}

    /**
     * Pontos em ordem, com o primeiro repetido no fim. Quando a polia gira no sentido positivo, a correia anda ao contrario desta ordem.
     *
     * @param x centro da segunda polia
     */
    static List<Point> around(double x, double y, double radius) {
        double length = Math.hypot(x, y);
        double tx = x / length;
        double ty = y / length;
        double nx = -ty; // direcao da outra polia girada um quarto de volta
        double ny = tx;
        double along = 0.0;
        double step = 2.0 * radius * Math.sin(Math.PI / ARC / 2.0);
        List<Point> out = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? 1.0 : -1.0;
            for (int i = 0; i <= ARC; i++) {
                // meia volta que termina onde comeca o lado reto
                double a = Math.PI * (1.0 - (double) i / ARC);
                double px = sign * (nx * Math.cos(a) - tx * Math.sin(a));
                double py = sign * (ny * Math.cos(a) - ty * Math.sin(a));
                out.add(new Point(side == 0 ? 0.0 : x, side == 0 ? 0.0 : y, px, py, along));
                along += i < ARC ? step : length;
            }
        }
        Point first = out.get(0);
        out.add(new Point(first.x, first.y, first.normalX, first.normalY, along));
        return out;
    }
}
