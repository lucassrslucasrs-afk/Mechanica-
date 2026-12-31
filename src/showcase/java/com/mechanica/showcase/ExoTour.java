package com.mechanica.showcase;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Com [exo] na mensagem do envio: tres suportes de armadura com a exoarmadura (parada, andando e sem bracadeiras) e uma volta. */
final class ExoTour {
    private static final int FRAMES = 20;
    private final BiConsumer<Minecraft, String> camera;
    private int tick;
    private int frame;
    private int since;
    private BlockPos o;

    ExoTour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    boolean run(Minecraft game) {
        tick++;
        if (tick == 1) {
            o = game.player.blockPosition().offset(0, 0, 8);
            BlockPos at = o;
            game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), at));
            return true;
        }
        if (tick < 80) {
            return true;
        }
        Vec3 center = Vec3.atBottomCenterOf(o).add(0, 1.1, 0);
        if (frame < FRAMES) {
            if (since == 0) {
                double a = Math.PI + 2 * Math.PI * frame / FRAMES;
                Vec3 eye = center.add(Math.sin(a) * 4.2, 0.8, Math.cos(a) * 4.2);
                game.getSingleplayerServer().execute(() -> {
                    ServerPlayer p = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    p.connection.teleport(eye.x, eye.y - 1.62, eye.z, 0.0F, 0.0F);
                });
            }
            since++;
            if (since == 3) {
                game.player.lookAt(EntityAnchorArgument.Anchor.EYES, center);
            }
            if (since == 7) {
                camera.accept(game, String.format("exo_volta_%02d", frame));
                frame++;
                since = 0;
            }
            return true;
        }
        return false;
    }

    private static ItemStack chest(boolean arms) {
        ItemStack chest = new ItemStack(ExoItems.CHESTPLATE.get());
        if (arms) {
            ExoStacks.setArms(chest, ExoCondition.NEW);
        }
        return chest;
    }

    private static void build(ServerLevel level, BlockPos o) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setBlockAndUpdate(o.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        stand(level, o, 0.0, true, false);
        stand(level, o.offset(-2, 0, 1), 30.0, true, true);
        stand(level, o.offset(2, 0, 1), -30.0, false, false);
    }

    private static void stand(ServerLevel level, BlockPos at, double yaw, boolean arms, boolean walking) {
        ArmorStand s = EntityType.ARMOR_STAND.create(level);
        s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) yaw + 180.0F, 0.0F);
        s.setShowArms(true);
        s.setNoBasePlate(true);
        s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ExoItems.HELMET.get()));
        s.setItemSlot(EquipmentSlot.CHEST, chest(arms));
        s.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ExoItems.LEGGINGS.get()));
        s.setItemSlot(EquipmentSlot.FEET, new ItemStack(ExoItems.BOOTS.get()));
        if (walking) { // passo: perna e braco opostos para a frente, as hastes saem
            s.setRightLegPose(new Rotations(-35, 0, 0));
            s.setLeftLegPose(new Rotations(30, 0, 0));
            s.setRightArmPose(new Rotations(30, 0, 0));
            s.setLeftArmPose(new Rotations(-35, 0, 0));
        }
        level.addFreshEntity(s);
    }
}
