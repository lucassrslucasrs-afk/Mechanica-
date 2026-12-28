package com.mechanica.client.render;

import com.mechanica.structures.minecraft.TrackBlock;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.TrackRole;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

/**
 * Desenha uma roda de esteira e o pedaco da esteira que passa por ela, elo por elo. A volta e a mesma para a fila toda: quem esta no meio
 * desenha o trecho reto de baixo e o de cima, e quem esta na ponta, a curva. Cada elo anda um passo e vira o seguinte, entao os
 * trechos se emendam sem que um bloco saiba do outro. Tudo em pixels do modelo, com a roda virada para o norte.
 */
public final class TrackDrawer {
    /** Distancia entre os elos: cabem quatro num bloco. */
    private static final double PITCH = 4.0;
    private static final double CENTER = 8.0;
    /** Alto da volta. */
    private static final double TOP = 15.0;
    private static final double AXLE = 7.0;
    private static final double BLOCK = 16.0;
    /** Espessura do elo. */
    private static final double THICK = 1.6;
    /** Raio com que as rodas foram desenhadas, com o meio no centro do bloco. */
    private static final double DRAWN = 7.0;
    private static final double SMALL = 3.0;
    private static final float PIXEL = 1.0F / 16.0F;

    /** Quanto a suspensao desceu aqui e nas rodas vizinhas (blocos): o trecho de baixo vai de uma a outra em linha reta. */
    public record Drop(double here, double left, double right) {
        static final Drop NONE = new Drop(0.0, 0.0, 0.0);

        /** @param x de 0 a 16 */
        double at(double x) {
            double side = x < CENTER ? left() : right();
            return BLOCK * (here + (side - here) * Math.abs(x - CENTER) / BLOCK);
        }
    }

    /** Desenha um modelo onde a pose estiver. */
    interface Pen extends Consumer<String> {}

    private TrackDrawer() {}

    static String wheel(TrackRole role) {
        return role == TrackRole.SPRUNG_ROLLER ? "track_roller_wheel" : role.id() + "_wheel";
    }

    static String link(Tire belt) {
        return "link_" + belt.id();
    }

    static List<String> models() {
        List<String> out = new ArrayList<>(List.of("track_spring", "track_arm"));
        for (TrackRole role : TrackRole.values()) {
            if (role != TrackRole.SPRUNG_ROLLER) {
                out.add(wheel(role));
            }
        }
        Tire.TRACKS.forEach(t -> out.add(link(t)));
        return out;
    }

    /** @param rolled giro da roda (rad), ja no sentido do eixo sul do modelo */
    static void draw(BlockState state, double rolled, Drop drop, PoseStack poses, Pen pen) {
        TrackRole role = ((TrackBlock) state.getBlock()).role();
        Tire belt = TrackBlock.belt(state);
        double reach = BLOCK * (belt == null ? 0.5 : belt.radius());
        double bottom = AXLE - reach;
        double radius = 0.5 * (TOP - bottom);
        double middle = 0.5 * (TOP + bottom);
        double travel = rolled * reach; // pixels de esteira
        double sag = BLOCK * drop.here();
        if (role.end()) {
            wheel(role, radius - THICK, middle - 0.5 * sag, travel, poses, pen);
        } else {
            double low = role == TrackRole.CARRIER ? SMALL + 1.0 : Math.min(DRAWN, radius - 2.0);
            double y = bottom + THICK + low;
            wheel(role, low, y - sag, travel, poses, pen);
            if (role == TrackRole.CARRIER) {
                wheel(role, SMALL, TOP - THICK - SMALL, travel, poses, pen);
            }
            arm(y - sag, role == TrackRole.SPRUNG_ROLLER, poses, pen);
        }
        if (belt == null) {
            return;
        }
        String link = link(belt);
        double phase = travel / PITCH - Math.floor(travel / PITCH);
        boolean left = state.getValue(TrackBlock.LEFT); // oeste no modelo: quem olha para o norte
        boolean right = state.getValue(TrackBlock.RIGHT);
        // o trecho de baixo anda para o leste e o de cima volta
        for (int i = left ? 0 : 2; i < (right ? 4 : 2); i++) {
            double x = PITCH * (i + phase);
            double y = bottom - drop.at(x);
            double slope = Math.atan2(drop.at(Math.max(0.0, x - 1.0)) - drop.at(Math.min(BLOCK, x + 1.0)), 2.0);
            link(link, x, y, slope, poses, pen);
        }
        for (int i = right ? 0 : 2; i < (left ? 4 : 2); i++) {
            link(link, BLOCK - PITCH * (i + phase), TOP, Math.PI, poses, pen);
        }
        int bend = (int) Math.round(Math.PI * radius / PITCH);
        for (int i = 0; i < bend; i++) {
            double turn = Math.PI * (i + phase) / bend;
            if (!right) {
                link(link, CENTER + radius * Math.sin(turn), middle - radius * Math.cos(turn) - 0.5 * sag * (1.0 + Math.cos(turn)), turn, poses, pen);
            }
            if (!left) {
                link(link, CENTER - radius * Math.sin(turn), middle + radius * Math.cos(turn) - 0.5 * sag * (1.0 - Math.cos(turn)), Math.PI + turn, poses, pen);
            }
        }
    }

    private static void wheel(TrackRole role, double radius, double y, double travel, PoseStack poses, Pen pen) {
        poses.pushPose();
        poses.translate(0.5F, (float) y * PIXEL, 0.5F);
        poses.mulPose(new Quaternionf().rotationZ((float) (travel / radius % (2.0 * Math.PI))));
        float scale = (float) (radius / DRAWN);
        poses.scale(scale, scale, 1.0F);
        poses.translate(-0.5F, -0.5F, -0.5F);
        pen.accept(wheel(role));
        poses.popPose();
    }

    /** Braco da roda ao suporte no alto do bloco, esticado entre os dois. */
    private static void arm(double axle, boolean sprung, PoseStack poses, Pen pen) {
        poses.pushPose();
        poses.translate(0.0F, PIXEL * (float) BLOCK, 0.0F);
        poses.scale(1.0F, (float) Math.max(0.2, (BLOCK - axle) / CENTER), 1.0F);
        poses.translate(0.0F, -PIXEL * (float) BLOCK, 0.0F);
        pen.accept(sprung ? "track_spring" : "track_arm"); // desenhados do meio do bloco ate o alto
        poses.popPose();
    }

    /** O elo foi desenhado deitado, com a garra para baixo e a face de fora no centro do bloco. */
    private static void link(String model, double x, double y, double turn, PoseStack poses, Pen pen) {
        poses.pushPose();
        poses.translate((float) x * PIXEL, (float) y * PIXEL, 0.5F);
        poses.mulPose(new Quaternionf().rotationZ((float) turn));
        poses.translate(-0.5F, -0.5F, -0.5F);
        pen.accept(model);
        poses.popPose();
    }
}
