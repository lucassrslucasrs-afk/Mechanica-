package com.mechanica.structures.vehicle;

/** Medidas de uma peca que existe em mais de um tamanho. */
public sealed interface PartSpec permits PropellerSize, WheelSpec, EngineSize, JointSpec, HydraulicSpec, WingSpec, RotorSpec {}
