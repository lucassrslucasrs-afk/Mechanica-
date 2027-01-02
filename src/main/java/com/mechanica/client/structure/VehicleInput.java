package com.mechanica.client.structure;

import com.mechanica.electrical.minecraft.ReactorBlockEntity;
import com.mechanica.electrical.minecraft.ReactorBlock;
import com.mechanica.api.network.Face;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.registry.Ids;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.entity.StructureTracker;
import com.mechanica.structures.minecraft.FuelTankBlock;
import com.mechanica.structures.minecraft.GlueNetwork;
import com.mechanica.structures.minecraft.HatchBlock;
import com.mechanica.structures.minecraft.StructureNetwork;
import com.mechanica.structures.minecraft.TrunkBlock;
import com.mechanica.structures.minecraft.BucketBlock;
import com.mechanica.structures.minecraft.HydraulicBlock;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.VehicleEngineBlock;
import com.mechanica.structures.minecraft.VehicleEngineBlockEntity;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.PilotActions;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.structures.vehicle.Ray;
import com.mechanica.structures.vehicle.Seat;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

/**
 * Sentar com o botao de usar e pilotar com as teclas de andar, pular (subir) e correr (descer). Agachar levanta, como em
 * qualquer montaria.
 */
public final class VehicleInput {
    private static final double REACH = 5.0;
    /** Repete os comandos mesmo sem mudanca (ticks), para o servidor saber que o piloto continua la. */
    private static final int REFRESH = 10;
    static final KeyMapping ENGINE = new KeyMapping("key.mechanica.engine", GLFW.GLFW_KEY_R, "key.categories.mechanica");

    private static final KeyMapping DOCK = new KeyMapping("key.mechanica.dock", GLFW.GLFW_KEY_G, "key.categories.mechanica");

    static final KeyMapping GEAR_DOWN = new KeyMapping("key.mechanica.gear_down", GLFW.GLFW_KEY_Z, "key.categories.mechanica");
    static final KeyMapping GEAR_UP = new KeyMapping("key.mechanica.gear_up", GLFW.GLFW_KEY_V, "key.categories.mechanica");
    static final KeyMapping CLUTCH = new KeyMapping("key.mechanica.clutch", GLFW.GLFW_KEY_B, "key.categories.mechanica");

    static final KeyMapping LIGHTS = new KeyMapping("key.mechanica.lights", GLFW.GLFW_KEY_J, "key.categories.mechanica");
    static final KeyMapping HORN = new KeyMapping("key.mechanica.horn", GLFW.GLFW_KEY_N, "key.categories.mechanica");

    static final KeyMapping LANDING_GEAR = new KeyMapping("key.mechanica.landing_gear", GLFW.GLFW_KEY_K, "key.categories.mechanica");
    static final KeyMapping FLAPS = new KeyMapping("key.mechanica.flaps", GLFW.GLFW_KEY_U, "key.categories.mechanica");

    static final KeyMapping AUTOPILOT = new KeyMapping("key.mechanica.autopilot", GLFW.GLFW_KEY_O, "key.categories.mechanica");

    static final KeyMapping RIDE = new KeyMapping("key.mechanica.ride", GLFW.GLFW_KEY_Y, "key.categories.mechanica");

    static final KeyMapping LOCK = new KeyMapping("key.mechanica.lock", GLFW.GLFW_KEY_I, "key.categories.mechanica");
    static final KeyMapping PARK = new KeyMapping("key.mechanica.park", GLFW.GLFW_KEY_M, "key.categories.mechanica");

    static final KeyMapping DUMP = new KeyMapping("key.mechanica.dump", GLFW.GLFW_KEY_X, "key.categories.mechanica");

    /** Quatro pares para os bracos: o que ergue ou leva para a direita vem primeiro. */
    static final List<KeyMapping> ARMS = List.of(arm("first_up", GLFW.GLFW_KEY_UP), arm("first_down", GLFW.GLFW_KEY_DOWN), arm("second_up", GLFW.GLFW_KEY_RIGHT), arm("second_down", GLFW.GLFW_KEY_LEFT),
            arm("third_up", GLFW.GLFW_KEY_PAGE_UP), arm("third_down", GLFW.GLFW_KEY_PAGE_DOWN), arm("fourth_up", GLFW.GLFW_KEY_HOME), arm("fourth_down", GLFW.GLFW_KEY_END));

    private static KeyMapping arm(String name, int key) {
        return new KeyMapping("key.mechanica.arm_" + name, key, "key.categories.mechanica");
    }

    private static PilotKeys sent = PilotKeys.NONE;
    private static int sinceSent;

