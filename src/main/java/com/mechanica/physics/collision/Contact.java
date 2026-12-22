package com.mechanica.physics.collision;

import org.joml.Vector3d;

/** Ponto de contato. A normal aponta de A para B. */
final class Contact {
    final Vector3d point = new Vector3d();
    final Vector3d normal = new Vector3d();
    /** Distancia entre as superficies; negativa = penetracao. */
    double separation;
    Surface surface;

    // dados do solucionador
    final Vector3d localA = new Vector3d();
    final Vector3d localB = new Vector3d();
    final Vector3d armA = new Vector3d();
    final Vector3d armB = new Vector3d();
    final Vector3d friction = new Vector3d();
    double normalImpulse;
    double maxNormalImpulse;
    double normalMass;
    double baseSeparation;
    double approachSpeed;
}
