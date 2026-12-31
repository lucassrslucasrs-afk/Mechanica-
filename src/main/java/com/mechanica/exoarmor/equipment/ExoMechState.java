package com.mechanica.exoarmor.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Estado mecanico guardado no peitoral: o volante, a temperatura dos motores de cada peca e o ultimo resultado dos atuadores
 * para o visor. A temperatura vai salva para nao esfriar ao sair do jogo.
 *
 * @param flywheel energia no volante (J)
 * @param kelvin temperatura dos motores, por peca (na ordem de ExoPiece)
 * @param watts potencia mecanica entregue (W)
 * @param legs parte do esforco das pernas feita pelos motores (0 a 1)
 * @param arms parte do esforco dos bracos feita pelos atuadores (0 a 1)
 * @param joint articulacao mais carregada (ordem de ExoJoint), -1 sem nenhuma
 * @param torque torque dela (N·m)
 * @param rpm rotacao dela
 */
public record ExoMechState(float flywheel, List<Float> kelvin, float watts, float legs, float arms, int joint, float torque, float rpm) {
    public static final ExoMechState IDLE = new ExoMechState(0.0F, List.of(), 0.0F, 1.0F, 0.0F, -1, 0.0F, 0.0F);
    public static final Codec<ExoMechState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("flywheel").forGetter(ExoMechState::flywheel), Codec.FLOAT.listOf().fieldOf("kelvin").forGetter(ExoMechState::kelvin),
            Codec.FLOAT.fieldOf("watts").forGetter(ExoMechState::watts), Codec.FLOAT.fieldOf("legs").forGetter(ExoMechState::legs),
            Codec.FLOAT.fieldOf("arms").forGetter(ExoMechState::arms), Codec.INT.fieldOf("joint").forGetter(ExoMechState::joint),
            Codec.FLOAT.fieldOf("torque").forGetter(ExoMechState::torque), Codec.FLOAT.fieldOf("rpm").forGetter(ExoMechState::rpm)).apply(i, ExoMechState::new));
    public static final StreamCodec<ByteBuf, ExoMechState> STREAM = ByteBufCodecs.fromCodec(CODEC);

    public float kelvinOf(int piece) {
        return piece < kelvin.size() ? kelvin.get(piece) : 0.0F;
    }

    /** Mudanca que vale mandar: 1% do volante, 1 K, 2 W, 2% de assistencia, outra articulacao. */
    public boolean differs(ExoMechState o) {
        if (o == null || joint != o.joint || kelvin.size() != o.kelvin.size() || Math.abs(flywheel - o.flywheel) >= 600.0F || Math.abs(watts - o.watts) >= 2.0F
                || Math.abs(legs - o.legs) >= 0.02F || Math.abs(arms - o.arms) >= 0.02F || Math.abs(torque - o.torque) >= 0.5F || Math.abs(rpm - o.rpm) >= 1.0F) {
            return true;
        }
        for (int i = 0; i < kelvin.size(); i++) {
            if (Math.abs(kelvin.get(i) - o.kelvin.get(i)) >= 1.0F) {
                return true;
            }
        }
        return false;
    }
}
