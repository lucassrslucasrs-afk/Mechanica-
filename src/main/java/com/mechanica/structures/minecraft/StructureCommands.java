package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.structures.assembly.AssemblyResult;
import com.mechanica.structures.selection.SelectionIssue;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /mechanica structure ...}: usar estruturas antes de existirem os itens proprios. Exige permissao de operador
 * (trapacas ligadas, num mundo local).
 */
final class StructureCommands {
    private static final double REACH = 32.0;
    private static final double RANGE = 128.0;
    private static final String KEY = "command.mechanica.structure.";

    private StructureCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mechanica").then(Commands.literal("structure").requires(s -> s.hasPermission(2))
                .then(Commands.literal("assemble")
                        .executes(c -> assemble(c, SelectionMode.FRAME))
                        .then(Commands.literal("connected").executes(c -> assemble(c, SelectionMode.CONNECTED))))
                .then(Commands.literal("disassemble").executes(StructureCommands::disassemble))
                .then(kits())
                .then(Commands.literal("list").executes(StructureCommands::list))
                .then(Commands.literal("push")
                        .then(Commands.argument("x", DoubleArgumentType.doubleArg(-100, 100))
                                .then(Commands.argument("y", DoubleArgumentType.doubleArg(-100, 100))
                                        .then(Commands.argument("z", DoubleArgumentType.doubleArg(-100, 100))
                                                .executes(StructureCommands::push)))))));
    }

    /** {@code kit airplane|airship|helicopter|ground}: pecas invisiveis para testar a pilotagem. */
    private static LiteralArgumentBuilder<CommandSourceStack> kits() {
        LiteralArgumentBuilder<CommandSourceStack> kit = Commands.literal("kit");
        for (VehicleKind kind : VehicleKind.values()) {
            if (kind != VehicleKind.INERT) {
                kit.then(Commands.literal(kind.name().toLowerCase(Locale.ROOT)).executes(c -> equip(c, kind)));
            }
        }
        return kit;
    }

    private static int equip(CommandContext<CommandSourceStack> c, VehicleKind kind) {
        StructureManager manager = StructureManager.get(c.getSource().getLevel());
        Optional<UUID> id = nearest(c, manager);
        if (id.isEmpty()) {
            return fail(c, Component.translatable(KEY + "none"));
        }
        return switch (manager.equip(id.get(), kind)) {
            case OK -> ok(c, Component.translatable(KEY + "equipped"));
            case NO_PILOT_SEAT -> fail(c, Component.translatable(KEY + "no_pilot_seat"));
            case TOO_HEAVY -> fail(c, Component.translatable(KEY + "kit_too_heavy"));
        };
    }

    private static int assemble(CommandContext<CommandSourceStack> c, SelectionMode mode) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return fail(c, Component.translatable(KEY + "no_target"));
        }
        AssemblyResult<BlockSnapshot> r = StructureManager.get(player.serverLevel()).assemble(SelectionRequest.of(
                LevelStructureView.toGridPos(((BlockHitResult) hit).getBlockPos()), mode, StructureLimits.of(MechanicaConfig.serverSettings())));
        for (SelectionIssue issue : r.selection().issues()) {
            Component text = Component.translatable(issue.kind().translationKey()).append(issue.count() > 1 ? " (" + issue.count() + ")" : "");
            if (issue.kind().blocking()) {
                c.getSource().sendFailure(text);
            } else {
                c.getSource().sendSuccess(() -> text, false);
            }
        }
        return switch (r.status()) {
            case ASSEMBLED -> ok(c, Component.translatable(KEY + "assembled", r.structure().parts().size(),
                    String.format(Locale.ROOT, "%.1f", r.structure().massKg() / 1000.0)));
            case INVALID -> 0;
            case PARTIAL -> fail(c, Component.translatable(KEY + "partial"));
            default -> fail(c, Component.translatable(KEY + "failed"));
        };
    }

    private static int disassemble(CommandContext<CommandSourceStack> c) {
        StructureManager manager = StructureManager.get(c.getSource().getLevel());
        Optional<UUID> id = nearest(c, manager);
        if (id.isEmpty()) {
            return fail(c, Component.translatable(KEY + "none"));
        }
        StructureManager.Disassembly d = manager.disassemble(id.get());
        if (d.result() == null) {
            return fail(c, Component.translatable(KEY + "tilted"));
        }
        return switch (d.result().status()) {
            case PLACED -> ok(c, Component.translatable(KEY + "placed"));
            case BLOCKED -> fail(c, Component.translatable(KEY + "blocked", d.result().positions().size()));
            case ROLLED_BACK -> fail(c, Component.translatable(KEY + "failed"));
            case PARTIAL -> fail(c, Component.translatable(KEY + "partial"));
        };
    }

    private static int push(CommandContext<CommandSourceStack> c) {
        StructureManager manager = StructureManager.get(c.getSource().getLevel());
        Optional<UUID> id = nearest(c, manager);
        if (id.isEmpty()) {
            return fail(c, Component.translatable(KEY + "none"));
        }
        manager.push(id.get(), DoubleArgumentType.getDouble(c, "x"), DoubleArgumentType.getDouble(c, "y"), DoubleArgumentType.getDouble(c, "z"));
        return ok(c, Component.translatable(KEY + "pushed"));
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        var records = StructureManager.get(c.getSource().getLevel()).records();
        if (records.isEmpty()) {
            return fail(c, Component.translatable(KEY + "none"));
        }
        records.forEach((id, r) -> {
            var p = r.state().position();
            ok(c, Component.translatable(KEY + "list", id.toString().substring(0, 8), r.structure().parts().size(),
                    String.format(Locale.ROOT, "%.0f %.0f %.0f", p.x, p.y, p.z)));
        });
        return records.size();
    }

    private static Optional<UUID> nearest(CommandContext<CommandSourceStack> c, StructureManager manager) {
        Vec3 p = c.getSource().getPosition();
        return manager.nearest(p.x, p.y, p.z, RANGE);
    }

    private static int ok(CommandContext<CommandSourceStack> c, Component text) {
        c.getSource().sendSuccess(() -> text, false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, Component text) {
        c.getSource().sendFailure(text);
        return 0;
    }
}
