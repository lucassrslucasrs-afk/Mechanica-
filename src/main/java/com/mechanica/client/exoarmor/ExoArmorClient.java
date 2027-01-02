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
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) ->
{
            e.register(com.mechanica.registry.ModMenus.EXO_STATION.get(), ExoStationScreen::new);
            e.register(com.mechanica.registry.ModMenus.BACKPACK.get(), com.mechanica.client.backpack.BackpackScreen::new);
            e.register(com.mechanica.registry.ModMenus.BACKPACK_STATION.get(), com.mechanica.client.backpack.BackpackStationScreen::new);
            e.register(com.mechanica.registry.ModMenus.BACKPACK_EXPANSION.get(), com.mechanica.client.backpack.BackpackExpansionScreen::new);
        });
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
                java.util.Set<String> keys = new java.util.HashSet<>();
                if (stack.getItem() instanceof ExoArmorItem item) {
                    String own = switch (item.piece()) {
                        case HELMET -> "head";
                        case CHESTPLATE -> "chest";
                        case LEGGINGS -> "legs";
                        case BOOTS -> "boots";
                        case ARMS -> "arms";
                    };
                    ExoStacks.parts(stack).modules().forEach(m -> keys.add(own + ":" + m.name().toLowerCase(java.util.Locale.ROOT)));
                    if (arms) {
                        ExoStacks.armsParts(stack).modules().forEach(m -> keys.add("arms:" + m.name().toLowerCase(java.util.Locale.ROOT)));
                    }
                }
                int gen = ExoStacks.gen(stack).level();
                int armsGen = arms ? ExoStacks.armsGen(stack).level() : 1;
                return model.withArms(arms).withModules(keys).withGen(gen, armsGen);
            }
        }, ExoItems.HELMET.get(), ExoItems.CHESTPLATE.get(), ExoItems.LEGGINGS.get(), ExoItems.BOOTS.get());
    }
}
