package com.mechanica.exoarmor.equipment;

import com.mechanica.network.PacketGuard;
import com.mechanica.registry.Ids;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Teclas da exoarmadura: o cliente so pede, o servidor confere o peitoral vestido e muda. */
public final class ExoNetwork {
    private ExoNetwork() {}

    private static final String VERSION = "1";

    public enum Action { PROFILE, NIGHT_VISION, STORAGE }

    public record Command(Action action) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(Ids.id("exo_command"));
        public static final StreamCodec<ByteBuf, Command> CODEC = ByteBufCodecs.VAR_INT.map(i -> new Command(Action.values()[Math.floorMod(i, Action.values().length)]), c -> c.action.ordinal());

        @Override
        public Type<Command> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(Command.TYPE, Command.CODEC, ExoNetwork::receive);
    }

    private static void receive(Command c, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !PacketGuard.allowRequest(player)) {
            return;
        }
        if (c.action == Action.STORAGE) {
            ExoStorage.open(player);
            return;
        }
        ItemStack chest = ExoStacks.wornChest(player);
        if (chest.isEmpty()) {
            player.displayClientMessage(Component.translatable("exoarmor.mechanica.need_chest_any"), true);
            return;
        }
        ExoSettings s = ExoStacks.settings(chest);
        ExoSettings next = c.action == Action.PROFILE ? new ExoSettings(s.profile().next(), s.nightVision()) : new ExoSettings(s.profile(), !s.nightVision());
        chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), next);
        player.displayClientMessage(c.action == Action.PROFILE
                ? Component.translatable("exoarmor.mechanica.profile", Component.translatable("exoarmor.mechanica.profile." + next.profile().id()))
                : Component.translatable(next.nightVision() ? "exoarmor.mechanica.night_on" : "exoarmor.mechanica.night_off"), true);
    }
}
