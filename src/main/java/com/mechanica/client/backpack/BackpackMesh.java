package com.mechanica.client.backpack;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Malha da Mochila Mecanica nas costas (pixels do corpo do jogador, costas em +z). Gerada por tools/art/backpack_model.py
 * junto com a textura: nao editar a mao.
 */
public final class BackpackMesh {
    private BackpackMesh() {}

    /** Pecas por grupo: o grupo aparece quando o que ele representa esta instalado. */
    public static final Map<String, List<String>> GROUPS = Map.ofEntries(
            Map.entry("base", List.of("pack_body", "pack_lid", "pack_strap_r", "pack_strap_l", "pack_side_r", "pack_side_l", "pack_frame")),
            Map.entry("panel", List.of("pack_panel")),
            Map.entry("battery", List.of("pack_battery")),
            Map.entry("battery_led", List.of("pack_led")),
            Map.entry("extra", List.of("pack_extra")),
            Map.entry("aux", List.of("pack_aux")),
            Map.entry("magnet", List.of("coil_base")),
            Map.entry("magnet_spin", List.of("coil")),
            Map.entry("lantern", List.of("lamp")),
            Map.entry("lantern_glow", List.of("lamp_lens")),
            Map.entry("steam", List.of("steam_boiler", "steam_pipe_r", "steam_pipe_l", "steam_gauge")),
            Map.entry("steam_nozzle_r", List.of("steam_exhaust_r")),
            Map.entry("steam_nozzle_l", List.of("steam_exhaust_l")),
            Map.entry("steam_valve", List.of("steam_valve")),
            Map.entry("electric", List.of("fan_duct_r", "fan_duct_l", "fan_cable")),
            Map.entry("electric_fan_r", List.of("fan_rotor_r")),
            Map.entry("electric_fan_l", List.of("fan_rotor_l")),
            Map.entry("fuel", List.of("jet_body", "jet_intake")),
            Map.entry("fuel_nozzle", List.of("jet_nozzle")),
            Map.entry("fuel_flame", List.of("jet_flame")),
            Map.entry("hybrid", List.of("hy_jet", "hy_duct")),
            Map.entry("hybrid_nozzle", List.of("hy_nozzle")),
            Map.entry("hybrid_flame", List.of("hy_flame")),
            Map.entry("hybrid_fan", List.of("hy_rotor")));

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("pack_body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.00F, 0.50F, 5.20F, 8.00F, 10.00F, 4.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_lid", CubeListBuilder.create().texOffs(24, 0).addBox(-4.50F, -0.50F, 5.00F, 9.00F, 2.00F, 5.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_strap_r", CubeListBuilder.create().texOffs(52, 0).addBox(-3.50F, -0.70F, -2.60F, 1.00F, 1.00F, 8.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_strap_l", CubeListBuilder.create().texOffs(70, 0).addBox(2.50F, -0.70F, -2.60F, 1.00F, 1.00F, 8.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_side_r", CubeListBuilder.create().texOffs(88, 0).addBox(-5.00F, 4.00F, 5.60F, 1.00F, 5.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_side_l", CubeListBuilder.create().texOffs(96, 0).addBox(4.00F, 4.00F, 5.60F, 1.00F, 5.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_frame", CubeListBuilder.create().texOffs(104, 0).addBox(-3.00F, 10.50F, 5.60F, 6.00F, 1.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_panel", CubeListBuilder.create().texOffs(122, 0).addBox(4.00F, 1.50F, 6.00F, 1.00F, 2.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_battery", CubeListBuilder.create().texOffs(0, 14).addBox(-3.00F, 11.50F, 5.80F, 6.00F, 2.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_led", CubeListBuilder.create().texOffs(18, 14).addBox(2.00F, 12.00F, 8.80F, 1.00F, 1.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_extra", CubeListBuilder.create().texOffs(22, 14).addBox(-6.00F, 4.50F, 5.90F, 1.00F, 4.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("pack_aux", CubeListBuilder.create().texOffs(28, 14).addBox(5.00F, 4.50F, 5.90F, 1.00F, 4.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("coil_base", CubeListBuilder.create().texOffs(34, 14).addBox(-2.00F, -1.50F, 6.20F, 4.00F, 1.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("coil", CubeListBuilder.create().texOffs(48, 14).addBox(-1.50F, -1.50F, -1.50F, 3.00F, 2.00F, 3.00F), PartPose.offset(0.00F, -2.50F, 7.70F));
        root.addOrReplaceChild("lamp", CubeListBuilder.create().texOffs(60, 14).addBox(2.50F, -2.60F, -1.50F, 2.00F, 2.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("lamp_lens", CubeListBuilder.create().texOffs(70, 14).addBox(2.75F, -2.35F, -1.80F, 1.00F, 1.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("steam_boiler", CubeListBuilder.create().texOffs(74, 14).addBox(-2.50F, 2.00F, 9.20F, 5.00F, 7.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("steam_pipe_r", CubeListBuilder.create().texOffs(90, 14).addBox(-3.80F, 1.00F, 9.40F, 1.00F, 9.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("steam_pipe_l", CubeListBuilder.create().texOffs(94, 14).addBox(2.80F, 1.00F, 9.40F, 1.00F, 9.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("steam_gauge", CubeListBuilder.create().texOffs(98, 14).addBox(-1.00F, 0.60F, 12.20F, 2.00F, 1.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("steam_exhaust_r", CubeListBuilder.create().texOffs(104, 14).addBox(-1.00F, 0.00F, -1.00F, 2.00F, 3.00F, 2.00F), PartPose.offset(-3.00F, 10.00F, 10.20F));
        root.addOrReplaceChild("steam_exhaust_l", CubeListBuilder.create().texOffs(112, 14).addBox(-1.00F, 0.00F, -1.00F, 2.00F, 3.00F, 2.00F), PartPose.offset(3.00F, 10.00F, 10.20F));
        root.addOrReplaceChild("steam_valve", CubeListBuilder.create().texOffs(120, 14).addBox(-1.00F, -1.00F, 0.00F, 2.00F, 2.00F, 1.00F), PartPose.offset(0.00F, 5.50F, 12.20F));
        root.addOrReplaceChild("fan_duct_r", CubeListBuilder.create().texOffs(0, 24).addBox(-4.50F, 5.00F, 9.20F, 4.00F, 5.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("fan_duct_l", CubeListBuilder.create().texOffs(12, 24).addBox(0.50F, 5.00F, 9.20F, 4.00F, 5.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("fan_rotor_r", CubeListBuilder.create().texOffs(24, 24).addBox(-1.50F, -1.50F, 0.00F, 3.00F, 3.00F, 1.00F), PartPose.offset(-2.50F, 7.50F, 11.20F));
        root.addOrReplaceChild("fan_rotor_l", CubeListBuilder.create().texOffs(32, 24).addBox(-1.50F, -1.50F, 0.00F, 3.00F, 3.00F, 1.00F), PartPose.offset(2.50F, 7.50F, 11.20F));
        root.addOrReplaceChild("fan_cable", CubeListBuilder.create().texOffs(40, 24).addBox(-1.00F, 1.00F, 9.20F, 2.00F, 4.00F, 1.00F), PartPose.ZERO);
        root.addOrReplaceChild("jet_body", CubeListBuilder.create().texOffs(46, 24).addBox(-2.00F, 1.00F, 9.20F, 4.00F, 8.00F, 4.00F), PartPose.ZERO);
        root.addOrReplaceChild("jet_intake", CubeListBuilder.create().texOffs(62, 24).addBox(-2.50F, -0.50F, 9.00F, 5.00F, 2.00F, 5.00F), PartPose.ZERO);
        root.addOrReplaceChild("jet_nozzle", CubeListBuilder.create().texOffs(82, 24).addBox(-1.50F, 0.00F, -1.50F, 3.00F, 3.00F, 3.00F), PartPose.offset(0.00F, 9.00F, 11.20F));
        root.addOrReplaceChild("jet_flame", CubeListBuilder.create().texOffs(94, 24).addBox(-1.00F, 3.00F, -1.00F, 2.00F, 2.00F, 2.00F), PartPose.offset(0.00F, 9.00F, 11.20F));
        root.addOrReplaceChild("hy_jet", CubeListBuilder.create().texOffs(102, 24).addBox(-4.20F, 1.00F, 9.20F, 3.00F, 8.00F, 3.00F), PartPose.ZERO);
        root.addOrReplaceChild("hy_nozzle", CubeListBuilder.create().texOffs(114, 24).addBox(-1.00F, 0.00F, -1.00F, 2.00F, 3.00F, 2.00F), PartPose.offset(-2.70F, 9.00F, 10.70F));
        root.addOrReplaceChild("hy_flame", CubeListBuilder.create().texOffs(122, 24).addBox(-0.50F, 3.00F, -0.50F, 1.00F, 2.00F, 1.00F), PartPose.offset(-2.70F, 9.00F, 10.70F));
        root.addOrReplaceChild("hy_duct", CubeListBuilder.create().texOffs(0, 36).addBox(0.00F, 4.00F, 9.20F, 4.00F, 5.00F, 2.00F), PartPose.ZERO);
        root.addOrReplaceChild("hy_rotor", CubeListBuilder.create().texOffs(12, 36).addBox(-1.50F, -1.50F, 0.00F, 3.00F, 3.00F, 1.00F), PartPose.offset(2.00F, 6.50F, 11.20F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
