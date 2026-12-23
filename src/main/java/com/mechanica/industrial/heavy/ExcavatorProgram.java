package com.mechanica.industrial.heavy;

import com.mechanica.industrial.machine.MachineIssue;
import java.util.Optional;

/**
 * Escavadeira: cava camada por camada, na frente e abaixo dela; com a cacamba cheia, volta e despeja. As poses sao em relacao a
 * frente da maquina, que e +Z.
 */
public final class ExcavatorProgram extends ArmProgram {
    /** Blocos por cacamba. */
    public static final int BUCKET = 6;
    public static final ArmPose HOME = new ArmPose(0.0, 1.6, 1.8, 0.0);
    private static final double SWING_JOULES_PER_METER = 800.0;
    private static final double DUMP_JOULES = 2_500.0;
    private static final double LOOSEN_JOULES = 3_000.0;
    private static final double JOULES_PER_HARDNESS = 8_000.0;
    /** Dureza no jogo para resistencia: pedra (1,5) = 45 MPa. */
    private static final double PASCALS_PER_HARDNESS = 30.0e6;
    private static final double BUCKET_KG = 1_500.0;

    /** O terreno. As coordenadas sao da cava: para o lado (de -metade a metade), para a frente (de 1) e para baixo (de 1). */
    public interface Ground {
        /** Dureza do bloco, ou NaN se nao ha nada a cavar ali. */
        double hardness(int side, int front, int down);

        /** Tira o bloco e poe o que ele solta na cacamba; falso se nao foi possivel. */
        boolean dig(int side, int front, int down);

        int bucketBlocks();

        /** Se a maquina tem lugar para o que esta na cacamba. */
        boolean canDump();

        void dump();
    }

    private record Cell(int side, int front, int down) {
        @Override
        public String toString() {
            return side + "," + front + "," + down;
        }
    }

    private final Ground ground;
    private ExcavatorSize size;
    /** Blocos antes deste ja foram vistos. */
    private int cursor;
    private boolean finished;
    private Cell cell;

    public ExcavatorProgram(Ground ground, ExcavatorSize size) {
        super(HOME);
        this.ground = ground;
        this.size = size;
    }

    public void resize(ExcavatorSize newSize) {
        size = newSize;
        look();
    }

    /** Olha a cava de novo desde o comeco: algo pode ter mudado. */
    public void look() {
        cursor = 0;
        finished = false;
        cell = null;
    }

    /** Verdadeiro se a ultima busca nao achou mais nada. */
    public boolean finished() {
        return finished;
    }

    /** Fracao da cava ja percorrida. */
    public double explored() {
        return finished ? 1.0 : (double) cursor / size.cells();
    }

    /** Camada por camada, em zigue-zague, para o braco andar pouco. */
    private Cell cellAt(int index) {
        int layer = index / (size.side() * size.side());
        int inLayer = index % (size.side() * size.side());
        int row = inLayer / size.side();
        int column = inLayer % size.side();
        boolean back = (row + layer) % 2 == 1;
        return new Cell((back ? size.side() - 1 - column : column) - size.side() / 2, layer % 2 == 0 ? row + 1 : size.side() - row, layer + 1);
    }

    private double hardness(Cell c) {
        return ground.hardness(c.side, c.front, c.down);
    }

    private ArmPose above(Cell c, double grip) {
        return ArmPose.at(c.side, 1.0 - c.down, c.front, grip); // topo do bloco; "down" 1 esta logo abaixo do chao da maquina
    }

    @Override
    protected Optional<Step> plan() {
        while (!finished && ground.bucketBlocks() < BUCKET && (cell == null || Double.isNaN(hardness(cell)))) {
            if (cursor >= size.cells()) {
                finished = true;
                cell = null;
            } else {
                cell = cellAt(cursor++);
            }
        }
        boolean carry = ground.bucketBlocks() >= BUCKET || finished && ground.bucketBlocks() > 0;
        if (carry) {
            return Optional.of(from().equals(HOME.withGrip(1.0)) ? new Step("dump", "", HOME, DUMP_JOULES, 0.0, 0.0) : swing("carry", "", HOME.withGrip(1.0)));
        }
        if (cell == null) {
            return from().equals(HOME) ? Optional.empty() : Optional.of(swing("rest", "", HOME));
        }
        ArmPose top = above(cell, 0.0);
        if (!from().equals(top)) {
            return Optional.of(swing("reach", cell.toString(), top));
        }
        double hard = hardness(cell);
        return Optional.of(new Step("dig", cell.toString(), top.withHeight(top.height() - 0.8).withGrip(1.0), LOOSEN_JOULES + JOULES_PER_HARDNESS * hard, 0.0,
                PASCALS_PER_HARDNESS * hard));
    }

    private Step swing(String name, String target, ArmPose to) {
        return new Step(name, target, to, SWING_JOULES_PER_METER * from().distance(to), BUCKET_KG * ground.bucketBlocks() / BUCKET, 0.0);
    }

    @Override
    protected boolean stillValid(Step current) {
        return !current.name().equals("dig") && !current.name().equals("reach") || cell != null && !Double.isNaN(hardness(cell));
    }

    @Override
    protected void done(Step finishedStep) {
        if (finishedStep.name().equals("dig")) {
            ground.dig(cell.side, cell.front, cell.down);
            cell = null;
        } else if (finishedStep.name().equals("dump")) {
            ground.dump();
        }
    }

    @Override
    public Optional<MachineIssue> refusal(Job job) {
        return current().equals("dump") && !ground.canDump() ? Optional.of(MachineIssue.of(MachineIssue.Kind.OUTPUT_FULL)) : Optional.empty();
    }
}
