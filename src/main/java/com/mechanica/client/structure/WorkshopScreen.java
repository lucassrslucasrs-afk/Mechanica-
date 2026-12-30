package com.mechanica.client.structure;

import com.mechanica.client.gui.PanelScreen;
import com.mechanica.client.manual.SceneView;
import com.mechanica.structures.minecraft.PartSwap;
import com.mechanica.structures.minecraft.WorkshopNetwork;
import com.mechanica.structures.minecraft.WorkshopNetwork.Action;
import com.mechanica.structures.minecraft.WorkshopView;
import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.VehicleSheet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Tela da oficina: o veiculo em 3D de um lado; do outro, a ficha dele, as pecas que servem na escolhida, ou os projetos. */
public final class WorkshopScreen extends PanelScreen {
    private enum Tab { SHEET, PARTS, PROJECTS }

    private static final int MAX_WIDTH = 420;
    private static final int MAX_HEIGHT = 250;
    private static final int MARGIN = 6;
    private static final int RULE = 21;
    private static final int SIDE = 176;
    private static final int BUTTON = 16;
    private static final int ROW = 18;
    private static final int FOOT = 24;
    private static final double NANOS = 1.0e9;
    private static final double YAW = 215.0;
    /** Mexer menos que isto (pixels) ainda e um clique. */
    private static final double STILL = 3.0;

    private record Line(Component text, String value, int color) {}

    private record Choice(int slot, ItemStack stack, PartSwap.Fit fit) {}

    /** Ficam de uma vez para a outra. */
    private static Tab tab = Tab.SHEET;

    private final BlockPos pos;
    private WorkshopView view;
    private SceneView scene;
    private BlockPos chosen;
    private int scroll;
    private EditBox name;
    private String typed = "";
    private long previousFrame;
    private double dragged;
    private int wide;
    private int high;

    private WorkshopScreen(BlockPos pos, WorkshopView view) {
        super(Component.translatable("block.mechanica.vehicle_workshop"), MAX_WIDTH, MAX_HEIGHT);
        this.pos = pos;
        take(view);
    }

