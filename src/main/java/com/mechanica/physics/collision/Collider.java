package com.mechanica.physics.collision;

/** Caixa de colisao de um bloco em coordenadas da grade: centro, meia largura e faces expostas. */
record Collider(double x, double y, double z, double hx, double hy, double hz, int faces, Surface surface) {}
