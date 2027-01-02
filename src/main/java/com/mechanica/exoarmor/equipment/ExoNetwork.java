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

    /**
     * O que o cliente pede. {@code arg}: perfil escolhido, alcance do ima, codigo do modulo a tirar, espaco do inventario a
     * instalar ou ticks de planar.
     */
    public enum Action { PROFILE, NIGHT_VISION, STORAGE, SET_PROFILE, THRUSTERS, REPAIR, MAGNET, REMOVE, INSTALL, DASH, HOVER }

    public record Command(Action action, int arg) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(Ids.id("exo_command"));
        public static final StreamCodec<ByteBuf, Command> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), Command::action,
                ByteBufCodecs.VAR_INT, Command::arg, Command::new);

        public Command(Action action) {
            this(action, 0);
        }

        @Override
        public Type<Command> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(Command.TYPE, Command.CODEC, ExoNetwork::receive);
    }

    private static void receive(Command c, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        boolean fast = c.action == Action.HOVER || c.action == Action.DASH;
        if (fast ? !PacketGuard.allowKeys(player) : !PacketGuard.allowRequest(player)) {
            return;
        }
        switch (c.action) {
            case STORAGE -> {
                if (!com.mechanica.backpack.minecraft.BackpackEquipment.open(player)) { // a mochila montada vem primeiro
                    ExoStorage.open(player);
                }
                return;
            }
            case DASH -> {
                ExoEvents.dash(player);
                return;
            }
            case HOVER -> {
                ExoEvents.hover(player, c.arg);
                return;
            }
            case REMOVE -> {
                ExoInstall.remove(player, c.arg);
                return;
            }
            case INSTALL -> {
                ExoInstall.installFromSlot(player, c.arg);
                return;
            }
            default -> {
            }
        }
        ItemStack chest = ExoStacks.wornChest(player);
        if (chest.isEmpty()) {
            player.displayClientMessage(Component.translatable("exoarmor.mechanica.need_chest_any"), true);
            return;
        }
        ExoSettings s = ExoStacks.settings(chest);
        ExoSettings next = switch (c.action) {
            case PROFILE -> s.withProfile(s.profile().next());
            case SET_PROFILE -> s.withProfile(com.mechanica.exoarmor.energy.ExoProfile.values()[Math.floorMod(c.arg, com.mechanica.exoarmor.energy.ExoProfile.values().length)]);
            case NIGHT_VISION -> s.withNightVision(!s.nightVision());
            case THRUSTERS -> s.withThrusters(!s.thrusters());
            case REPAIR -> s.withRepair(!s.repair());
            case MAGNET -> s.withMagnet(c.arg);
            default -> s;
        };
        chest.set(com.mechanica.registry.ModDataComponents.EXO_SETTINGS.get(), next);
        if (c.action == Action.PROFILE || c.action == Action.NIGHT_VISION) {
            player.displayClientMessage(c.action == Action.PROFILE
                    ? Component.translatable("exoarmor.mechanica.profile", Component.translatable("exoarmor.mechanica.profile." + next.profile().id()))
                    : Component.translatable(next.nightVision() ? "exoarmor.mechanica.night_on" : "exoarmor.mechanica.night_off"), true);
        }
    }
}