    public static void receive(WorkshopNetwork.View packet) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof WorkshopScreen open && open.pos.equals(packet.pos())) {
            open.take(packet.content());
            open.rebuildWidgets();
        } else {
            game.setScreen(new WorkshopScreen(packet.pos(), packet.content()));
        }
    }

    private void take(WorkshopView now) {
        boolean same = view != null && view.open().equals(now.open());
        view = now;
        scene = now.scene().isEmpty() ? null : SceneView.still(now.scene(), YAW).from(same ? scene : null);
        if (!same) {
            scroll = 0;
        }
        choose(chosen != null && same && now.scene().containsKey(chosen) ? chosen : null);
    }

    private void choose(BlockPos p) {
        chosen = p;
        if (scene != null) {
            scene.choose(p);
        }
    }

    private void ask(Action action, UUID project, BlockPos part, int slot, String text) {
        PacketDistributor.sendToServer(new WorkshopNetwork.Request(pos, action, project, part, slot, text));
    }

    private void ask(Action action, UUID project) {
        ask(action, project, BlockPos.ZERO, 0, "");
    }

    // ---------- disposicao ----------

    @Override
    protected void init() {
        wide = Math.min(MAX_WIDTH, width - MARGIN);
        high = Math.min(MAX_HEIGHT, height - MARGIN);
        resizePanel(wide, high);
        int each = SIDE / Tab.values().length;
        for (Tab t : Tab.values()) {
            Button b = Button.builder(Component.translatable("workshop.mechanica.tab." + t.name().toLowerCase(Locale.ROOT)), x -> open(t)).bounds(sideX() + t.ordinal() * each, listTop() - BUTTON - 3, each - 2, BUTTON).build();
            b.active = t != tab;
            addRenderableWidget(b);
        }
        int y = top() + high - PAD - BUTTON;
        name = null;
        if (tab == Tab.PARTS && chosen != null && view.open().isEmpty()) {
            foot("remove", 0, SIDE - 2, y, b -> ask(Action.REMOVE, WorkshopNetwork.NONE, chosen, 0, ""));
        } else if (tab == Tab.PROJECTS && view.open().isPresent()) {
            UUID id = view.open().get();
            boolean mine = view.projects().stream().anyMatch(e -> e.id().equals(id) && e.mine());
            foot("build", 0, 62, y, b -> ask(Action.BUILD, id));
            foot("back", 64, 54, y, b -> ask(Action.SHOW, WorkshopNetwork.NONE));
            foot("delete", 120, 54, y, b -> ask(Action.DELETE, id)).active = mine;
        } else if (tab == Tab.PROJECTS) {
            name = new EditBox(font, sideX(), y, 116, BUTTON, Component.translatable("workshop.mechanica.name"));
            name.setMaxLength(WorkshopNetwork.NAME_LENGTH);
            name.setHint(Component.translatable("workshop.mechanica.name").withStyle(s -> s.withColor(DIM & 0xFFFFFF)));
            name.setValue(typed);
            name.setResponder(s -> typed = s);
            addRenderableWidget(name);
            foot("save", 120, 54, y, b -> ask(Action.SAVE, WorkshopNetwork.NONE, BlockPos.ZERO, 0, typed)).active = scene != null;
        }
    }

    private Button foot(String text, int x, int wide, int y, Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.translatable("workshop.mechanica.button." + text), press).bounds(sideX() + x, y, wide, BUTTON).build());
    }

    private void open(Tab next) {
        tab = next;
        scroll = 0;
        rebuildWidgets();
    }

    private int sideX() {
        return left() + wide - PAD - SIDE;
    }

    private int listTop() {
        return top() + RULE + 4 + BUTTON + 3;
    }

    private int listBottom() {
        return top() + high - PAD - (tab == Tab.SHEET || tab == Tab.PARTS && chosen == null ? 0 : FOOT - 4);
    }

    private int sceneWidth() {
        return sideX() - 6 - left() - PAD;
    }

    private int sceneBottom() {
        return top() + high - PAD - 2 * LINE - 2;
    }

    private boolean overScene(double x, double y) {
        return x >= left() + PAD && x < left() + PAD + sceneWidth() && y >= top() + RULE && y < sceneBottom();
    }

    // ---------- mouse e teclas ----------

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragged = 0.0;
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        int row = pointed(x, y);
        if (row >= 0 && tab == Tab.PARTS) {
            Choice c = choices().get(row);
            if (c.fit() != PartSwap.Fit.WRONG) {
                ask(Action.FIT, WorkshopNetwork.NONE, chosen, c.slot(), "");
            }
            return true;
        }
        if (row >= 0 && tab == Tab.PROJECTS && view.open().isEmpty()) {
            ask(Action.SHOW, view.projects().get(row).id());
            return true;
        }
        return overScene(x, y);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (overScene(x, y) && scene != null && dragged < STILL) {
            choose(scene.pick(x, y));
            tab = chosen != null && view.open().isEmpty() ? Tab.PARTS : tab;
            scroll = 0;
            rebuildWidgets();
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (overScene(x, y) && scene != null) {
            dragged += Math.abs(dx) + Math.abs(dy);
            scene.drag(dx, dy);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double along) {
        if (x >= sideX()) {
            scroll = Math.max(0, scroll - (int) Math.signum(along));
            return true;
        }
        return super.mouseScrolled(x, y, across, along);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (name != null && name.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER && !typed.isBlank()) {
                ask(Action.SAVE, WorkshopNetwork.NONE, BlockPos.ZERO, 0, typed);
                return true;
            }
            return super.keyPressed(key, scan, modifiers) || key != GLFW.GLFW_KEY_ESCAPE;
        }
        if (super.keyPressed(key, scan, modifiers)) {
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return false;
    }

    /** Linha de fileiras altas sob o mouse, ou -1. */
    private int pointed(double x, double y) {
        int first = tab == Tab.PARTS ? listTop() + 2 * LINE + 2 : listTop();
        int row = (int) Math.floor((y - first) / ROW) + scroll;
        int count = tab == Tab.PARTS ? choices().size() : tab == Tab.PROJECTS && view.open().isEmpty() ? view.projects().size() : 0;
        return x >= sideX() && x < sideX() + SIDE - 2 && y >= first && y < listBottom() - 4 && row < count ? row : -1;
    }

    // ---------- desenho ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
        g.fill(sideX() - 4, top() + RULE + 3, sideX() - 3, top() + high - PAD, BRASS);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        long now = System.nanoTime();
        double seconds = previousFrame == 0L ? 0.0 : Math.min(0.1, (now - previousFrame) / NANOS);
        previousFrame = now;
        text(g, title, left() + PAD, top() + 9, sceneWidth(), BRASS);
        WorkshopView.Entry open = view.open().flatMap(id -> view.projects().stream().filter(e -> e.id().equals(id)).findFirst()).orElse(null);
        right(g, font.plainSubstrByWidth((open == null ? Component.translatable("workshop.mechanica.parked") : name(open)).getString(), SIDE), left() + wide - PAD, top() + 9, DIM);
        if (scene != null) {
            scene.render(g, left() + PAD, top() + RULE + 2, sceneWidth(), sceneBottom() - top() - RULE - 3, seconds);
        }
        int y = sceneBottom();
        for (FormattedCharSequence line : font.split(view.message(), sceneWidth()).stream().limit(2).toList()) {
            g.drawString(font, line, left() + PAD, y, BRASS, false);
            y += LINE;
        }
        g.enableScissor(sideX() - 2, listTop(), sideX() + SIDE, listBottom());
        switch (tab) {
            case SHEET -> sheet(g);
            case PARTS -> parts(g, mouseX, mouseY);
            case PROJECTS -> {
                if (open == null) {
                    projects(g, mouseX, mouseY);
                } else {
                    needs(g);
                }
            }
        }
        g.disableScissor();
    }

    private static Component name(WorkshopView.Entry e) {
        return e.builtIn() ? Component.translatable(e.name()) : Component.literal(e.name());
    }

    private static String number(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value).replace('.', ',');
    }

    private static void line(List<Line> out, String key, double value, String shown, boolean bad) {
        if (!Double.isNaN(value)) {
            out.add(new Line(Component.translatable("workshop.mechanica.sheet." + key), shown, bad ? BAD : TEXT));
        }
    }

    /** Estavel, neutro ou instavel num eixo. */
    private static String steady(int sign) {
        return Component.translatable("workshop.mechanica.sheet.steady." + (sign > 0 ? "yes" : sign < 0 ? "no" : "neutral")).getString();
    }

    private void sheet(GuiGraphics g) {
        VehicleSheet s = view.sheet().orElse(null);
        if (s == null) {
            return;
        }
        List<Line> lines = new ArrayList<>();
        line(lines, "mass", s.massKg(), number(s.massKg() / 1000.0, 2) + " t", false);
        line(lines, "power", s.watts(), number(s.watts() / 1000.0, 0) + " kW", s.watts() < s.neededWatts());
        line(lines, "needed", s.neededWatts(), number(s.neededWatts() / 1000.0, 0) + " kW", false);
        line(lines, "rpm", s.rpm(), number(s.rpm(), 0) + " RPM", false);
        line(lines, "torque", s.wheelTorque(), number(s.wheelTorque() / 1000.0, 1) + " kN·m", s.driven() == 0);
        line(lines, "speed", s.topSpeed(), number(3.6 * s.topSpeed(), 0) + " km/h", s.topSpeed() == 0.0);
        line(lines, "spare", s.spareKg(), number(s.spareKg() / 1000.0, 2) + " t", s.spareKg() < 0.0);
        if (!Double.isNaN(s.frame())) {
            lines.add(new Line(Component.translatable("workshop.mechanica.sheet.drive"), s.driven() + " / " + s.wheels(), s.driven() == 0 ? BAD : TEXT));
        }
        line(lines, "grip", s.roadGrip(), number(s.roadGrip(), 2) + " / " + number(s.soilGrip(), 2), false);
        line(lines, "frame", s.frame(), number(100.0 * s.frame(), 0) + "%", s.frame() > 1.0);
        line(lines, "wear", s.wear(), number(100.0 * s.wear(), 0) + "%", s.wear() > 0.8);
        VehicleSheet.Airframe air = s.airframe();
        if (air != null) {
            line(lines, "span", air.spanMeters(), number(air.spanMeters(), 0) + " m", false);
            line(lines, "wing_area", air.areaM2(), number(air.areaM2(), 0) + " m²", false);
            line(lines, "aspect", air.aspect(), number(air.aspect(), 1), false);
            line(lines, "sweep", air.sweepDeg(), number(air.sweepDeg(), 0) + "°", false);
            line(lines, "dihedral", air.dihedralDeg(), number(air.dihedralDeg(), 0) + "°", air.roll() < 0);
            line(lines, "stall", air.stallSpeed(), Double.isFinite(air.stallSpeed()) ? number(3.6 * air.stallSpeed(), 0) + " km/h" : "—", !Double.isFinite(air.stallSpeed()));
            line(lines, "takeoff", air.maxTakeoffKg(), number(air.maxTakeoffKg() / 1000.0, 1) + " t", false);
            line(lines, "payload", air.payloadKg(), number(air.payloadKg() / 1000.0, 2) + " t", air.payloadKg() < 0.0);
            line(lines, "margin", air.marginMeters(), number(air.marginMeters(), 1) + " m", air.pitch() < 0);
            lines.add(new Line(Component.translatable("workshop.mechanica.sheet.steady"), Component.translatable("workshop.mechanica.sheet.steady.axes",
                    steady(air.pitch()), steady(air.roll()), steady(air.yaw())).getString(), air.pitch() < 0 || air.yaw() < 0 || air.roll() < 0 ? BAD : TEXT));
        }
        int y = listTop() - scroll * LINE;
        for (Line l : lines) {
            text(g, l.text(), sideX(), y, SIDE - 60, DIM);
            right(g, l.value(), sideX() + SIDE - 2, y, l.color());
            y += LINE;
        }
        y += 4;
        if (s.problems().isEmpty()) {
            text(g, Component.translatable("workshop.mechanica.fine"), sideX(), y, SIDE, GOOD);
            y += LINE;
        }
        for (VehicleBuilder.Advice a : s.problems()) {
            for (FormattedCharSequence part : font.split(Component.literal("• " + advice(a)), SIDE - 4)) {
                g.drawString(font, part, sideX(), y, BAD, false);
                y += LINE - 1;
            }
            y += 2;
        }
        limit(y + scroll * LINE - listBottom(), LINE);
    }

    /** O texto do aviso ao montar, sem dizer que tecla desmonta: aqui ele ja esta desmontado. */
    private static String advice(VehicleBuilder.Advice a) {
        String text = Component.translatable("vehicle.mechanica.advice." + a.name().toLowerCase(Locale.ROOT)).getString();
        int key = text.lastIndexOf(" G ");
        return key > 0 && text.length() - key < 24 ? text.substring(0, key) : text;
    }

    /** Nao rola alem do fim. @param over quantos pixels sobram embaixo */
    private void limit(int over, int step) {
        scroll = Math.clamp(scroll, 0, Math.max(0, (over + step - 1) / step));
    }

    /** O que ha no inventario que tem a ver com a peca escolhida; o que serve vem antes. */
    private List<Choice> choices() {
        List<Choice> out = new ArrayList<>();
        BlockState state = chosen == null || view.open().isPresent() ? null : view.scene().get(chosen);
        if (state == null) {
            return out;
        }
        for (int i = 0; i < minecraft.player.getInventory().items.size(); i++) {
            ItemStack stack = minecraft.player.getInventory().items.get(i);
            PartSwap.Fit fit = stack.isEmpty() ? PartSwap.Fit.UNRELATED : PartSwap.check(state, stack);
            if (fit != PartSwap.Fit.UNRELATED) {
                out.add(new Choice(i, stack, fit));
            }
        }
        out.sort((a, b) -> Boolean.compare(a.fit() == PartSwap.Fit.WRONG, b.fit() == PartSwap.Fit.WRONG));
        return out;
    }

    private void parts(GuiGraphics g, int mouseX, int mouseY) {
        int y = listTop();
        if (chosen == null || !view.scene().containsKey(chosen)) {
            for (FormattedCharSequence line : font.split(Component.translatable("workshop.mechanica.choose"), SIDE - 4)) {
                g.drawString(font, line, sideX(), y, DIM, false);
                y += LINE;
            }
            return;
        }
        int worn = view.wear().getOrDefault(chosen, 0);
        text(g, view.scene().get(chosen).getBlock().getName(), sideX(), y, SIDE - 2, TEXT);
        text(g, worn == 0 ? Component.translatable("workshop.mechanica.good") : Component.translatable("workshop.mechanica.worn", worn), sideX(), y + LINE, SIDE - 2, worn > 80 ? BAD : DIM);
        y += 2 * LINE + 2;
        List<Choice> all = choices();
        if (all.isEmpty()) {
            for (FormattedCharSequence line : font.split(Component.translatable("workshop.mechanica.nothing"), SIDE - 4)) {
                g.drawString(font, line, sideX(), y, DIM, false);
                y += LINE;
            }
            return;
        }
        limit(all.size() * ROW - (listBottom() - y), ROW);
        int pointed = pointed(mouseX, mouseY);
        for (int i = scroll; i < all.size(); i++) {
            Choice c = all.get(i);
            row(g, y, i == pointed && c.fit() != PartSwap.Fit.WRONG);
            g.renderItem(c.stack(), sideX() + 1, y);
            text(g, c.stack().getHoverName(), sideX() + 20, y + 4, SIDE - 40, c.fit() == PartSwap.Fit.WRONG ? DIM : TEXT);
            right(g, c.fit() == PartSwap.Fit.WRONG ? "X" : c.fit() == PartSwap.Fit.FITS ? "+" : "<>", sideX() + SIDE - 5, y + 4, c.fit() == PartSwap.Fit.WRONG ? BAD : GOOD);
            y += ROW;
        }
    }

    private void row(GuiGraphics g, int y, boolean lit) {
        g.fill(sideX(), y - 1, sideX() + SIDE - 2, y + ROW - 2, lit ? SELECTED : GRID);
    }

    private void projects(GuiGraphics g, int mouseX, int mouseY) {
        int y = listTop();
        limit(view.projects().size() * ROW - (listBottom() - y), ROW);
        int pointed = pointed(mouseX, mouseY);
        for (int i = scroll; i < view.projects().size(); i++) {
            WorkshopView.Entry e = view.projects().get(i);
            row(g, y, i == pointed);
            text(g, name(e), sideX() + 3, y + 4, SIDE - 62, e.builtIn() ? BRASS : TEXT);
            right(g, font.plainSubstrByWidth(e.builtIn() ? Component.translatable("workshop.mechanica.base").getString() : e.author(), 54), sideX() + SIDE - 5, y + 4, DIM);
            y += ROW;
        }
    }

    private void needs(GuiGraphics g) {
        int y = listTop();
        limit(view.needs().size() * ROW - (listBottom() - y), ROW);
        boolean free = minecraft.player.hasInfiniteMaterials();
        for (int i = scroll; i < view.needs().size(); i++) {
            WorkshopView.Need n = view.needs().get(i);
            row(g, y, false);
            g.renderItem(new ItemStack(n.item()), sideX() + 1, y);
            text(g, n.item().getDescription(), sideX() + 20, y + 4, SIDE - 74, TEXT);
            right(g, free ? "" + n.count() : Math.min(n.have(), n.count()) + "/" + n.count(), sideX() + SIDE - 5, y + 4, free || n.have() >= n.count() ? GOOD : BAD);
            y += ROW;
        }
    }
}