    private VehicleInput() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(VehicleInput::onRegisterKeys);
        modEventBus.addListener(VehicleInput::onRegisterLayers);
        NeoForge.EVENT_BUS.addListener(VehicleInput::beforeTick);
        NeoForge.EVENT_BUS.addListener(VehicleInput::onTick);
        NeoForge.EVENT_BUS.addListener(VehicleInput::onUse);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ENGINE);
        event.register(DOCK);
        event.register(GEAR_DOWN);
        event.register(GEAR_UP);
        event.register(CLUTCH);
        event.register(LIGHTS);
        event.register(HORN);
        event.register(LANDING_GEAR);
        event.register(FLAPS);
        event.register(AUTOPILOT);
        event.register(RIDE);
        event.register(LOCK);
        event.register(PARK);
        event.register(DUMP);
        ARMS.forEach(event::register);
    }

    private static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Ids.id("vehicle_panel"), VehicleHud::render);
    }

    private static void beforeTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !mc.isPaused()) {
            StructureTracker.advance(mc.level);
        }
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        PilotActions actions = new PilotActions(clicks(ENGINE) % 2 != 0, clicks(GEAR_UP) - clicks(GEAR_DOWN), clicks(CLUTCH) % 2 != 0, clicks(LIGHTS) % 2 != 0, clicks(HORN) > 0, clicks(LANDING_GEAR) % 2 != 0, clicks(FLAPS) > 0, clicks(AUTOPILOT) % 2 != 0, clicks(RIDE) % 2 != 0, clicks(LOCK) % 2 != 0, clicks(PARK) % 2 != 0, clicks(DUMP) > 0);
        boolean dock = clicks(DOCK) > 0;
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || !(player.getVehicle() instanceof StructureEntity entity) || entity.replica() == null) {
            sent = PilotKeys.NONE;
            return;
        }
        // a vista gira junto com o veiculo
        int seat = entity.seatOf(player);
        GridPos at = seat < 0 ? new GridPos(0, 0, 0) : entity.cabin().seats().get(seat).pos();
        double turn = Cabin.yawDegrees(entity.replica().bodyAt(at), Face.SOUTH) - Cabin.yawDegrees(entity.replica().previousAt(at), Face.SOUTH);
        player.setYRot(player.getYRot() + (float) Math.IEEEremainder(turn, 360.0));
        if (entity.pilot() != player) {
            return;
        }
        if (dock) {
            PacketDistributor.sendToServer(new StructureNetwork.DockPayload());
        }
        PilotKeys now = read(mc.options);
        if (!actions.equals(PilotActions.NONE) || !now.equals(sent) || ++sinceSent >= REFRESH) {
            PacketDistributor.sendToServer(new StructureNetwork.KeysPayload(now, actions));
            sent = now;
            sinceSent = 0;
        }
    }

    /** Quantas vezes a tecla foi apertada desde a ultima olhada. */
    private static int clicks(KeyMapping key) {
        int n = 0;
        while (key.consumeClick()) {
            n++;
        }
        return n;
    }

    private static PilotKeys read(Options o) {
        return new PilotKeys(axis(o.keyUp, o.keyDown), axis(o.keyRight, o.keyLeft), axis(o.keyJump, o.keySprint), PilotKeys.arms(axis(ARMS.get(0), ARMS.get(1)), axis(ARMS.get(2), ARMS.get(3)), axis(ARMS.get(4), ARMS.get(5)), axis(ARMS.get(6), ARMS.get(7))));
    }

    private static int axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    /** O jogo nao encontra blocos de uma estrutura na mira; aqui procuramos os assentos e os nucleos. */
    private static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!HandInput.holding() && event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && player != null && !player.isPassenger()
                && player.getMainHandItem().getItem() instanceof com.mechanica.structures.minecraft.TetherItem && tether(mc, player)) {
            event.setSwingHand(true);
            event.setCanceled(true);
            return;
        }
        if (HandInput.holding() || !event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || player == null || player.isShiftKeyDown()) {
            return;
        }
        boolean coal = VehicleEngineBlockEntity.isFuel(player.getMainHandItem()) || ReactorBlockEntity.energy(player.getMainHandItem()) > 0.0 || player.getMainHandItem().is(ModItems.HYDRAULIC_OIL.get());
        if (player.isPassenger() && !coal) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = REACH;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            reach = Math.min(reach, mc.hitResult.getLocation().distanceTo(eye)); // algo do mundo esta na frente
        }
        Vector3d from = new Vector3d(eye.x, eye.y, eye.z);
        Vector3d dir = new Vector3d(look.x, look.y, look.z);
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof StructureEntity structure && structure.replica() != null) {
                Function<GridPos, RigidBody> body = structure.replica()::bodyAt;
                if (coal && refuel(structure, body, from, dir, reach, player.getVehicle() == structure)) {
                    event.setSwingHand(true);
                    event.setCanceled(true);
                    return;
                }
                if (player.isPassenger()) {
                    continue;
                }
                if (trunk(structure, body, from, dir, reach)) {
                    event.setSwingHand(true);
                    event.setCanceled(true);
                    return;
                }
                Ray.Hit seat = Ray.pick(structure.cabin().seats().stream().map(Seat::pos).toList(), body, from, dir, reach);
                // o nucleo so responde se nada do proprio corpo esta na frente dele
                Ray.Hit first = Ray.pick(structure.visibleBlocks().stream().map(StructureEntity.VisibleBlock::pos).toList(), body, from, dir, reach);
                Ray.Hit core = first == null ? null : Ray.pick(structure.cores(), body, from, dir, first.distance());
                if (core != null) {
                    seat = null;
                }
                if (seat != null || core != null) {
                    PacketDistributor.sendToServer(core != null ? new GlueNetwork.CorePayload(structure.getId()) : new StructureNetwork.SitPayload(structure.getId(), seat.index()));
                    event.setSwingHand(core != null);
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    /** Cabo, barra ou mola na mao e um olhal ou guincho de um veiculo na mira, sem nada do mundo na frente. */
    private static boolean tether(Minecraft mc, LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = REACH;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            reach = Math.min(reach, mc.hitResult.getLocation().distanceTo(eye));
        }
        Vector3d from = new Vector3d(eye.x, eye.y, eye.z);
        Vector3d dir = new Vector3d(look.x, look.y, look.z);
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof StructureEntity structure && structure.replica() != null) {
                List<StructureEntity.VisibleBlock> blocks = structure.visibleBlocks();
                Ray.Hit hit = Ray.pick(blocks.stream().map(StructureEntity.VisibleBlock::pos).toList(), structure.replica()::bodyAt, from, dir, reach);
                if (hit != null && com.mechanica.structures.minecraft.TetherItem.holds(blocks.get(hit.index()).state(), ((com.mechanica.structures.minecraft.TetherItem) player.getMainHandItem().getItem()).kind())) {
                    PacketDistributor.sendToServer(new StructureNetwork.FuelPayload(structure.getId(), blocks.get(hit.index()).pos()));
                    return true;
                }
            }
        }
        return false;
    }

    /** Porta-malas ou escotilha na mira, sem nada do veiculo na frente dele. */
    private static boolean trunk(StructureEntity structure, Function<GridPos, RigidBody> body, Vector3d from, Vector3d dir, double reach) {
        List<StructureEntity.VisibleBlock> blocks = structure.visibleBlocks();
        Ray.Hit hit = Ray.pick(blocks.stream().map(StructureEntity.VisibleBlock::pos).toList(), body, from, dir, reach);
        if (hit == null || !(blocks.get(hit.index()).state().getBlock() instanceof TrunkBlock || blocks.get(hit.index()).state().getBlock() instanceof BucketBlock || blocks.get(hit.index()).state().getBlock() instanceof HatchBlock)) {
            return false;
        }
        PacketDistributor.sendToServer(new StructureNetwork.FuelPayload(structure.getId(), blocks.get(hit.index()).pos()));
        return true;
    }

    private static boolean holdsFuel(StructureEntity.VisibleBlock b) {
        return b.state().getBlock() instanceof VehicleEngineBlock || b.state().getBlock() instanceof FuelTankBlock || b.state().getBlock() instanceof ReactorBlock || b.state().getBlock() instanceof HydraulicBlock h && h.part() == HydraulicPart.RESERVOIR;
    }

    /** Carvao na mira de um motor ou tanque. @param aboard quem esta no veiculo alcanca o motor por cima dos outros blocos */
    private static boolean refuel(StructureEntity structure, Function<GridPos, RigidBody> body, Vector3d from, Vector3d dir, double reach, boolean aboard) {
        List<StructureEntity.VisibleBlock> blocks = structure.visibleBlocks().stream()
                .filter(b -> !aboard || holdsFuel(b)).toList();
        Ray.Hit hit = Ray.pick(blocks.stream().map(StructureEntity.VisibleBlock::pos).toList(), body, from, dir, reach);
        if (hit == null || !holdsFuel(blocks.get(hit.index()))) {
            return false;
        }
        PacketDistributor.sendToServer(new StructureNetwork.FuelPayload(structure.getId(), blocks.get(hit.index()).pos()));
        return true;
    }
}
