package com.mechanica.client;

import com.mechanica.config.ConfigLimits;
import com.mechanica.physics.units.TemperatureDisplayUnit;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Configuracoes de cliente (mechanica-client.toml): apenas visualizacao; nunca afetam a simulacao. */
public final class ClientConfig {
    private ClientConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<TemperatureDisplayUnit> TEMPERATURE_UNIT = BUILDER
            .comment("Unidade de temperatura exibida (o estado interno e sempre Kelvin).")
            .defineEnum("temperatureUnit", TemperatureDisplayUnit.CELSIUS);

    public static final ModConfigSpec.BooleanValue DETAILED_TOOLTIPS = BUILDER
            .comment("Mostra detalhes tecnicos extras nas dicas de itens e blocos.")
            .define("detailedTooltips", true);

    public static final ModConfigSpec.IntValue ANIMATION_DISTANCE = BUILDER
            .comment("Distancia maxima (blocos) para animar componentes moveis.")
            .defineInRange("animationDistanceBlocks",
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.def(),
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.min(),
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.max());

    public static final ModConfigSpec.DoubleValue HUD_OPACITY = BUILDER
            .comment("Opacidade dos paineis de HUD (0.1 a 1.0).")
            .defineInRange("hudOpacity",
                    ConfigLimits.HUD_OPACITY.def(),
                    ConfigLimits.HUD_OPACITY.min(),
                    ConfigLimits.HUD_OPACITY.max());

    public static final ModConfigSpec SPEC = BUILDER.build();
}
