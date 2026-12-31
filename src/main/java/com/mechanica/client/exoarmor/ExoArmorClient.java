package com.mechanica.client.exoarmor;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.equipment.ExoArmorItem;
import com.mechanica.exoarmor.equipment.ExoItems;
import com.mechanica.exoarmor.equipment.ExoStacks;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Liga o modelo 3D da exoarmadura ao desenho de armaduras do jogo. */
public final class ExoArmorClient {
    private ExoArmorClient() {}

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "exo_armor"), "main");
    private static final Map<EquipmentSlot, ExoArmorModel> MODELS = new EnumMap<>(EquipmentSlot.class);

    public static void register(IEventBus modBus) {
        modBus.addListener(ExoArmorClient::layers);
        modBus.addListener(ExoArmorClient::extensions);
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> MODELS.clear()); // recarga de recursos: assa de novo
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, ExoArmorMesh::create);
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                ExoArmorModel model = MODELS.computeIfAbsent(slot, s -> new ExoArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER), s));
                boolean arms = stack.getItem() instanceof ExoArmorItem item && item.piece() == ExoPiece.CHESTPLATE && ExoStacks.arms(stack) != null;
                return model.withArms(arms);
            }
        }, ExoItems.HELMET.get(), ExoItems.CHESTPLATE.get(), ExoItems.LEGGINGS.get(), ExoItems.BOOTS.get());
    }
}
