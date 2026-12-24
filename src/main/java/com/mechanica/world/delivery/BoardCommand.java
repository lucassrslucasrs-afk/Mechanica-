package com.mechanica.world.delivery;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;

/** {@code /mechanica board <posicao>}: que vilas e que jazida um quadro de contratos conhece. So para administradores. */
final class BoardCommand {
    private static final String POS = "pos";
    private static final int PERMISSION = 2;

    private BoardCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mechanica").then(Commands.literal("board").requires(s -> s.hasPermission(PERMISSION))
                .then(Commands.argument(POS, BlockPosArgument.blockPos()).executes(BoardCommand::show))));
    }

    private static int show(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (!(c.getSource().getLevel().getBlockEntity(BlockPosArgument.getLoadedBlockPos(c, POS)) instanceof ContractBoardBlockEntity board)) {
            c.getSource().sendFailure(Component.translatable("command.mechanica.board.none"));
            return 0;
        }
        Component text = board.report(c.getSource().getLevel());
        c.getSource().sendSuccess(() -> text, false);
        return 1;
    }
}
