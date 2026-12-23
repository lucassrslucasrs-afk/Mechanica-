package com.mechanica.physics.buoyancy;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import java.util.ArrayList;
import java.util.List;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Parte flutuante de um veiculo: liga as celulas de gas ao corpo rigido. O gas e o ar presos no envelope entram na massa
 * do corpo, porque precisam ser acelerados junto; num balao de ar quente eles pesam mais que a estrutura.
 */
public final class Aerostat {
    /** Mudanca relativa do conteudo que faz refazer a massa do corpo. */
    private static final double MASS_REFRESH = 0.005;

    private final MassProperties dry;
    private List<GasCell> cells;
    /** Conteudo somado ao corpo na ultima atualizacao; nulo = nenhum. */
    private MassProperties carried;

    /** @param dry massa da estrutura, sem nada dentro dos envelopes */
    public Aerostat(MassProperties dry, List<GasCell> cells) {
        if (dry == null || cells.isEmpty()) {
            throw new IllegalArgumentException("Aerostato precisa de estrutura e de celulas");
        }
        this.dry = dry;
        this.cells = List.copyOf(cells);
    }

    public List<GasCell> cells() {
        return cells;
    }

    public MassProperties dryMass() {
        return dry;
    }

    /** Massa da estrutura com o que ha nos envelopes. */
    public MassProperties massWithContents(Atmosphere air) {
        return cells.isEmpty() ? dry : dry.plus(contents(air));
    }

    /** Nulo sem celulas. */
    private MassProperties contents(Atmosphere air) {
        if (cells.isEmpty()) {
            return null;
        }
        MassProperties.Accumulator sum = new MassProperties.Accumulator();
        cells.forEach(c -> c.space().addContents(sum, c.contentsKg(air)));
        return sum.build();
    }

    /**
     * Avanca o gas e aplica o PESO e o empuxo para o proximo passo. Chamar uma vez por tick, NO LUGAR de
     * {@code body.applyGravity}: os dois precisam usar a mesma massa, e ela pode mudar aqui dentro.
     *
     * @param heatWatts calor por celula; nulo = nenhum queimador
     * @param localUp cima do veiculo na grade local
     * @param gravityFactor 1 = gravidade normal
     */
    public void update(RigidBody body, Atmosphere air, double[] heatWatts, Vector3d localUp, double gravityFactor, double seconds) {
        if (heatWatts != null && heatWatts.length != cells.size()) {
            throw new IllegalArgumentException("Esperados " + cells.size() + " valores de calor: " + heatWatts.length);
        }
        Vector3d up = body.orientation().transformInverse(new Vector3d(0, 1, 0), new Vector3d());
        double inside = 0.0;
        for (int i = 0; i < cells.size(); i++) {
            cells.get(i).update(air, heatWatts == null ? 0.0 : heatWatts[i], Math.clamp(up.dot(localUp), -1.0, 1.0), seconds);
            inside += cells.get(i).contentsKg(air);
        }
        if (cells.isEmpty()) {
            if (body.mass() != dry) {
                body.setMass(dry);
            }
            body.applyGravity(gravityFactor);
            return;
        }
        if (carried == null || Math.abs(inside - carried.massKg()) > MASS_REFRESH * (dry.massKg() + inside)) {
            carried = contents(air);
            body.setMass(dry.plus(carried));
        }
        body.applyGravity(gravityFactor);
        // o ar deslocado sustenta exatamente o conteudo que o corpo carrega; sobra a forca liquida do gas
        Vector3d force = new Vector3d(0, gravityFactor * Constants.STANDARD_GRAVITY * carried.massKg(), 0);
        body.applyForce(force, body.toWorld(carried.center(), new Vector3d()));
        for (GasCell c : cells) {
            Vector3d at = body.toWorld(c.space().gasCenter(up, c.gasVolume(air)), new Vector3d());
            body.applyForce(new Vector3d(0, gravityFactor * c.netLift(air), 0), at);
        }
    }

    /**
     * Estado para salvar, em relacao a massa seca: ao carregar, criar o corpo com {@link #dryMass} e este estado o deixa
     * exatamente no lugar, qualquer que seja o conteudo.
     */
    public BodyState stateToSave(RigidBody body) {
        Vector3d center = body.toWorld(dry.center(), new Vector3d());
        return new BodyState(center, new Quaterniond(body.orientation()), body.velocityAt(center, new Vector3d()),
                new Vector3d(body.angularVelocity()));
    }

    /**
     * O envelope mudou (furo, divisoria nova, reparo). O gas vai para onde os espacos antigos e novos coincidem; o que
     * estava em espacos que deixaram de segurar gas se perde. Pode nao sobrar celula nenhuma: ai so ha peso.
     *
     * @return gas perdido (kg)
     */
    public double rebuild(List<Compartment> spaces, Atmosphere air) {
        double before = cells.stream().mapToDouble(GasCell::massKg).sum();
        List<GasCell> next = new ArrayList<>();
        for (Compartment space : spaces) {
            GasCell main = null;
            double shared = 0.0;
            double[] overlap = new double[cells.size()];
            for (int i = 0; i < overlap.length; i++) {
                overlap[i] = space.cells().stream().filter(cells.get(i).space().cells()::contains).count();
                if (overlap[i] > shared) {
                    shared = overlap[i];
                    main = cells.get(i);
                }
            }
            if (main == null) {
                continue; // espaco novo: quem constroi decide qual gas usar
            }
            GasCell cell = new GasCell(space, main.spec(), main.gas(), 0.0, air.kelvin());
            for (int i = 0; i < overlap.length; i++) {
                GasCell old = cells.get(i);
                // gases diferentes nao se misturam: fica o que ocupava a maior parte
                if (overlap[i] > 0.0 && old.gas().equals(main.gas())) {
                    cell.fill(old.massKg() * overlap[i] / old.space().volume(), old.kelvin(), air);
                }
            }
            next.add(cell);
        }
        cells = List.copyOf(next);
        carried = null;
        return before - cells.stream().mapToDouble(GasCell::massKg).sum();
    }
}
