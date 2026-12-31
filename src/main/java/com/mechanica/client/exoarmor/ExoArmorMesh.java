package com.mechanica.client.exoarmor;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Pecas do modelo 3D da exoarmadura MK-I, presas aos ossos do jogador.
 *
 * <p>ARQUIVO GERADO por tools/art/exoarmor.py junto com a textura: mude la, nao aqui.
 */
public final class ExoArmorMesh {
    private ExoArmorMesh() {}

    public static final List<String> HEAD = List.of("helm_shell", "helm_visor", "helm_jaw", "helm_crest", "helm_ear_r", "helm_ear_l");
    public static final List<String> CHEST = List.of("chest_plate", "chest_ring", "chest_core", "chest_back", "chest_spine", "chest_collar", "chest_belt");
    public static final List<String> ARMS = List.of("arm_pauldron_r", "arm_pauldron_l", "arm_motor_r", "arm_motor_l", "arm_cyl_r", "arm_cyl_l", "arm_rod_r", "arm_rod_l", "arm_brace_r", "arm_brace_l", "arm_cuff_r", "arm_cuff_l");
    public static final List<String> LEGS = List.of("leg_thigh_r", "leg_thigh_l", "leg_hip_r", "leg_hip_l", "leg_cyl_r", "leg_cyl_l", "leg_rod_r", "leg_rod_l", "leg_knee_r", "leg_knee_l", "leg_shin_r", "leg_shin_l");
    public static final List<String> BOOTS = List.of("boot_shell_r", "boot_shell_l", "boot_toe_r", "boot_toe_l", "boot_sole_r", "boot_sole_l", "boot_heel_r", "boot_heel_l", "boot_ankle_r", "boot_ankle_l");
    /** Pecas dos modulos, por "peca:modulo": so aparecem com o modulo instalado. */
    public static final Map<String, List<String>> MODULES = Map.ofEntries(
            Map.entry("chest:aux_battery", List.of("m_pack")),
            Map.entry("legs:aux_battery", List.of("m_lpack_r", "m_lpack_l")),
            Map.entry("chest:thruster", List.of("m_jet_r", "m_jet_l")),
            Map.entry("boots:thruster", List.of("m_bjet_r", "m_bjet_l")),
            Map.entry("chest:cooler", List.of("m_fins")),
            Map.entry("legs:cooler", List.of("m_lfins_r", "m_lfins_l")),
            Map.entry("head:adv_sensor", List.of("m_antenna")),
            Map.entry("chest:magnet", List.of("m_coil")),
            Map.entry("arms:magnet", List.of("m_acoil_r", "m_acoil_l")),
            Map.entry("chest:plating", List.of("m_plate")),
            Map.entry("head:plating", List.of("m_hplate")),
            Map.entry("legs:plating", List.of("m_lplate_r", "m_lplate_l")),
            Map.entry("boots:plating", List.of("m_bplate_r", "m_bplate_l")),
            Map.entry("arms:plating", List.of("m_aplate_r", "m_aplate_l")),
            Map.entry("chest:storage", List.of("m_pouch")),
            Map.entry("legs:storage", List.of("m_lpouch_r", "m_lpouch_l")),
            Map.entry("chest:auto_repair", List.of("m_welder")),
            Map.entry("legs:stabilizer", List.of("m_gyro_r", "m_gyro_l")),
            Map.entry("boots:stabilizer", List.of("m_bgyro_r", "m_bgyro_l")),
            Map.entry("legs:mech_amplifier", List.of("m_lgear_r", "m_lgear_l")),
            Map.entry("arms:mech_amplifier", List.of("m_agear_r", "m_agear_l")),
            Map.entry("boots:mech_amplifier", List.of("m_bgear_r", "m_bgear_l")),
            Map.entry("gen:2:chest", List.of("g2_cable_r", "g2_cable_l")),
            Map.entry("gen:2:arms", List.of("g2_acable_r", "g2_acable_l")),
            Map.entry("gen:2:legs", List.of("g2_lcable_r", "g2_lcable_l")),
            Map.entry("gen:2:head", List.of("g2_hcable")),
            Map.entry("gen:3:head", List.of("g3_fin_r", "g3_fin_l")),
            Map.entry("gen:3:arms", List.of("g3_crest_r", "g3_crest_l")),
            Map.entry("gen:3:legs", List.of("g3_guard_r", "g3_guard_l")),
            Map.entry("gen:3:chest", List.of("g3_collar")),
            Map.entry("gen:3:boots", List.of("g3_spur_r", "g3_spur_l")),
            Map.entry("gen:4:head", List.of("g4_crest")),
            Map.entry("gen:4:chest", List.of("g4_line", "g4_spine")),
            Map.entry("gen:4:arms", List.of("g4_astrip_r", "g4_astrip_l")),
            Map.entry("gen:4:legs", List.of("g4_lstrip_r", "g4_lstrip_l")),
            Map.entry("gen:4:boots", List.of("g4_bstrip_r", "g4_bstrip_l")));
    /** Hastes que se movem e o que as move (arm, leg, heel). */
    public static final Map<String, String> MOVING = Map.of("arm_rod_r", "arm", "arm_rod_l", "arm", "leg_rod_r", "leg", "leg_rod_l", "leg", "boot_heel_r", "heel", "boot_heel_l", "heel");
    /** Altura de repouso de cada haste. */
    public static final Map<String, Float> REST = Map.of("arm_rod", 5.50F, "leg_rod", 6.00F, "boot_heel", 7.50F);

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rarm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition larm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition rleg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition lleg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        head.addOrReplaceChild("helm_shell", CubeListBuilder.create().texOffs(0, 0).addBox(-4.00F, -8.00F, -4.00F, 8.00F, 8.00F, 8.00F, new CubeDeformation(1.00F)), PartPose.ZERO);
        head.addOrReplaceChild("helm_visor", CubeListBuilder.create().texOffs(32, 0).addBox(-3.00F, -6.00F, -5.60F, 6.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("helm_jaw", CubeListBuilder.create().texOffs(46, 0).addBox(-4.00F, -2.00F, -5.40F, 8.00F, 2.00F, 2.00F, new CubeDeformation(0.20F)), PartPose.ZERO);
        head.addOrReplaceChild("helm_crest", CubeListBuilder.create().texOffs(66, 0).addBox(-1.00F, -10.20F, -4.00F, 2.00F, 2.00F, 7.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("helm_ear_r", CubeListBuilder.create().texOffs(84, 0).addBox(-5.90F, -6.00F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("helm_ear_l", CubeListBuilder.create().texOffs(84, 0).mirror().addBox(4.90F, -6.00F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_plate", CubeListBuilder.create().texOffs(92, 0).addBox(-4.00F, 0.00F, -2.00F, 8.00F, 12.00F, 4.00F, new CubeDeformation(1.01F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_ring", CubeListBuilder.create().texOffs(116, 0).addBox(-2.50F, 1.50F, -3.40F, 5.00F, 5.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_core", CubeListBuilder.create().texOffs(0, 16).addBox(-1.50F, 2.50F, -3.90F, 3.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_back", CubeListBuilder.create().texOffs(8, 16).addBox(-3.50F, 1.00F, 3.10F, 7.00F, 8.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_spine", CubeListBuilder.create().texOffs(26, 16).addBox(-1.00F, 9.00F, 3.10F, 2.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_collar", CubeListBuilder.create().texOffs(32, 16).addBox(-5.00F, -0.80F, -3.10F, 10.00F, 2.00F, 6.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("chest_belt", CubeListBuilder.create().texOffs(64, 16).addBox(-4.50F, 10.00F, -3.20F, 9.00F, 2.00F, 6.00F, new CubeDeformation(0.10F)), PartPose.ZERO);
        rarm.addOrReplaceChild("arm_pauldron_r", CubeListBuilder.create().texOffs(94, 16).addBox(-4.00F, -3.20F, -3.00F, 5.00F, 4.00F, 6.00F, new CubeDeformation(0.20F)), PartPose.ZERO);
        larm.addOrReplaceChild("arm_pauldron_l", CubeListBuilder.create().texOffs(94, 16).mirror().addBox(-1.00F, -3.20F, -3.00F, 5.00F, 4.00F, 6.00F, new CubeDeformation(0.20F)), PartPose.ZERO);
        rarm.addOrReplaceChild("arm_motor_r", CubeListBuilder.create().texOffs(116, 16).addBox(-4.90F, -1.50F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("arm_motor_l", CubeListBuilder.create().texOffs(116, 16).mirror().addBox(3.90F, -1.50F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("arm_cyl_r", CubeListBuilder.create().texOffs(124, 16).addBox(-4.60F, 1.50F, -0.50F, 1.00F, 5.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("arm_cyl_l", CubeListBuilder.create().texOffs(124, 16).mirror().addBox(3.60F, 1.50F, -0.50F, 1.00F, 5.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("arm_rod_r", CubeListBuilder.create().texOffs(0, 26).addBox(-4.50F, 0.00F, -0.40F, 1.00F, 3.00F, 1.00F, new CubeDeformation(-0.10F)), PartPose.offset(0.0F, 5.50F, 0.0F));
        larm.addOrReplaceChild("arm_rod_l", CubeListBuilder.create().texOffs(0, 26).mirror().addBox(3.50F, 0.00F, -0.40F, 1.00F, 3.00F, 1.00F, new CubeDeformation(-0.10F)), PartPose.offset(0.0F, 5.50F, 0.0F));
        rarm.addOrReplaceChild("arm_brace_r", CubeListBuilder.create().texOffs(4, 26).addBox(-3.50F, 5.00F, -2.50F, 5.00F, 5.00F, 5.00F, new CubeDeformation(0.10F)), PartPose.ZERO);
        larm.addOrReplaceChild("arm_brace_l", CubeListBuilder.create().texOffs(4, 26).mirror().addBox(-1.50F, 5.00F, -2.50F, 5.00F, 5.00F, 5.00F, new CubeDeformation(0.10F)), PartPose.ZERO);
        rarm.addOrReplaceChild("arm_cuff_r", CubeListBuilder.create().texOffs(24, 26).addBox(-3.60F, 9.50F, -2.60F, 5.00F, 1.00F, 5.00F, new CubeDeformation(0.15F)), PartPose.ZERO);
        larm.addOrReplaceChild("arm_cuff_l", CubeListBuilder.create().texOffs(24, 26).mirror().addBox(-1.40F, 9.50F, -2.60F, 5.00F, 1.00F, 5.00F, new CubeDeformation(0.15F)), PartPose.ZERO);
        rleg.addOrReplaceChild("leg_thigh_r", CubeListBuilder.create().texOffs(44, 26).addBox(-2.00F, 0.00F, -2.00F, 4.00F, 6.00F, 4.00F, new CubeDeformation(0.75F)), PartPose.ZERO);
        lleg.addOrReplaceChild("leg_thigh_l", CubeListBuilder.create().texOffs(44, 26).mirror().addBox(-2.00F, 0.00F, -2.00F, 4.00F, 6.00F, 4.00F, new CubeDeformation(0.75F)), PartPose.ZERO);
        rleg.addOrReplaceChild("leg_hip_r", CubeListBuilder.create().texOffs(60, 26).addBox(-3.30F, 0.00F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("leg_hip_l", CubeListBuilder.create().texOffs(60, 26).mirror().addBox(2.30F, 0.00F, -1.50F, 1.00F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("leg_cyl_r", CubeListBuilder.create().texOffs(68, 26).addBox(-3.10F, 2.50F, -0.50F, 1.00F, 4.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("leg_cyl_l", CubeListBuilder.create().texOffs(68, 26).mirror().addBox(2.10F, 2.50F, -0.50F, 1.00F, 4.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("leg_rod_r", CubeListBuilder.create().texOffs(72, 26).addBox(-3.00F, 0.00F, -0.40F, 1.00F, 4.00F, 1.00F, new CubeDeformation(-0.10F)), PartPose.offset(0.0F, 6.00F, 0.0F));
        lleg.addOrReplaceChild("leg_rod_l", CubeListBuilder.create().texOffs(72, 26).mirror().addBox(2.00F, 0.00F, -0.40F, 1.00F, 4.00F, 1.00F, new CubeDeformation(-0.10F)), PartPose.offset(0.0F, 6.00F, 0.0F));
        rleg.addOrReplaceChild("leg_knee_r", CubeListBuilder.create().texOffs(76, 26).addBox(-2.00F, 5.50F, -3.20F, 4.00F, 3.00F, 1.00F, new CubeDeformation(0.20F)), PartPose.ZERO);
        lleg.addOrReplaceChild("leg_knee_l", CubeListBuilder.create().texOffs(76, 26).mirror().addBox(-2.00F, 5.50F, -3.20F, 4.00F, 3.00F, 1.00F, new CubeDeformation(0.20F)), PartPose.ZERO);
        rleg.addOrReplaceChild("leg_shin_r", CubeListBuilder.create().texOffs(86, 26).addBox(-2.00F, 7.00F, -2.00F, 4.00F, 1.00F, 4.00F, new CubeDeformation(0.60F)), PartPose.ZERO);
        lleg.addOrReplaceChild("leg_shin_l", CubeListBuilder.create().texOffs(86, 26).mirror().addBox(-2.00F, 7.00F, -2.00F, 4.00F, 1.00F, 4.00F, new CubeDeformation(0.60F)), PartPose.ZERO);
        rleg.addOrReplaceChild("boot_shell_r", CubeListBuilder.create().texOffs(102, 26).addBox(-2.00F, 8.00F, -2.00F, 4.00F, 4.00F, 4.00F, new CubeDeformation(1.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("boot_shell_l", CubeListBuilder.create().texOffs(102, 26).mirror().addBox(-2.00F, 8.00F, -2.00F, 4.00F, 4.00F, 4.00F, new CubeDeformation(1.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("boot_toe_r", CubeListBuilder.create().texOffs(118, 26).addBox(-2.00F, 10.00F, -4.20F, 4.00F, 2.00F, 1.00F, new CubeDeformation(0.30F)), PartPose.ZERO);
        lleg.addOrReplaceChild("boot_toe_l", CubeListBuilder.create().texOffs(118, 26).mirror().addBox(-2.00F, 10.00F, -4.20F, 4.00F, 2.00F, 1.00F, new CubeDeformation(0.30F)), PartPose.ZERO);
        rleg.addOrReplaceChild("boot_sole_r", CubeListBuilder.create().texOffs(0, 36).addBox(-2.50F, 11.60F, -3.60F, 5.00F, 1.00F, 6.00F, new CubeDeformation(0.10F)), PartPose.ZERO);
        lleg.addOrReplaceChild("boot_sole_l", CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-2.50F, 11.60F, -3.60F, 5.00F, 1.00F, 6.00F, new CubeDeformation(0.10F)), PartPose.ZERO);
        rleg.addOrReplaceChild("boot_heel_r", CubeListBuilder.create().texOffs(22, 36).addBox(-1.00F, 0.00F, 3.10F, 2.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.offset(0.0F, 7.50F, 0.0F));
        lleg.addOrReplaceChild("boot_heel_l", CubeListBuilder.create().texOffs(22, 36).mirror().addBox(-1.00F, 0.00F, 3.10F, 2.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.offset(0.0F, 7.50F, 0.0F));
        rleg.addOrReplaceChild("boot_ankle_r", CubeListBuilder.create().texOffs(28, 36).addBox(-3.30F, 9.00F, -1.00F, 1.00F, 2.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("boot_ankle_l", CubeListBuilder.create().texOffs(28, 36).mirror().addBox(2.30F, 9.00F, -1.00F, 1.00F, 2.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_pack", CubeListBuilder.create().texOffs(34, 36).addBox(-3.00F, 2.00F, 5.10F, 6.00F, 5.50F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_lpack_r", CubeListBuilder.create().texOffs(50, 36).addBox(-3.40F, 3.20F, 1.60F, 1.00F, 2.50F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_lpack_l", CubeListBuilder.create().texOffs(50, 36).mirror().addBox(2.40F, 3.20F, 1.60F, 1.00F, 2.50F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_jet_r", CubeListBuilder.create().texOffs(56, 36).addBox(-3.20F, 8.00F, 5.10F, 2.00F, 3.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_jet_l", CubeListBuilder.create().texOffs(56, 36).mirror().addBox(1.20F, 8.00F, 5.10F, 2.00F, 3.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_bjet_r", CubeListBuilder.create().texOffs(64, 36).addBox(-1.50F, 10.40F, 3.20F, 3.00F, 1.50F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_bjet_l", CubeListBuilder.create().texOffs(64, 36).mirror().addBox(-1.50F, 10.40F, 3.20F, 3.00F, 1.50F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_fins", CubeListBuilder.create().texOffs(74, 36).addBox(-3.00F, -0.20F, 5.10F, 6.00F, 1.60F, 1.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_lfins_r", CubeListBuilder.create().texOffs(90, 36).addBox(-1.50F, 3.00F, -3.10F, 3.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_lfins_l", CubeListBuilder.create().texOffs(90, 36).mirror().addBox(-1.50F, 3.00F, -3.10F, 3.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("m_antenna", CubeListBuilder.create().texOffs(98, 36).addBox(3.20F, -12.00F, 1.00F, 1.00F, 4.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_coil", CubeListBuilder.create().texOffs(102, 36).addBox(-2.00F, 6.50F, -3.40F, 4.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("m_acoil_r", CubeListBuilder.create().texOffs(112, 36).addBox(-4.40F, 7.00F, -1.00F, 1.00F, 2.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("m_acoil_l", CubeListBuilder.create().texOffs(112, 36).mirror().addBox(3.40F, 7.00F, -1.00F, 1.00F, 2.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_plate", CubeListBuilder.create().texOffs(0, 44).addBox(-3.50F, 7.00F, -3.70F, 7.00F, 2.60F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("m_hplate", CubeListBuilder.create().texOffs(16, 44).addBox(-3.00F, -9.00F, -4.60F, 6.00F, 1.20F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_lplate_r", CubeListBuilder.create().texOffs(30, 44).addBox(-1.50F, 1.00F, -3.00F, 3.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_lplate_l", CubeListBuilder.create().texOffs(30, 44).mirror().addBox(-1.50F, 1.00F, -3.00F, 3.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_bplate_r", CubeListBuilder.create().texOffs(38, 44).addBox(-2.00F, 8.60F, -3.00F, 4.00F, 1.40F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_bplate_l", CubeListBuilder.create().texOffs(38, 44).mirror().addBox(-2.00F, 8.60F, -3.00F, 4.00F, 1.40F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("m_aplate_r", CubeListBuilder.create().texOffs(48, 44).addBox(-4.00F, -4.30F, -2.50F, 5.00F, 1.00F, 5.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("m_aplate_l", CubeListBuilder.create().texOffs(48, 44).mirror().addBox(-1.00F, -4.30F, -2.50F, 5.00F, 1.00F, 5.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_pouch", CubeListBuilder.create().texOffs(68, 44).addBox(4.20F, 8.00F, -1.50F, 1.50F, 3.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_lpouch_r", CubeListBuilder.create().texOffs(78, 44).addBox(-1.50F, 1.00F, 2.20F, 3.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_lpouch_l", CubeListBuilder.create().texOffs(78, 44).mirror().addBox(-1.50F, 1.00F, 2.20F, 3.00F, 3.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("m_welder", CubeListBuilder.create().texOffs(86, 44).addBox(3.30F, -1.90F, -1.00F, 1.50F, 1.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_gyro_r", CubeListBuilder.create().texOffs(94, 44).addBox(-1.00F, 5.00F, 2.20F, 2.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_gyro_l", CubeListBuilder.create().texOffs(94, 44).mirror().addBox(-1.00F, 5.00F, 2.20F, 2.00F, 2.00F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_bgyro_r", CubeListBuilder.create().texOffs(100, 44).addBox(-3.20F, 10.60F, 0.80F, 1.00F, 1.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_bgyro_l", CubeListBuilder.create().texOffs(100, 44).mirror().addBox(2.20F, 10.60F, 0.80F, 1.00F, 1.00F, 2.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_lgear_r", CubeListBuilder.create().texOffs(106, 44).addBox(-3.60F, 0.20F, 1.60F, 1.00F, 2.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_lgear_l", CubeListBuilder.create().texOffs(106, 44).mirror().addBox(2.60F, 0.20F, 1.60F, 1.00F, 2.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("m_agear_r", CubeListBuilder.create().texOffs(112, 44).addBox(-4.90F, 4.00F, 0.70F, 1.00F, 2.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("m_agear_l", CubeListBuilder.create().texOffs(112, 44).mirror().addBox(3.90F, 4.00F, 0.70F, 1.00F, 2.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("m_bgear_r", CubeListBuilder.create().texOffs(118, 44).addBox(-3.30F, 11.00F, 1.20F, 1.00F, 1.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("m_bgear_l", CubeListBuilder.create().texOffs(118, 44).mirror().addBox(2.30F, 11.00F, 1.20F, 1.00F, 1.00F, 1.50F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("g2_cable_r", CubeListBuilder.create().texOffs(124, 44).addBox(-4.70F, 1.00F, -2.40F, 0.60F, 9.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("g2_cable_l", CubeListBuilder.create().texOffs(124, 44).mirror().addBox(4.10F, 1.00F, -2.40F, 0.60F, 9.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("g2_acable_r", CubeListBuilder.create().texOffs(0, 54).addBox(-4.40F, 0.50F, 1.40F, 0.60F, 8.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("g2_acable_l", CubeListBuilder.create().texOffs(0, 54).mirror().addBox(3.80F, 0.50F, 1.40F, 0.60F, 8.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("g2_lcable_r", CubeListBuilder.create().texOffs(4, 54).addBox(-2.60F, 0.50F, 2.00F, 0.60F, 6.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("g2_lcable_l", CubeListBuilder.create().texOffs(4, 54).mirror().addBox(2.00F, 0.50F, 2.00F, 0.60F, 6.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("g2_hcable", CubeListBuilder.create().texOffs(8, 54).addBox(-4.60F, -5.00F, 2.50F, 9.20F, 0.60F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("g3_fin_r", CubeListBuilder.create().texOffs(30, 54).addBox(-5.30F, -9.50F, -1.00F, 1.00F, 4.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("g3_fin_l", CubeListBuilder.create().texOffs(30, 54).mirror().addBox(4.30F, -9.50F, -1.00F, 1.00F, 4.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("g3_crest_r", CubeListBuilder.create().texOffs(38, 54).addBox(-4.50F, -5.20F, -1.50F, 5.00F, 1.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("g3_crest_l", CubeListBuilder.create().texOffs(38, 54).mirror().addBox(-0.50F, -5.20F, -1.50F, 5.00F, 1.00F, 3.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("g3_guard_r", CubeListBuilder.create().texOffs(54, 54).addBox(-2.30F, 4.30F, -3.60F, 4.60F, 2.20F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("g3_guard_l", CubeListBuilder.create().texOffs(54, 54).mirror().addBox(-2.30F, 4.30F, -3.60F, 4.60F, 2.20F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("g3_collar", CubeListBuilder.create().texOffs(66, 54).addBox(-3.00F, -2.20F, -3.50F, 6.00F, 1.40F, 1.00F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("g3_spur_r", CubeListBuilder.create().texOffs(80, 54).addBox(-1.00F, 10.00F, 3.00F, 2.00F, 1.00F, 1.40F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("g3_spur_l", CubeListBuilder.create().texOffs(80, 54).mirror().addBox(-1.00F, 10.00F, 3.00F, 2.00F, 1.00F, 1.40F, new CubeDeformation(0.00F)), PartPose.ZERO);
        head.addOrReplaceChild("g4_crest", CubeListBuilder.create().texOffs(88, 54).addBox(-0.50F, -10.90F, -4.20F, 1.00F, 0.60F, 7.40F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("g4_line", CubeListBuilder.create().texOffs(106, 54).addBox(-3.00F, 9.30F, -3.40F, 6.00F, 0.60F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        body.addOrReplaceChild("g4_spine", CubeListBuilder.create().texOffs(120, 54).addBox(-0.50F, 1.50F, 5.15F, 1.00F, 7.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rarm.addOrReplaceChild("g4_astrip_r", CubeListBuilder.create().texOffs(124, 54).addBox(-3.80F, 5.50F, -2.90F, 0.60F, 3.50F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        larm.addOrReplaceChild("g4_astrip_l", CubeListBuilder.create().texOffs(124, 54).mirror().addBox(3.20F, 5.50F, -2.90F, 0.60F, 3.50F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("g4_lstrip_r", CubeListBuilder.create().texOffs(0, 63).addBox(-0.50F, 1.00F, -2.95F, 1.00F, 4.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("g4_lstrip_l", CubeListBuilder.create().texOffs(0, 63).mirror().addBox(-0.50F, 1.00F, -2.95F, 1.00F, 4.00F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        rleg.addOrReplaceChild("g4_bstrip_r", CubeListBuilder.create().texOffs(4, 63).addBox(-1.50F, 10.60F, -4.30F, 3.00F, 0.60F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        lleg.addOrReplaceChild("g4_bstrip_l", CubeListBuilder.create().texOffs(4, 63).mirror().addBox(-1.50F, 10.60F, -4.30F, 3.00F, 0.60F, 0.60F, new CubeDeformation(0.00F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}
