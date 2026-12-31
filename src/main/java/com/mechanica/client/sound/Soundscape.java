package com.mechanica.client.sound;

import com.mechanica.client.render.ClientMotion;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.PropellerBlock;
import com.mechanica.structures.minecraft.RotorHubBlock;
import com.mechanica.structures.minecraft.ScrewBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;

/** Liga, muda e desliga os sons continuos em volta de quem joga. */
public final class Soundscape {
    /** Entre uma olhada em volta e a seguinte (ticks). */
    private static final int PERIOD = 2;
    /** As fontes de bloco que se ouvem mais longe. */
    private static final int BLOCK_RANGE = Stream.of(Noise.values()).filter(n -> MachineNoises.blocks().stream().anyMatch(b -> MachineNoises.of(b).noise() == n))
            .mapToInt(Noise::range).max().orElseThrow();
    /** Rotacao dos eixos de um veiculo depressa (rad/s). */
    private static final double FAST_AXLE = 60.0;
    /** Quanto do tom do motor vem do esforco; o resto vem da rotacao. */
    private static final double EFFORT_SHARE = 0.4;

    /** Chave de uma fonte num veiculo. @param pos nulo se o veiculo so tem uma fonte desse som */
    private record OnBoard(int entity, Noise noise, GridPos pos) {}

    private static final Map<Object, LoopSound> PLAYING = new HashMap<>();
    private static int ticks;

