package com.mechanica.materials.component;

import com.mechanica.api.component.ComponentType;
import com.mechanica.api.component.IComponent;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.materials.strength.CircularSection;
import com.mechanica.materials.strength.StrengthCalculator;
import com.mechanica.materials.strength.StructuralMember;
import com.mechanica.materials.wear.WearProfile;

/**
 * Especificacao de uma INSTANCIA de componente: tipo, material, secao e qualidade.
 * Para dominios nao mecanicos (condutor, valvula, reservatorio) a secao e uma aproximacao: limites
 * eletricos e de pressao proprios virao com os Modulos 17 e 24.
 *
 * @param quality qualidade em [0,25; 4] (1 = padrao; 2 = vida dupla)
 */
public record ComponentSpec(ComponentKind kind, PhysicalProperties material, CircularSection section, double quality)
        implements IComponent {

    public ComponentSpec {
        if (kind == null || material == null || section == null) {
            throw new IllegalArgumentException("kind, material e section sao obrigatorios");
        }
        if (!(quality >= 0.25 && quality <= 4.0)) {
            throw new IllegalArgumentException("quality fora de [0,25; 4]: " + quality);
        }
    }

    @Override
    public ComponentType componentType() {
        return kind.componentType();
    }

    public StructuralMember structuralMember() {
        return new StructuralMember(material, section, kind.failureMode());
    }

    public WearProfile wearProfile() {
        return new WearProfile(kind.ratedLifeSeconds());
    }

    /** Tensao equivalente nominal (Pa): resistencia a frio / fator de seguranca NOMINAL (2,0). */
    public double ratedStressPa() {
        return material.tensileStrength() * 1.0e6 / StrengthCalculator.NOMINAL_MIN_SF;
    }

    /** Torque (N·m) que, sozinho, produz a tensao nominal: tau = sigma/sqrt(3). */
    public double ratedTorqueNewtonMeters() {
        return ratedStressPa() / Math.sqrt(3.0) * section.torsionSectionModulusCubicMeters();
    }

    /** Forca axial (N) que, sozinha, produz a tensao nominal. */
    public double ratedAxialForceNewtons() {
        return ratedStressPa() * section.areaSquareMeters();
    }
}
