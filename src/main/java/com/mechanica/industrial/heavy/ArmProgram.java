package com.mechanica.industrial.heavy;

import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineWork;
import java.util.Optional;

/**
 * Trabalho de um braco, passo a passo. Cada passo leva a ponta de uma pose a outra e custa energia; a maquina de eixo o completa
 * conforme a potencia que chega, entao o braco so anda com o eixo girando.
 */
public abstract class ArmProgram implements MachineWork {
    private static final double MIN_JOULES = 100.0;

    /**
     * Um passo.
     *
     * @param target onde ele acontece, para distinguir passos iguais em lugares diferentes
     */
    protected record Step(String name, String target, ArmPose to, double joules, double massKg, double strengthPascals) {
        Job job(int number) {
            return new Job(name + "@" + target + "#" + number, Math.max(MIN_JOULES, joules), massKg, strengthPascals);
        }
    }

    private ArmPose from;
    private Step step;
    /** Conta os passos: dois passos iguais seguidos nao podem dividir o progresso. */
    private int number;
    private double progress;

    protected ArmProgram(ArmPose start) {
        this.from = start;
    }

    /** Onde o passo atual comecou. */
    public final ArmPose from() {
        return from;
    }

    /** Fracao do passo atual ja andada; chamar depois de cada tick da maquina. */
    public final void follow(double fraction) {
        progress = step == null ? 0.0 : Math.clamp(fraction, 0.0, 1.0);
    }

    /** Onde a ponta esta agora. */
    public final ArmPose pose() {
        return step == null ? from : from.mix(step.to(), progress);
    }

    /** Volta a uma pose salva. O passo em andamento e escolhido de novo a partir dela. */
    public final void restart(ArmPose at) {
        from = at;
        begin(null);
    }

    /** Proximo passo a partir de {@link #from}; vazio se nao ha o que fazer. */
    protected abstract Optional<Step> plan();

    /** O passo terminou. */
    protected abstract void done(Step finished);

    /** Verdadeiro se o passo ainda faz sentido: o mundo muda enquanto o braco anda. */
    protected abstract boolean stillValid(Step current);

    private void begin(Step next) {
        step = next;
        number++;
        progress = 0.0;
    }

    @Override
    public final Optional<Job> next() {
        if (step != null && !stillValid(step)) {
            from = pose();
            begin(null);
        }
        if (step == null) {
            begin(plan().orElse(null));
        }
        return step == null ? Optional.empty() : Optional.of(step.job(number));
    }

    @Override
    public final void complete(Job job) {
        Step finished = step;
        from = finished.to();
        begin(null);
        done(finished);
    }

    @Override
    public boolean hasRoom(Job job) {
        return true;
    }

    @Override
    public Optional<MachineIssue> refusal(Job job) {
        return Optional.empty();
    }

    /** Nome do passo atual; vazio se nao ha. */
    public final String current() {
        return step == null ? "" : step.name();
    }
}
