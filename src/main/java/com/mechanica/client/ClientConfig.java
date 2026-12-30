package com.mechanica.client;

import com.mechanica.config.ConfigLimits;
import com.mechanica.physics.units.TemperatureDisplayUnit;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Configuracoes de cliente (mechanica-client.toml): apenas visualizacao; nunca afetam a simulacao. */
public final class ClientConfig {
    private ClientConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<TemperatureDisplayUnit> TEMPERATURE_UNIT = BUILDER
            .comment("Unidade de temperatura na tela do painel de monitoramento. As mensagens dos blocos e os programas usam sempre Celsius.")
            .defineEnum("temperatureUnit", TemperatureDisplayUnit.CELSIUS);

    public static final ModConfigSpec.BooleanValue DETAILED_TOOLTIPS = BUILDER
            .comment("Mostra nas dicas para que serve cada peca, alem do tipo dela.")
            .define("detailedTooltips", true);

    public static final ModConfigSpec.IntValue ANIMATION_DISTANCE = BUILDER
            .comment("Distancia maxima (blocos) para desenhar as esteiras andando e os itens nelas. As outras maquinas nao mudam.")
            .defineInRange("animationDistanceBlocks",
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.def(),
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.min(),
                    ConfigLimits.ANIMATION_DISTANCE_BLOCKS.max());

    public static final ModConfigSpec.DoubleValue HUD_OPACITY = BUILDER
            .comment("Opacidade do fundo do painel de voo (0.1 a 1.0).")
            .defineInRange("hudOpacity",
                    ConfigLimits.HUD_OPACITY.def(),
                    ConfigLimits.HUD_OPACITY.min(),
                    ConfigLimits.HUD_OPACITY.max());

    public static final ModConfigSpec.DoubleValue MACHINE_VOLUME = BUILDER
            .comment("Volume do barulho continuo das maquinas e dos veiculos (0 = desligado). O controle de blocos do jogo tambem vale.")
            .defineInRange("machineVolume",
                    ConfigLimits.MACHINE_VOLUME.def(),
                    ConfigLimits.MACHINE_VOLUME.min(),
                    ConfigLimits.MACHINE_VOLUME.max());

    public static final ModConfigSpec.BooleanValue MACHINE_PARTICLES = BUILDER
            .comment("Fumaca, vapor, faiscas e poeira das maquinas e dos veiculos.")
            .define("machineParticles", true);

    public static final ModConfigSpec.BooleanValue HUD_FULL = BUILDER
            .comment("Mostra sempre o painel completo do veiculo, sem precisar segurar Tab.")
            .define("hudFull", false);

    public static final ModConfigSpec.BooleanValue HUD_SPEED = BUILDER
            .comment("Painel do veiculo: velocidade e marcha.")
            .define("hudSpeed", true);

    public static final ModConfigSpec.BooleanValue HUD_HEADING = BUILDER
            .comment("Painel do veiculo: rumo e bussola.")
            .define("hudHeading", true);

    public static final ModConfigSpec.BooleanValue HUD_ALTITUDE = BUILDER
            .comment("Painel do veiculo: altura, altitude, subida e profundidade.")
            .define("hudAltitude", true);

    public static final ModConfigSpec.BooleanValue HUD_ATTITUDE = BUILDER
            .comment("Painel do veiculo: inclinacao (horizonte artificial).")
            .define("hudAttitude", true);

    public static final ModConfigSpec.BooleanValue HUD_THROTTLE = BUILDER
            .comment("Painel do veiculo: acelerador e potencia.")
            .define("hudThrottle", true);

    public static final ModConfigSpec.BooleanValue HUD_FUEL = BUILDER
            .comment("Painel do veiculo: combustivel, bateria e o tempo que resta (consumo).")
            .define("hudFuel", true);

    public static final ModConfigSpec.BooleanValue HUD_ENGINE = BUILDER
            .comment("Painel do veiculo: giro, temperatura e estado do motor.")
            .define("hudEngine", true);

    public static final ModConfigSpec.BooleanValue HUD_STRUCTURE = BUILDER
            .comment("Painel do veiculo: esforco na asa e no chassi, molas, pneus, freios e oleo.")
            .define("hudStructure", true);

    public static final ModConfigSpec.BooleanValue HUD_JOINTS = BUILDER
            .comment("Painel do veiculo: juntas e bracos.")
            .define("hudJoints", true);

    public static final ModConfigSpec.BooleanValue HUD_ALERTS = BUILDER
            .comment("Painel do veiculo: cartoes vermelhos de aviso.")
            .define("hudAlerts", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
