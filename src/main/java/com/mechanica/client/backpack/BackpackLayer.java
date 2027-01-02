package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.energy.BackpackLoad;
import com.mechanica.backpack.minecraft.BackpackBatteryItem;
import com.mechanica.backpack.minecraft.BackpackCodecs;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackNetwork;
import com.mechanica.backpack.minecraft.BackpackPropulsionItem;
import com.mechanica.backpack.minecraft.BackpackUpgradeItem;
import com.mechanica.backpack.propulsion.PropulsionKind;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A mochila nas costas do jogador. A aparencia vem do que esta instalado: bateria e luz de carga, bateria extra e auxiliar nos
 * lados, bobina do magnetizador (gira ligada), lanterna (acende), e o conjunto de propulsao (caldeira com escapamentos e volante,
 * dutos com rotores, turbina com bocal e chama, ou a hibrida). Animacoes: rotores e volante giram com o empuxo, os bocais
 * inclinam quando o jogador anda, as luzes acendem e apagam, e pecas novas crescem ao serem instaladas.
 */
public final class BackpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Ids.id("backpack"), "main");
    private static final ResourceLocation TEXTURE = Ids.id("textures/models/backpack.png");
    /** Pecas recem-instaladas crescem em meio segundo. */
    private static final float INSTALL_TICKS = 10.0F;
    private static final int[] GEN_TINT = {0xFFFFFFFF, 0xFFF0C8A0, 0xFFB8E8C8, 0xFFD0C0FF, 0xFFB0F0FF};

    private final Map<String, ModelPart> parts = new HashMap<>();
    private final Map<UUID, Map<String, Float>> seen = new HashMap<>();

    public BackpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        for (var names : BackpackMesh.GROUPS.values()) {
            for (String n : names) {
                parts.put(n, root.getChild(n));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbAmount, float partial,
            float age, float yaw, float pitch) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        BackpackData d = chest.get(ModDataComponents.BACKPACK.get());
        if (d == null || player.isInvisible()) {
            return;
        }
        BackpackCodecs.Status st = chest.getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
        Set<String> groups = groups(d, st);
        float thrust = thrust(player);
        float time = age + partial;
        animate(player, groups, thrust, time, st);
        Map<String, Float> born = seen.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        born.keySet().retainAll(groups);
        boolean fresh = born.isEmpty(); // jogador que acabou de aparecer: tudo ja montado
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // duas passadas: pedir outro tipo de desenho fecha o anterior, entao primeiro tudo o que e solido, depois as luzes
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffers.getBuffer(pass == 0 ? RenderType.entityCutoutNoCull(TEXTURE) : RenderType.eyes(TEXTURE));
            for (String g : groups) {
                boolean glow = g.endsWith("_glow") || g.endsWith("_led") || g.endsWith("_flame");
                if (glow != (pass == 1)) {
                    continue;
                }
                float first = born.computeIfAbsent(g, k -> fresh ? time - INSTALL_TICKS : time);
                float grow = Math.clamp((time - first) / INSTALL_TICKS, 0.05F, 1.0F);
                int color = g.equals("battery_led") ? charge(st) : 0xFFFFFFFF;
                for (String n : BackpackMesh.GROUPS.get(g)) {
                    ModelPart p = parts.get(n);
                    p.xScale = grow;
                    p.yScale = n.endsWith("_flame") ? p.yScale * grow : grow;
                    p.zScale = grow;
                    int c = n.equals("pack_lid") ? GEN_TINT[Math.clamp(d.generation() - 1, 0, 4)] : color;
                    p.render(pose, out, glow ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, c);
                }
            }
        }
        pose.popPose();
    }

    /** O que aparece: a base sempre; o resto conforme o que esta instalado e ligado. */
    private static Set<String> groups(BackpackData d, BackpackCodecs.Status st) {
        Set<String> out = new HashSet<>();
        out.add("base");
        if (d.generation() >= 2) {
            out.add("panel");
        }
        NonNullList<ItemStack> items = d.items();
        ItemStack main = items.get(BackpackLayout.Compartment.ENERGY.slot());
        if (main.getItem() instanceof BackpackBatteryItem) {
            out.add("battery");
            if (BackpackBatteryItem.state(main).charge() > 0.0) {
                out.add("battery_led");
            }
        }
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            if (!BackpackLayout.unlocked(i, d.gen())) {
                continue;
            }
            ItemStack s = items.get(i);
            if (s.getItem() instanceof BackpackBatteryItem b) {
                out.add(b.cell().auxiliary() ? "aux" : "extra");
            } else if (s.getItem() instanceof BackpackUpgradeItem u) {
                if (u.kind() == BackpackUpgradeItem.Kind.MAGNET) {
                    out.add("magnet");
                    out.add("magnet_spin");
                } else {
                    out.add("lantern");
                    if ((st.onMask() & BackpackLoad.LANTERN.bit()) != 0) {
                        out.add("lantern_glow");
                    }
                }
            } else if (s.getItem() instanceof BackpackPropulsionItem m) {
                switch (m.kind()) {
                    case STEAM -> out.addAll(Set.of("steam", "steam_nozzle_r", "steam_nozzle_l", "steam_valve"));
                    case ELECTRIC -> out.addAll(Set.of("electric", "electric_fan_r", "electric_fan_l"));
                    case FUEL -> out.addAll(Set.of("fuel", "fuel_nozzle", "fuel_flame"));
                    case HYBRID -> out.addAll(Set.of("hybrid", "hybrid_nozzle", "hybrid_flame", "hybrid_fan"));
                }
            }
        }
        return out;
    }

    /** Empuxo agora (0 a 1): o proprio pelo que o servidor mandou, os outros pelo aviso de quem esta perto. */
    private static float thrust(AbstractClientPlayer player) {
        if (player == Minecraft.getInstance().player) {
            BackpackNetwork.View v = BackpackNetwork.seen;
            return v.kind() < 0 ? 0.0F : (float) (v.thrust() / PropulsionKind.values()[Math.clamp(v.kind(), 0, 3)].maxThrust());
        }
        BackpackNetwork.Active a = BackpackNetwork.OTHERS.get(player.getId());
        return a == null ? 0.0F : a.fraction();
    }

    private void animate(AbstractClientPlayer player, Set<String> groups, float thrust, float time, BackpackCodecs.Status st) {
        float spin = time * (0.15F + 1.4F * thrust);
        for (String n : new String[] {"fan_rotor_r", "fan_rotor_l", "hy_rotor"}) {
            parts.get(n).zRot = n.endsWith("_l") ? -spin : spin;
        }
        parts.get("steam_valve").zRot = time * 0.6F * thrust;
        parts.get("coil").yRot = (st.onMask() & BackpackLoad.MAGNET.bit()) != 0 ? time * 0.25F : 0.0F;
        // os bocais inclinam para tras quando o jogador anda com empuxo
        Vec3 v = player.getDeltaMovement();
        double yaw = Math.toRadians(player.yBodyRot);
        double forward = -v.x * Math.sin(yaw) + v.z * Math.cos(yaw);
        float tilt = (float) Math.clamp(forward * 2.0 * thrust, -0.4, 0.4);
        for (String n : new String[] {"steam_exhaust_r", "steam_exhaust_l", "jet_nozzle", "jet_flame", "hy_nozzle", "hy_flame"}) {
            parts.get(n).xRot = tilt;
        }
        boolean flame = thrust > 0.02F;
        parts.get("jet_flame").visible = flame;
        parts.get("hy_flame").visible = flame;
        float f = 0.6F + 0.8F * thrust;
        parts.get("jet_flame").yScale = f;
        parts.get("hy_flame").yScale = f;
    }

    /** Cor da luz de carga: verde cheia, amarela pela metade, vermelha no fim. */
    private static int charge(BackpackCodecs.Status st) {
        double frac = st.capacity() <= 0.0F ? 0.0 : st.charge() / st.capacity();
        int rgb = net.minecraft.util.Mth.hsvToRgb((float) (frac / 3.0), 0.9F, 1.0F);
        return 0xFF000000 | rgb;
    }
}