    private Soundscape() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Soundscape::onTick);
    }

    /** Sons continuos tocando agora, com quantas fontes cada um. */
    public static Map<Noise, Long> playing() {
        Map<Noise, Long> out = new HashMap<>();
        PLAYING.values().forEach(s -> out.merge(s.noise(), 1L, Long::sum));
        return out;
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null) {
            PLAYING.clear(); // o jogo ja calou tudo ao sair do mundo
            return;
        }
        if (game.isPaused() || ++ticks % PERIOD != 0) {
            return;
        }
        PLAYING.values().removeIf(s -> s.isStopped() || s.settled() && !game.getSoundManager().isActive(s));
        Vec3 ear = game.gameRenderer.getMainCamera().getPosition();
        List<VoicePicker.Source> sources = new ArrayList<>();
        ClientMotion.forEachNear(ear, BLOCK_RANGE, (pos, shaft, work) -> addBlock(game, ear, pos, shaft, work, sources));
        for (var entity : game.level.entitiesForRendering()) {
            if (entity instanceof StructureEntity structure && structure.replica() != null && structure.motions() != null) {
                addVehicle(structure, ear, sources);
            }
        }
        Set<Object> chosen = new HashSet<>();
        for (VoicePicker.Source s : VoicePicker.pick(sources, PLAYING.keySet())) {
            chosen.add(s.key());
            LoopSound sound = PLAYING.get(s.key());
            if (sound == null) {
                sound = new LoopSound(s);
                PLAYING.put(s.key(), sound);
                game.getSoundManager().play(sound);
            } else {
                sound.follow(s);
            }
        }
        PLAYING.forEach((key, sound) -> {
            if (!chosen.contains(key)) {
                sound.release();
            }
        });
    }

    private static void addBlock(Minecraft game, Vec3 ear, BlockPos pos, double shaft, double work, List<VoicePicker.Source> out) {
        if (shaft == 0.0 && work == 0.0) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(game.level.getBlockState(pos).getBlock());
        MachineNoises.Voice voice = id.getNamespace().equals(MechanicaConstants.MOD_ID) ? MachineNoises.of(id.getPath()) : null;
        if (voice != null) {
            Vec3 at = Vec3.atCenterOf(pos);
            out.add(new VoicePicker.Source(pos, voice.noise(), at.x, at.y, at.z, voice.working() ? work : shaft, at.distanceTo(ear)));
        }
    }

    private static void addVehicle(StructureEntity vehicle, Vec3 ear, List<VoicePicker.Source> out) {
        engine(vehicle, ear, out);
        StructureEntity.VisibleBlock fastest = null;
        double speed = 0.0;
        for (StructureEntity.VisibleBlock b : vehicle.visibleBlocks()) {
            double rate = Math.abs(vehicle.motions().latest(b.part()));
            if (b.state().getBlock() instanceof PropellerBlock) {
                add(vehicle, Noise.PROPELLER, b.pos(), 0.5 * PropellerBlock.size(b.state()).diameter() * rate, ear, out);
            } else if (b.state().getBlock() instanceof RotorHubBlock && RotorHubBlock.spec(b.state()) != null) {
                add(vehicle, Noise.PROPELLER, b.pos(), 0.5 * RotorHubBlock.spec(b.state()).diameterMeters() * rate, ear, out);
            } else if (b.state().getBlock() instanceof ScrewBlock) {
                add(vehicle, Noise.WAKE, b.pos(), rate, ear, out);
            } else if (b.state().getBlock() instanceof WheelBlock && rate * WheelBlock.spec(b.state()).tire().radius() > speed) {
                speed = rate * WheelBlock.spec(b.state()).tire().radius();
                fastest = b;
            }
        }
        if (fastest != null) { // as rodas de um carro soam como uma so
            add(vehicle, Noise.ROLLING, fastest.pos(), speed, ear, out);
        }
    }

    /** Todos os motores de um veiculo trabalham juntos: basta o maior. */
    private static void engine(StructureEntity vehicle, Vec3 ear, List<VoicePicker.Source> out) {
        double effort = vehicle.effort();
        if (effort <= 0.0 || vehicle.engines().isEmpty()) {
            return;
        }
        StructureEntity.EngineSpot biggest = vehicle.engines().stream().max(Comparator.comparing(StructureEntity.EngineSpot::size)).orElseThrow();
        double turning = Math.min(1.0, Math.abs(vehicle.motions().latest(biggest.part())) / FAST_AXLE);
        add(vehicle, noise(biggest.size()), biggest.pos(), EFFORT_SHARE * effort + (1.0 - EFFORT_SHARE) * turning, ear, out);
    }

    private static Noise noise(EngineSize size) {
        if (size.builtFamily() != null) { // montados bloco a bloco
            return switch (size.builtFamily()) {
                case ELECTRIC -> Noise.ENGINE_ELECTRIC;
                case COMBUSTION -> size.watts() < 150_000.0 ? Noise.ENGINE_COMPACT : size.watts() < 500_000.0 ? Noise.ENGINE : Noise.ENGINE_HEAVY;
                case STEAM -> Noise.ENGINE_HEAVY;
                case GAS -> Noise.JET;
                case CORE -> Noise.PLASMA;
            };
        }
        if (size.motor() != null) {
            return Noise.ENGINE_ELECTRIC;
        }
        if (size == EngineSize.COMPACT || size == EngineSize.ASSEMBLED) {
            return Noise.ENGINE_COMPACT;
        }
        if (size == EngineSize.STANDARD || size == EngineSize.V_BLOCK) {
            return Noise.ENGINE;
        }
        if (size == EngineSize.JET || size == EngineSize.TURBOFAN) {
            return Noise.JET;
        }
        return size.thrust() > 0.0 || size == EngineSize.REACTOR ? Noise.PLASMA : Noise.ENGINE_HEAVY;
    }

    private static void add(StructureEntity vehicle, Noise noise, GridPos pos, double rate, Vec3 ear, List<VoicePicker.Source> out) {
        Vector3d at = vehicle.replica().bodyAt(pos).toWorld(new Vector3d(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5), new Vector3d());
        out.add(new VoicePicker.Source(new OnBoard(vehicle.getId(), noise, noise == Noise.PROPELLER ? pos : null), noise, at.x, at.y, at.z, rate, at.distance(ear.x, ear.y, ear.z)));
    }
}
