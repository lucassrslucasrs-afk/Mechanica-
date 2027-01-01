package com.mechanica.client.manual;

import com.mechanica.api.network.Axis;
import com.mechanica.client.render.LinkDrawer;
import com.mechanica.industrial.minecraft.DriveJointBlock;
import com.mechanica.client.render.PartDrawer;
import com.mechanica.client.render.ScrewPistonRenderer;
import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.progression.manual.GroupMotion;
import com.mechanica.progression.manual.Lesson;
import com.mechanica.registry.Ids;
import com.mechanica.structures.minecraft.ScrewPistonBlock;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha um passo de uma licao numa area da tela, com as pecas se mexendo. O arrastar do mouse gira a cena. */
public final class SceneView {
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int NO_OVERLAY = OverlayTexture.NO_OVERLAY;
    /** Altura do piso da cena. */
    private static final int FLOOR = -1;
    /** Na frente do fundo da tela. */
    private static final float DEPTH = 400.0F;
    private static final float FILL = 1.05F;
    /** Um bloco novo cai no lugar em tanto tempo (s), um depois do outro. */
    private static final double DROP = 0.35;
    private static final double STAGGER = 0.03;
    private static final double DROP_HEIGHT = 0.8;
    /** Balanco da cena enquanto ninguem mexe (graus e rad/s). */
    private static final double SWAY = 10.0;
    private static final double SWAY_RATE = 0.35;
    /** Rapidez da camera ao mudar de lado (1/s). */
    private static final double TURN_RATE = 3.0;
    private static final double MIN_PITCH = 5.0;
    private static final double MAX_PITCH = 80.0;
    private static final double DEGREES_PER_PIXEL = 0.8;
    private static final BlockState[] TILES = {Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP),
            Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)};
    /** Agua so se desenha dentro de um mundo. */
    private static final BlockState WATER = Blocks.BLUE_STAINED_GLASS.defaultBlockState();

    private final Lesson lesson;
    private BlockPos min;
    private BlockPos max;
    /** Cada passo enquadra so os blocos dele, em vez de todos os da licao. */
    private final boolean fit;
    private int step;
    private int floor;
    private Map<BlockPos, BlockState> blocks = Map.of();
    /** Blocos que acabaram de entrar, na ordem em que caem. */
    private List<BlockPos> arriving = List.of();
    private double clock;
    private double started;
    private double yaw;
    private double pitch = 28.0;
    private boolean touched;
    /** Blocos em destaque alem dos do passo. */
    private List<BlockPos> chosen = List.of();
    /** Da cena para a tela, no ultimo quadro. */
    private final Matrix4f shown = new Matrix4f();

    SceneView(Lesson lesson, int step) {
        this(lesson, step, false);
    }

    SceneView(Lesson lesson, int step, boolean fit) {
        this.lesson = lesson;
        this.fit = fit;
        this.yaw = lesson.steps().get(step).yaw();
        BlockPos.MutableBlockPos low = new BlockPos.MutableBlockPos(Integer.MAX_VALUE, FLOOR, Integer.MAX_VALUE);
        BlockPos.MutableBlockPos high = new BlockPos.MutableBlockPos(Integer.MIN_VALUE, 0, Integer.MIN_VALUE);
        lesson.steps().forEach(s -> s.add().keySet().forEach(p -> {
            low.set(Math.min(low.getX(), p.getX()), FLOOR, Math.min(low.getZ(), p.getZ()));
            high.set(Math.max(high.getX(), p.getX()), Math.max(high.getY(), p.getY()), Math.max(high.getZ(), p.getZ()));
        }));
        lesson.steps().forEach(s -> s.flows().forEach(f -> {
            for (double[] q : new double[][] {f.from(), f.to()}) {
                low.set(Math.min(low.getX(), (int) Math.floor(q[0])), FLOOR, Math.min(low.getZ(), (int) Math.floor(q[2])));
                high.set(Math.max(high.getX(), (int) Math.floor(q[0])), Math.max(high.getY(), (int) Math.floor(q[1])), Math.max(high.getZ(), (int) Math.floor(q[2])));
            }
        }));
        // o que sobe tambem precisa caber
        high.move(0, (int) Math.ceil(lesson.steps().stream().map(Lesson.Step::motion).filter(m -> m != null && m.kind() == GroupMotion.Kind.SLIDE && m.axis() == Axis.Y)
                .mapToDouble(GroupMotion::reach).max().orElse(0.0)), 0);
        this.min = low.offset(-1, 0, -1);
        this.max = high.offset(1, 0, 1);
        show(step);
    }

    /** Enquadra os blocos deste passo. */
    private void frame(int at) {
        BlockPos.MutableBlockPos low = new BlockPos.MutableBlockPos(Integer.MAX_VALUE, FLOOR, Integer.MAX_VALUE);
        BlockPos.MutableBlockPos high = new BlockPos.MutableBlockPos(Integer.MIN_VALUE, 0, Integer.MIN_VALUE);
        lesson.scene(at).keySet().forEach(p -> {
            low.set(Math.min(low.getX(), p.getX()), FLOOR, Math.min(low.getZ(), p.getZ()));
            high.set(Math.max(high.getX(), p.getX()), Math.max(high.getY(), p.getY()), Math.max(high.getZ(), p.getZ()));
        });
        GroupMotion m = lesson.steps().get(at).motion();
        if (m != null && m.kind() == GroupMotion.Kind.SLIDE && m.axis() == Axis.Y) {
            high.move(0, (int) Math.ceil(m.reach()), 0);
        }
        for (Lesson.Flow f : lesson.steps().get(at).flows()) { // os itens que andam tambem aparecem
            for (double[] q : new double[][] {f.from(), f.to()}) {
                low.set(Math.min(low.getX(), (int) Math.floor(q[0])), FLOOR, Math.min(low.getZ(), (int) Math.floor(q[2])));
                high.set(Math.max(high.getX(), (int) Math.floor(q[0])), Math.max(high.getY(), (int) Math.floor(q[1])), Math.max(high.getZ(), (int) Math.floor(q[2])));
            }
        }
        if (low.getX() != Integer.MAX_VALUE) {
            min = low.offset(-1, 0, -1);
            max = high.offset(1, 0, 1);
        }
    }

    /** So estes blocos, sem licao: para outras telas. Quem a usa gira e escolhe pecas nela. */
    public static SceneView still(Map<BlockPos, BlockState> blocks, double yaw) {
        BlockPos.MutableBlockPos low = new BlockPos.MutableBlockPos(0, Integer.MAX_VALUE, 0);
        blocks.keySet().forEach(p -> low.setY(Math.min(low.getY(), p.getY())));
        Map<BlockPos, BlockState> lifted = new LinkedHashMap<>();
        blocks.forEach((p, s) -> lifted.put(p.below(low.getY()), s));
        SceneView out = new SceneView(new Lesson(Ids.id("still"), 0, Items.AIR, Set.of(), List.of(new Lesson.Step(yaw, lifted, Set.of(), Map.of(), List.of(), List.of(), null, Set.of()))), 0);
        out.floor = low.getY();
        out.arriving = List.of();
        return out;
    }

    /** Mantem de onde outra cena era vista. */
    public SceneView from(SceneView old) {
        if (old != null) {
            yaw = old.yaw;
            pitch = old.pitch;
            touched = old.touched;
        }
        return this;
    }

    public void choose(BlockPos p) {
        chosen = p == null ? List.of() : List.of(p.below(floor));
    }

    /** O bloco que aparece neste ponto da tela, ou nulo. */
    public BlockPos pick(double x, double y) {
        Matrix4f back = new Matrix4f(shown).invert();
        Vector3f eye = back.transformPosition(new Vector3f((float) x, (float) y, 2.0F * DEPTH));
        Vector3f end = back.transformPosition(new Vector3f((float) x, (float) y, -2.0F * DEPTH));
        Vec3 from = new Vec3(eye);
        Vec3 to = new Vec3(end);
        BlockPos best = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            VoxelShape shape = e.getValue().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            AABB box = (shape.isEmpty() ? new AABB(BlockPos.ZERO) : shape.bounds()).move(e.getKey());
            Optional<Vec3> hit = box.clip(from, to);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < nearest) {
                nearest = hit.get().distanceToSqr(from);
                best = e.getKey();
            }
        }
        return best == null ? null : best.above(floor);
    }

    Lesson lesson() {
        return lesson;
    }

    int step() {
        return step;
    }

    void show(int next) {
        if (fit) {
            frame(next);
        }
        Map<BlockPos, BlockState> before = next == 0 || fit ? Map.of() : lesson.scene(next - 1);
        step = next;
        blocks = lesson.scene(next);
        arriving = new ArrayList<>();
        lesson.steps().get(next).add().forEach((p, s) -> {
            if (!before.containsKey(p) || before.get(p).getBlock() != s.getBlock()) {
                arriving.add(p);
            }
        });
        started = clock;
    }

    public void drag(double dx, double dy) {
        touched = true;
        yaw += DEGREES_PER_PIXEL * dx;
        pitch = Math.clamp(pitch + DEGREES_PER_PIXEL * dy, MIN_PITCH, MAX_PITCH);
    }

    /** @param seconds tempo desde o quadro anterior */
    public void render(GuiGraphics g, int x, int y, int wide, int high, double seconds) {
        clock += seconds;
        if (!touched) { // vai ate o lado de onde este passo se ve melhor
            yaw += (lesson.steps().get(step).yaw() - yaw) * Math.min(1.0, TURN_RATE * seconds);
        }
        double sway = touched ? 0.0 : SWAY * Math.sin(SWAY_RATE * clock);
        double across = Math.hypot(max.getX() - min.getX() + 1.0, max.getZ() - min.getZ() + 1.0);
        double tall = max.getY() - min.getY() + 0.5;
        double tilt = Math.toRadians(pitch);
        float scale = (float) (FILL * Math.min(wide / across, high / (tall * Math.cos(tilt) + across * Math.sin(tilt))));
        PoseStack poses = g.pose();
        g.flush();
        g.enableScissor(x, y, x + wide, y + high);
        poses.pushPose();
        poses.translate(x + 0.5F * wide, y + 0.5F * high, DEPTH);
        poses.scale(scale, -scale, scale);
        poses.mulPose(new Quaternionf().rotationXYZ((float) tilt, (float) Math.toRadians(yaw + sway), 0.0F));
        poses.translate(-0.5 * (min.getX() + max.getX() + 1), -0.5 * (min.getY() + 0.5 + max.getY() + 1), -0.5 * (min.getZ() + max.getZ() + 1));
        shown.set(poses.last().pose());
        Lighting.setupFor3DItems();
        MultiBufferSource.BufferSource buffers = g.bufferSource();
        floor(poses, buffers);
        blocks.forEach((p, s) -> block(poses, buffers, p, s));
        lesson.steps().get(step).belts().forEach(b -> belt(poses, buffers, b));
        lesson.steps().get(step).flows().forEach(f -> flow(poses, buffers, f));
        marks(poses, buffers);
        buffers.endBatch();
        poses.popPose();
        g.disableScissor();
    }

    private void floor(PoseStack poses, MultiBufferSource buffers) {
        for (BlockPos p : BlockPos.betweenClosed(min.getX(), FLOOR, min.getZ(), max.getX(), FLOOR, max.getZ())) {
            if (!blocks.containsKey(p)) {
                poses.pushPose();
                poses.translate(p.getX(), p.getY(), p.getZ());
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(TILES[Math.floorMod(p.getX() + p.getZ(), 2)], poses, buffers, LIGHT, NO_OVERLAY);
                poses.popPose();
            }
        }
    }

    private Lesson.Turn turn(BlockPos p) {
        return lesson.steps().get(step).turn().getOrDefault(p, new Lesson.Turn(0.0, 0.0));
    }

    /** Quanto o grupo andou agora. */
    private double travel() {
        GroupMotion m = lesson.steps().get(step).motion();
        return m == null ? 0.0 : m.at(clock - started);
    }

    private void block(PoseStack poses, MultiBufferSource buffers, BlockPos p, BlockState state) {
        int turnToFall = arriving.indexOf(p);
        double here = turnToFall < 0 ? 1.0 : Math.clamp((clock - started - STAGGER * turnToFall) / DROP, 0.0, 1.0);
        if (here == 0.0) {
            return;
        }
        double left = Math.pow(1.0 - here, 3.0);
        poses.pushPose();
        if (lesson.steps().get(step).moved().contains(p)) {
            carry(poses, lesson.steps().get(step).motion());
        }
        poses.translate(p.getX(), p.getY() + DROP_HEIGHT * left, p.getZ());
        if (left > 0.0) {
            float size = (float) (1.0 - left);
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.scale(size, size, size);
            poses.translate(-0.5F, -0.5F, -0.5F);
        }
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state.is(Blocks.WATER) ? WATER : state, poses, buffers, LIGHT, NO_OVERLAY);
        PartDrawer.drawModel(state, Math.floorMod(p.getX() + p.getY() + p.getZ(), 2) != 0, turn(p).shaft() * clock, turn(p).work() * clock, poses, buffers, LIGHT, NO_OVERLAY);
        if (state.getBlock() instanceof ScrewPistonBlock) {
            ScrewPistonRenderer.drawRod(state, travel(), poses, buffers, LIGHT, NO_OVERLAY);
        }
        poses.popPose();
    }

    private void carry(PoseStack poses, GroupMotion m) {
        Vector3f axis = switch (m.axis()) {
            case X -> new Vector3f(1.0F, 0.0F, 0.0F);
            case Y -> new Vector3f(0.0F, 1.0F, 0.0F);
            case Z -> new Vector3f(0.0F, 0.0F, 1.0F);
        };
        float now = (float) travel();
        if (m.kind() == GroupMotion.Kind.SLIDE) {
            poses.translate(axis.x * now, axis.y * now, axis.z * now);
            return;
        }
        poses.translate(m.x(), m.y(), m.z());
        poses.mulPose(new Quaternionf().rotationAxis(now, axis));
        poses.translate(-m.x(), -m.y(), -m.z());
    }

    private void belt(PoseStack poses, MultiBufferSource buffers, Lesson.Belt belt) {
        poses.pushPose();
        poses.translate(belt.from().getX(), belt.from().getY(), belt.from().getZ());
        BlockState first = blocks.get(belt.from());
        LinkDrawer.draw(first.getBlock() instanceof DriveJointBlock ? BeltKind.REINFORCED_BAR : BeltKind.BELT, first, blocks.get(belt.to()), belt.to().subtract(belt.from()), PartDrawer.shown(turn(belt.from()).shaft() * clock), poses, buffers, LIGHT, LIGHT, NO_OVERLAY);
        poses.popPose();
    }

    /** Um item andando: gira devagar enquanto vai, como um item jogado no chao. */
    private void flow(PoseStack poses, MultiBufferSource buffers, Lesson.Flow f) {
        double[] at = f.at(clock - started);
        if (at == null) {
            return;
        }
        poses.pushPose();
        poses.translate(at[0], at[1], at[2]);
        poses.mulPose(new Quaternionf().rotationY((float) (clock * 2.0)));
        poses.scale(1.3F, 1.3F, 1.3F);
        Minecraft.getInstance().getItemRenderer().renderStatic(new net.minecraft.world.item.ItemStack(f.item()), net.minecraft.world.item.ItemDisplayContext.GROUND,
                LIGHT, NO_OVERLAY, poses, buffers, Minecraft.getInstance().level, 0);
        poses.popPose();
    }

    /** Contorno de latao que pulsa em volta dos blocos em destaque. */
    private void marks(PoseStack poses, MultiBufferSource buffers) {
        float glow = (float) (0.65 + 0.35 * Math.sin(5.0 * clock));
        double out = 0.03;
        for (BlockPos p : chosen.isEmpty() ? lesson.steps().get(step).mark() : chosen) {
            LevelRenderer.renderLineBox(poses, buffers.getBuffer(RenderType.lines()), p.getX() - out, p.getY() - out, p.getZ() - out, p.getX() + 1 + out, p.getY() + 1 + out, p.getZ() + 1 + out,
                    1.0F, 0.8F, 0.3F, glow);
        }
    }
}
