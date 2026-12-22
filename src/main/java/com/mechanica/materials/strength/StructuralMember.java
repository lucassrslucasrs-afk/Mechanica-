package com.mechanica.materials.strength;

import com.mechanica.materials.PhysicalProperties;

/** Membro estrutural: material (propriedades fisicas), secao e comportamento de falha da sua categoria. */
public record StructuralMember(PhysicalProperties material, CircularSection section, FailureMode failureMode) {
    public StructuralMember {
        if (material == null || section == null || failureMode == null) {
            throw new IllegalArgumentException("material, secao e modo de falha sao obrigatorios");
        }
    }
}
