package com.mechanica.client.structure;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.StructureNetwork;
import com.mechanica.structures.vehicle.Ray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;

/** Mao vazia num corpo solto: segurar o botao de usar pega e puxa; o de atacar da um empurrao. */
public final class HandInput {
    private static final double REACH = 4.5;

    private static boolean holding;

    private HandInput() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(HandInput::onTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HandInput::onUse); // assentos e nucleos primeiro
    }

    /** Verdadeiro enquanto o botao segura um corpo. */
    static boolean holding() {
        return holding;
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (holding && (game.player == null || !game.options.keyUse.isDown() || game.screen != null)) {
            holding = false;
            if (game.player != null) {
                PacketDistributor.sendToServer(new StructureNetwork.HandPayload(0, StructureNetwork.HandAction.RELEASE));
            }
        }
    }

    private static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null) {
            return;
        }
        if (holding && event.isUseItem()) { // o jogo repete o clique enquanto o botao esta apertado
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || event.isPickBlock() || player.isPassenger() || player.isSpectator() || !player.getMainHandItem().isEmpty()) {
            return;
        }
        StructureEntity aimed = aimed(game, player);
        if (aimed == null) {
            return;
        }
        PacketDistributor.sendToServer(new StructureNetwork.HandPayload(aimed.getId(), event.isUseItem() ? StructureNetwork.HandAction.GRAB : StructureNetwork.HandAction.SHOVE));
        holding = event.isUseItem();
        event.setSwingHand(true);
        event.setCanceled(true);
    }

    /** O corpo solto na mira, se nada do mundo esta na frente. */
    private static StructureEntity aimed(Minecraft game, LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = REACH;
        if (game.hitResult != null && game.hitResult.getType() != HitResult.Type.MISS) {
            reach = Math.min(reach, game.hitResult.getLocation().distanceTo(eye));
        }
        StructureEntity best = null;
        for (var entity : game.level.entitiesForRendering()) {
            if (entity instanceof StructureEntity structure && structure.replica() != null && !structure.held()) {
                Ray.Hit hit = Ray.pick(structure.visibleBlocks().stream().map(StructureEntity.VisibleBlock::pos).toList(), structure.replica().current(),
                        new Vector3d(eye.x, eye.y, eye.z), new Vector3d(look.x, look.y, look.z), reach);
                if (hit != null) {
                    best = structure;
                    reach = hit.distance();
                }
            }
        }
        return best;
    }
}
