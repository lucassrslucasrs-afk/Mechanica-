package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineState;
import com.mechanica.industrial.machine.MachineIssue;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Textos comuns das maquinas. */
final class MachineMessages {
    private MachineMessages() {}

    /** Estado e, se parada, o motivo. */
    static MutableComponent describe(MachineState state, MachineIssue issue) {
        MutableComponent text = Component.translatable("machine.mechanica.state." + state.name().toLowerCase(Locale.ROOT));
        return issue == null ? text : text.append(": ").append(Component.translatable(issue.kind().translationKey()));
    }
}
