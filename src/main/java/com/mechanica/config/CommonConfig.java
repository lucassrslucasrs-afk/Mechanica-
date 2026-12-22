package com.mechanica.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Configuracoes comuns (arquivo mechanica-common.toml). */
public final class CommonConfig {
    private CommonConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Ativa logs detalhados de diagnostico do Mechanica.")
            .define("debugLogging", false);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
