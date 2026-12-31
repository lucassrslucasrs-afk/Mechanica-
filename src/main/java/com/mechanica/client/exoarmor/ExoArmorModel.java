package com.mechanica.client.exoarmor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Modelo da exoarmadura para um espaco de armadura. Cada espaco tem a sua copia e so mostra as proprias pecas; as hastes dos
 * pistoes e o amortecedor do calcanhar seguem o balanco dos bracos e das pernas do jogador.
 */
public final class ExoArmorModel extends HumanoidModel<LivingEntity> {
    /** Curso das hastes (pixels): o quanto saem com o membro todo para a frente ou para tras. */
    private static final float ROD_STROKE = 1.6F;
    private static final float HEEL_STROKE = 0.8F;

    private final EquipmentSlot slot;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private boolean arms;
    private java.util.Set<String> modules = java.util.Set.of();

    public ExoArmorModel(ModelPart root, EquipmentSlot slot) {
        super(root);
        this.slot = slot;
        collect(root);
        hat.visible = false;
    }

    private void collect(ModelPart root) {
        for (String bone : List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")) {
            ModelPart b = root.getChild(bone);
            List<List<String>> groups = new java.util.ArrayList<>(List.of(ExoArmorMesh.HEAD, ExoArmorMesh.CHEST, ExoArmorMesh.ARMS, ExoArmorMesh.LEGS, ExoArmorMesh.BOOTS));
            groups.addAll(ExoArmorMesh.MODULES.values());
            for (List<String> group : groups) {
                for (String name : group) {
                    if (b.hasChild(name)) {
                        parts.put(name, b.getChild(name));
                    }
                }
            }
        }
    }

    /** O peitoral mostra as bracadeiras so quando elas estao montadas nele. */
    public ExoArmorModel withArms(boolean mounted) {
        this.arms = mounted;
        return this;
    }

    /** Os modulos instalados que aparecem neste espaco ("peca:modulo"). */
    public ExoArmorModel withModules(java.util.Set<String> keys) {
        this.modules = keys;
        return this;
    }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int light, int overlay, int color) {
        show();
        move();
        super.renderToBuffer(poses, buffer, light, overlay, color);
    }

    private void show() {
        hat.visible = false;
        head.visible = slot == EquipmentSlot.HEAD;
        body.visible = slot == EquipmentSlot.CHEST;
        rightArm.visible = leftArm.visible = slot == EquipmentSlot.CHEST && arms;
        rightLeg.visible = leftLeg.visible = slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
        ExoArmorMesh.LEGS.forEach(n -> parts.get(n).visible = slot == EquipmentSlot.LEGS);
        ExoArmorMesh.BOOTS.forEach(n -> parts.get(n).visible = slot == EquipmentSlot.FEET);
        ExoArmorMesh.MODULES.forEach((key, names) -> names.forEach(n -> parts.get(n).visible = modules.contains(key)));
    }

    /** Hastes: saem conforme o membro balanca, para a frente ou para tras; o calcanhar encolhe quando o pe vai para tras. */
    private void move() {
        ExoArmorMesh.MOVING.forEach((name, by) -> {
            ModelPart p = parts.get(name);
            boolean left = name.endsWith("_l");
            float swing = switch (by) {
                case "arm" -> (left ? leftArm : rightArm).xRot;
                default -> (left ? leftLeg : rightLeg).xRot;
            };
            float rest = ExoArmorMesh.REST.get(name.substring(0, name.length() - 2));
            p.y = "heel".equals(by) ? rest + HEEL_STROKE * Math.max(0.0F, Mth.sin(swing)) : rest + ROD_STROKE * Math.abs(Mth.sin(swing));
        });
    }
}
