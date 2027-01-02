package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.energy.BackpackSettings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Como as escolhas, as baterias e o estado eletrico da mochila sao gravados e mandados pela rede. */
public final class BackpackCodecs {
    private BackpackCodecs() {}

    public static final Codec<BackpackSettings> SETTINGS = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("lantern", BackpackSettings.AUTO).forGetter(BackpackSettings::lantern),
            Codec.INT.optionalFieldOf("lantern_level", 2).forGetter(BackpackSettings::lanternLevel),
            Codec.BOOL.optionalFieldOf("magnet", false).forGetter(BackpackSettings::magnet),
            Codec.INT.optionalFieldOf("magnet_radius", 25).forGetter(BackpackSettings::magnetRadius),
            Codec.BOOL.optionalFieldOf("magnet_first", false).forGetter(BackpackSettings::magnetFirst)).apply(i, BackpackSettings::new));
    public static final StreamCodec<ByteBuf, BackpackSettings> SETTINGS_STREAM = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BackpackSettings::lantern,
            ByteBufCodecs.VAR_INT, BackpackSettings::lanternLevel,
            ByteBufCodecs.BOOL, BackpackSettings::magnet,
            ByteBufCodecs.VAR_INT, BackpackSettings::magnetRadius,
            ByteBufCodecs.BOOL, BackpackSettings::magnetFirst, BackpackSettings::new);

    /** Carga e numero de serie de uma bateria da mochila. */
    public record Cell(double charge, long serial) {
        public static final Cell EMPTY = new Cell(0.0, 0L);

        public Cell withCharge(double c) {
            return new Cell(c, serial);
        }

        /** Numero de serie legivel: "4F2A-19C3". */
        public String label() {
            String h = String.format("%08X", (int) (serial ^ (serial >>> 32)));
            return h.substring(0, 4) + "-" + h.substring(4);
        }
    }

    public static final Codec<Cell> CELL = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("charge", 0.0).forGetter(Cell::charge),
            Codec.LONG.optionalFieldOf("serial", 0L).forGetter(Cell::serial)).apply(i, Cell::new));
    public static final StreamCodec<ByteBuf, Cell> CELL_STREAM = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Cell::charge, ByteBufCodecs.VAR_LONG, Cell::serial, Cell::new);

    /**
     * O que o controlador fez no ultimo passo, para a tela e o visual: o que esta ligado, a potencia, as cargas somadas e se
     * cortou algo por sobrecarga. Fica no peitoral e e pequeno, entao muda sem mandar os 55 espacos de novo.
     */
    public record Status(int onMask, float watts, float charge, float capacity, float auxCharge, float auxCapacity, boolean overload) {
        public static final Status OFF = new Status(0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false);
    }

    public static final Codec<Status> STATUS = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("on").forGetter(Status::onMask),
            Codec.FLOAT.fieldOf("watts").forGetter(Status::watts),
            Codec.FLOAT.fieldOf("charge").forGetter(Status::charge),
            Codec.FLOAT.fieldOf("capacity").forGetter(Status::capacity),
            Codec.FLOAT.fieldOf("aux").forGetter(Status::auxCharge),
            Codec.FLOAT.fieldOf("aux_capacity").forGetter(Status::auxCapacity),
            Codec.BOOL.fieldOf("overload").forGetter(Status::overload)).apply(i, Status::new));
    public static final StreamCodec<ByteBuf, Status> STATUS_STREAM = ByteBufCodecs.fromCodec(STATUS); // sete campos: passa do composite
}
