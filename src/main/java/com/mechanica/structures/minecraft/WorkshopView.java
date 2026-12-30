package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBuilder;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mechanica.structures.vehicle.VehicleSheet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * O que a tela da oficina mostra.
 *
 * @param scene blocos do veiculo parado perto dela, contados a partir do painel, ou do projeto aberto; vazio sem nenhum
 * @param wear desgaste (%) dos blocos que tem algum
 * @param sheet vazio se falta painel ou assento
 * @param open projeto aberto; vazio = o veiculo
 * @param needs materiais do projeto aberto
 * @param message resposta ao ultimo pedido, ou o que falta
 */
public record WorkshopView(Map<BlockPos, BlockState> scene, Map<BlockPos, Integer> wear, Optional<VehicleSheet> sheet, List<Entry> projects, Optional<UUID> open, List<Need> needs, Component message) {
    /** @param name chave de traducao num chassi do jogo @param mine quem ve pode apaga-lo */
    public record Entry(UUID id, String name, String author, int blocks, boolean mine) {
        public boolean builtIn() {
            return author.isEmpty();
        }
    }

    public record Need(Item item, int count, int have) {}

    void write(RegistryFriendlyByteBuf buf) {
        buf.writeMap(scene, (b, p) -> b.writeBlockPos(p), (b, s) -> b.writeVarInt(Block.getId(s)));
        buf.writeMap(wear, (b, p) -> b.writeBlockPos(p), (b, w) -> b.writeVarInt(w));
        buf.writeOptional(sheet, (b, s) -> {
            b.writeEnum(s.kind());
            for (double v : new double[] {s.massKg(), s.watts(), s.neededWatts(), s.rpm(), s.wheelTorque(), s.topSpeed(), s.spareKg(), s.roadGrip(), s.soilGrip(), s.frame(), s.wear()}) {
                b.writeDouble(v);
            }
            b.writeVarInt(s.driven());
            b.writeVarInt(s.wheels());
            b.writeCollection(s.problems(), (c, a) -> c.writeEnum(a));
            b.writeOptional(java.util.Optional.ofNullable(s.airframe()), (c, a) -> {
                for (double v : a.values()) {
                    c.writeDouble(v);
                }
            });
        });
        buf.writeCollection(projects, (b, e) -> {
            b.writeUUID(e.id);
            b.writeUtf(e.name);
            b.writeUtf(e.author);
            b.writeVarInt(e.blocks);
            b.writeBoolean(e.mine);
        });
        buf.writeOptional(open, (b, id) -> b.writeUUID(id));
        buf.writeVarInt(needs.size());
        for (Need n : needs) {
            ByteBufCodecs.registry(Registries.ITEM).encode(buf, n.item);
            buf.writeVarInt(n.count);
            buf.writeVarInt(n.have);
        }
        ComponentSerialization.STREAM_CODEC.encode(buf, message);
    }

    static WorkshopView read(RegistryFriendlyByteBuf buf) {
        Map<BlockPos, BlockState> scene = buf.readMap(LinkedHashMap::new, b -> b.readBlockPos(), b -> Block.stateById(b.readVarInt()));
        Map<BlockPos, Integer> wear = buf.readMap(LinkedHashMap::new, b -> b.readBlockPos(), b -> b.readVarInt());
        Optional<VehicleSheet> sheet = buf.readOptional(b -> {
            VehicleKind kind = b.readEnum(VehicleKind.class);
            double[] v = new double[11];
            for (int i = 0; i < v.length; i++) {
                v[i] = b.readDouble();
            }
            int driven = b.readVarInt();
            int wheels = b.readVarInt();
            List<VehicleBuilder.Advice> problems = b.readCollection(ArrayList::new, c -> c.readEnum(VehicleBuilder.Advice.class));
            VehicleSheet.Airframe air = b.readOptional(c -> {
                double[] a = new double[VehicleSheet.Airframe.SIZE];
                for (int i = 0; i < a.length; i++) {
                    a[i] = c.readDouble();
                }
                return VehicleSheet.Airframe.of(a);
            }).orElse(null);
            return new VehicleSheet(kind, v[0], v[1], v[2], v[3], v[4], v[5], v[6], driven, wheels, v[7], v[8], v[9], v[10], problems, air);
        });
        List<Entry> projects = buf.readCollection(ArrayList::new, b -> new Entry(b.readUUID(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readBoolean()));
        Optional<UUID> open = buf.readOptional(b -> b.readUUID());
        List<Need> needs = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            needs.add(new Need(ByteBufCodecs.registry(Registries.ITEM).decode(buf), buf.readVarInt(), buf.readVarInt()));
        }
        return new WorkshopView(scene, wear, sheet, projects, open, needs, ComponentSerialization.STREAM_CODEC.decode(buf));
    }
}
