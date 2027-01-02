package com.mechanica.showcase;

import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.api.network.Face;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.VehicleEngineBlock;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.Damper;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

/** Monta os veiculos com blocos e pilota um de cada vez, como um jogador: cliques no painel e teclas. A frente e o sul. */
final class TestDrive {
    /** Teclas seguradas por {@code ticks}; {@code photos} quadros gravados no fim; {@code tap} apertada no comeco, ou 0. */
    private record Leg(int ticks, int forward, int side, int vertical, int photos, int tap, int arms) {
        Leg(int ticks, int forward, int side, int vertical, int photos, int tap) {
            this(ticks, forward, side, vertical, photos, tap, 0);
        }

        /** So as teclas dos bracos. */
        static Leg arm(int ticks, int photos, int first, int second, int third) {
            return new Leg(ticks, 0, 0, 0, photos, 0, PilotKeys.arms(first, second, third, 0));
        }

        Leg(int ticks, int forward, int side, int vertical, int photos) {
            this(ticks, forward, side, vertical, photos, 0);
        }
    }

    private record Ride(String name, int x, int height, float distance, float yaw, List<Leg> legs) {}

    private static final int GROUND = -60;
    private static final int BOARD = 40;
    /** Em vez de uma tecla: mirar no motor com carvao e clicar. */
    private static final int REFUEL = -1;
    private static final int HOLD = -2;
    private static final int WINDOW = -3;
    private static final int HATCH = -4;
    private static final int FRAME_TICKS = 2;
    private static final List<Ride> RIDES = List.of(
            new Ride("carro", -8, 2, 5.0F, 150.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(30, 1, 0, 0, 15), new Leg(56, 1, 1, 0, 28), new Leg(56, 1, -1, 0, 28), new Leg(60, 1, 0, 0, 0), new Leg(120, 0, 0, 1, 0))),
            new Ride("helicoptero", 2, 2, 13.0F, 35.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(120, 0, 0, 1, 24), new Leg(80, 1, 0, 0, 24), new Leg(80, 0, 1, 0, 0),
                    new Leg(120, 0, 0, 0, 0), new Leg(260, 0, 0, -1, 0))),
            new Ride("aviao", 14, 2, 15.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(200, 0, 0, 1, 12), new Leg(60, -1, 0, 1, 24), new Leg(100, 0, 0, 0, 24), new Leg(40, 0, 1, 0, 12),
                    new Leg(100, 0, 0, 0, 0))),
            new Ride("dirigivel", 32, 2, 26.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(160, 0, 0, 1, 12), new Leg(160, 1, 0, 0, 24), new Leg(60, 0, 0, 0, 0))),
            new Ride("jipe", -20, 2, 10.0F, 145.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(80, 1, 0, 0, 40), new Leg(70, 1, -1, 0, 36), new Leg(80, 0, 0, 1, 0))),
            new Ride("marchas", -34, 2, 12.0F, -125.0F, List.of(new Leg(60, 0, 0, 0, 30), new Leg(100, 1, 0, 0, 50), new Leg(100, 1, 0, 0, 0), new Leg(60, 0, 0, 0, 10, GLFW.GLFW_KEY_B), new Leg(40, 1, 0, 0, 4),
                    new Leg(60, 1, 0, 0, 0, GLFW.GLFW_KEY_B), new Leg(60, 1, 0, 0, 0, GLFW.GLFW_KEY_Z), new Leg(80, 0, 0, 1, 0))),
            new Ride("monstro", -52, 3, 14.0F, -100.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(170, 1, 0, 0, 85), new Leg(60, 1, 1, 0, 0), new Leg(60, 1, -1, 0, 0), new Leg(100, 0, 0, 1, 0), new Leg(60, -1, 0, 0, 0), new Leg(60, 0, 0, 1, 0))),
            new Ride("carga", 46, 2, 9.0F, 140.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(30, 1, 0, 0, 15), new Leg(110, 1, 0, 0, 40), new Leg(100, 0, 0, 1, 0))),
            new Ride("carda", 60, 2, 9.0F, 100.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(60, 1, 0, 0, 30), new Leg(60, 1, 1, 0, 20), new Leg(100, 0, 0, 1, 0))),
            // sem carvao: nao pega; abastecido do assento, pega e anda
            new Ride("seco", 74, 2, 6.0F, 150.0F, List.of(new Leg(40, 0, 0, 0, 20), new Leg(110, 0, 0, 0, 0), new Leg(30, 1, 0, 0, 10), new Leg(30, 0, 0, 0, 12, REFUEL),
                    new Leg(60, 0, 0, 0, 30, GLFW.GLFW_KEY_R), new Leg(60, 1, 0, 0, 30), new Leg(60, 0, 0, 1, 0))),
            new Ride("montado", 88, 2, 5.0F, 120.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(60, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 0), new Leg(80, 0, 0, 1, 0))),
            new Ride("eletrico", 102, 2, 6.0F, 120.0F, List.of(new Leg(40, 0, 0, 0, 10), new Leg(100, 1, 0, 0, 50), new Leg(60, 1, 1, 0, 0), new Leg(80, 0, 0, 1, 40), new Leg(60, -1, 0, 0, 0), new Leg(40, 0, 0, 1, 0))),
            new Ride("carrinho", 118, 2, 6.0F, 50.0F, List.of(new Leg(40, 0, 0, 0, 6), new Leg(100, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 0), new Leg(80, 0, 0, 1, 0))),
            // de noite, com farois e buzina
            new Ride("passeio", 134, 2, 9.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(80, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 30), new Leg(60, 0, 0, 1, 0, GLFW.GLFW_KEY_N),
                    new Leg(60, 0, 0, 0, 15, GLFW.GLFW_KEY_J), new Leg(60, 1, 0, 0, 30), new Leg(60, 0, 0, 1, 6, GLFW.GLFW_KEY_J))),
            new Ride("caminhonete", 150, 2, 11.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(100, 1, 0, 0, 50), new Leg(60, 1, -1, 0, 0), new Leg(80, 0, 0, 1, 0))),
            new Ride("caminhao", 172, 3, 17.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(200, 1, 0, 0, 40), new Leg(100, 1, 1, 0, 40), new Leg(160, 0, 0, 1, 0), new Leg(80, -1, 0, 0, 0), new Leg(60, 0, 0, 1, 0))),
            new Ride("mina", 196, 3, 17.0F, 50.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(300, 1, 0, 0, 40), new Leg(100, 1, -1, 0, 40), new Leg(400, 1, 0, 0, 0), new Leg(200, 0, 0, 1, 0))),
            // sem radiadores: esquenta, solta vapor e perde forca
            new Ride("fervendo", 220, 3, 15.0F, -130.0F, List.of(new Leg(60, 0, 0, 0, 0), new Leg(300, 1, 0, 0, 0), new Leg(400, 1, 0, 0, 0), new Leg(300, 1, 0, 0, 30), new Leg(300, 0, 0, 1, 0))),
            new Ride("gerador", 240, 2, 6.0F, 120.0F, List.of(new Leg(60, 0, 0, 0, 20), new Leg(100, 1, 0, 0, 50), new Leg(60, 1, 1, 0, 0), new Leg(80, 0, 0, 1, 0))),
            new Ride("lancha", 300, 3, 9.0F, 130.0F, List.of(new Leg(80, 0, 0, 0, 10), new Leg(120, 1, 0, 0, 50), new Leg(60, 1, 1, 0, 30), new Leg(60, 1, -1, 0, 30), new Leg(100, 0, 0, 1, 0), new Leg(80, -1, 0, 0, 20), new Leg(60, 0, 0, 1, 0))),
            new Ride("afunda", 318, 3, 11.0F, 60.0F, List.of(new Leg(160, 0, 0, 0, 60))),
            // por ultimo o piloto desce ao porao, com a agua do mundo acima dos pes dele
            new Ride("navio", 420, 10, 42.0F, 60.0F, List.of(new Leg(100, 0, 0, 0, 5), new Leg(400, 1, 0, 0, 50), new Leg(100, 1, 1, 0, 50), new Leg(400, 0, 0, 1, 10), new Leg(80, 0, 0, 0, 10, HOLD))),
            // desce, anda e vira no fundo, olha pela janela, volta a superficie e passa pela escotilha com um clique
            new Ride("submarino", 520, 16, 19.0F, 60.0F, List.of(new Leg(80, 0, 0, 0, 5), new Leg(160, 0, 0, -1, 50), new Leg(200, 0, 0, 0, 5), new Leg(300, 1, 0, 0, 40), new Leg(120, 1, 1, 0, 40), new Leg(80, 1, 0, 0, 20, WINDOW),
                    new Leg(300, 0, 0, 1, 50), new Leg(100, 0, 0, 0, 5), new Leg(140, 0, 0, 0, 20, HATCH))),
            // corre, sobe, recolhe o trem, faz uma curva, baixa flapes e trem, e pousa com o acelerador no zero ate parar
            new Ride("bimotor", 580, 3, 22.0F, 40.0F, List.of(new Leg(40, 0, 0, 0, 5), new Leg(220, 0, 0, 1, 40), new Leg(160, -1, 0, 1, 40), new Leg(80, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(100, 0, 0, 0, 10), new Leg(50, 0, 1, 0, 15), new Leg(100, 0, 0, 0, 10),
                    new Leg(60, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(60, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(20, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(200, 0, 0, -1, 10), new Leg(200, 0, 0, -1, 50), new Leg(300, 0, 0, -1, 50))),
            new Ride("jato", 640, 3, 22.0F, 40.0F, List.of(new Leg(40, 0, 0, 0, 5), new Leg(280, 0, 0, 1, 40), new Leg(80, -1, 0, 1, 40), new Leg(80, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(140, 0, 0, 0, 20), new Leg(60, 0, 1, 0, 25), new Leg(160, 0, 0, 0, 10),
                    new Leg(60, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(60, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(20, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(200, 0, 0, -1, 10), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 20))),
            new Ride("cargueiro", 720, 4, 44.0F, 40.0F, List.of(new Leg(40, 0, 0, 0, 5), new Leg(300, 0, 0, 1, 40), new Leg(100, -1, 0, 1, 40), new Leg(80, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(140, 0, 0, 0, 20), new Leg(60, 0, 1, 0, 25), new Leg(160, 0, 0, 0, 10),
                    new Leg(60, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(60, 0, 0, 0, 20, GLFW.GLFW_KEY_K), new Leg(20, 0, 0, 0, 0, GLFW.GLFW_KEY_U), new Leg(200, 0, 0, -1, 10), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 40), new Leg(200, 0, 0, -1, 20))),
            // sobe, para no ar sozinha, anda, vira, para, e o piloto automatico a leva ao destino e pousa
            new Ride("nave", 800, 3, 16.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(80, 0, 0, 1, 40), new Leg(120, 0, 0, 0, 10, GLFW.GLFW_KEY_K), new Leg(120, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 30), new Leg(160, 0, 0, 0, 20),
                    new Leg(20, 0, 0, 0, 0, GLFW.GLFW_KEY_K), new Leg(120, 0, 0, 0, 40, GLFW.GLFW_KEY_O), new Leg(300, 0, 0, 0, 20), new Leg(300, 0, 0, 0, 20), new Leg(300, 0, 0, 0, 60))),
            new Ride("cargueira", 880, 1, 46.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(120, 0, 0, 1, 50), new Leg(160, 0, 0, 0, 10), new Leg(240, 1, 0, 0, 50), new Leg(80, 1, 1, 0, 30), new Leg(400, 0, 0, 0, 20), new Leg(160, 0, 0, -1, 10),
                    new Leg(160, 0, 0, -1, 40))),
            // pneus agricolas num campo de lama, com sulcos de terra
            new Ride("trator", 980, 2, 8.0F, 130.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(120, 1, 0, 0, 50), new Leg(60, 1, 1, 0, 30), new Leg(60, 1, -1, 0, 0), new Leg(80, 0, 0, 1, 0))),
            // peso demais num chassi leve e comprido: arrasta e entorta
            new Ride("verga", 1010, 2, 11.0F, 95.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(200, 1, 0, 0, 40), new Leg(300, 1, 0, 0, 40), new Leg(80, 0, 0, 1, 20))),
            // as mesmas lombadas com e sem amortecedor
            new Ride("molas", 1040, 2, 7.0F, 95.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(60, 1, 0, 0, 5), new Leg(120, 1, 0, 0, 55), new Leg(80, 0, 0, 1, 10))),
            new Ride("solto", 1060, 2, 7.0F, 95.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(60, 1, 0, 0, 5), new Leg(120, 1, 0, 0, 55), new Leg(80, 0, 0, 1, 10))),
            // balanca atras, com ferro em cima, por um chao de pedras
            new Ride("balanca", 1080, 2, 9.0F, 95.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(80, 1, 0, 0, 5), new Leg(140, 1, 0, 0, 60), new Leg(80, 0, 0, 1, 0))),
            // enche as bolsas, sobe, desce, volta ao normal e anda
            new Ride("ar", 1100, 2, 6.0F, 95.0F, List.of(new Leg(240, 0, 0, 0, 10), new Leg(80, 0, 0, 0, 35, GLFW.GLFW_KEY_Y), new Leg(140, 0, 0, 0, 60, GLFW.GLFW_KEY_Y), new Leg(80, 0, 0, 0, 10, GLFW.GLFW_KEY_Y), new Leg(80, 1, 0, 0, 20), new Leg(80, 0, 0, 1, 0))),
            // um lado no gelo, com o diferencial solto e com ele bloqueado
            new Ride("atola", 1130, 2, 8.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(10, 0, 0, 0, 0), new Leg(20, 1, 0, 0, 10), new Leg(40, 1, 0, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("preso", 1280, 2, 8.0F, 40.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(10, 0, 0, 0, 0, GLFW.GLFW_KEY_I), new Leg(20, 1, 0, 0, 10), new Leg(40, 1, 0, 0, 20), new Leg(80, 0, 0, 1, 0))),
            // rodas de dois tamanhos, tracao nas quatro
            new Ride("quatro", 1180, 2, 9.0F, 120.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(120, 1, 0, 0, 40), new Leg(80, 1, 1, 0, 30), new Leg(80, 1, -1, 0, 0), new Leg(100, 0, 0, 1, 0))),
            // freio de estacionamento preso, acelerando; solto; e freadas fortes, uma atras da outra
            new Ride("freia", 1230, 2, 7.0F, 95.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(60, 1, 0, 0, 10, GLFW.GLFW_KEY_M), new Leg(160, 1, 0, 0, 20, GLFW.GLFW_KEY_M), new Leg(70, 0, 0, 1, 30), new Leg(160, 1, 0, 0, 0), new Leg(70, 0, 0, 1, 10))),
            // gira no lugar, anda, faz a curva andando e gira para o outro lado
            new Ride("esteira", 1330, 2, 6.5F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(80, 0, 1, 0, 40), new Leg(30, 0, 0, 0, 0), new Leg(80, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 30), new Leg(60, 0, 0, 1, 0), new Leg(60, 0, -1, 0, 10))),
            // um motor para cada esteira, na lama e com degraus
            new Ride("duplo", 1380, 2, 9.0F, 70.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(160, 1, 0, 0, 40), new Leg(60, 1, -1, 0, 20), new Leg(60, 0, 0, 1, 0))),
            // dobra parada, anda e faz curva para os dois lados
            new Ride("dobra", 1430, 2, 9.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(40, 0, 1, 0, 20), new Leg(40, 0, -1, 0, 20), new Leg(60, 1, 0, 0, 5), new Leg(80, 1, 1, 0, 40), new Leg(80, 1, -1, 0, 20), new Leg(60, 0, 0, 1, 0))),
            // ergue, gira, dobra a ponta e desce ate encostar
            new Ride("guindaste", 1480, 2, 11.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), Leg.arm(24, 12, 1, 0, 0), Leg.arm(50, 25, 0, 1, 0), Leg.arm(30, 15, 0, 0, -1), Leg.arm(50, 25, 0, -1, 1), Leg.arm(120, 30, -1, 0, 0))),
            // desce a ponta cavando, desce o braco, ergue, gira, despeja e volta; no fim anda com as rodas a oleo
            new Ride("escavadeira", 1530, 2, 12.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), Leg.arm(24, 12, 0, 0, -1), Leg.arm(70, 35, -1, 0, 0), Leg.arm(20, 10, 0, 0, -1), Leg.arm(46, 23, 1, 0, 0), Leg.arm(40, 20, 0, -1, 0), new Leg(30, 0, 0, 0, 15, GLFW.GLFW_KEY_X), Leg.arm(40, 0, 0, 1, 1), new Leg(60, -1, 0, 0, 10))),
            // enche a suspensao, sobe, ergue e baixa a mesa, anda e faz curva
            new Ride("basculante", 1580, 2, 9.0F, 60.0F, List.of(new Leg(120, 0, 0, 0, 5), new Leg(80, 0, 0, 0, 20, GLFW.GLFW_KEY_Y), Leg.arm(80, 40, 1, 0, 0), Leg.arm(80, 10, -1, 0, 0), new Leg(80, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 30), new Leg(60, 0, 0, 1, 0))),
            new Ride("basecarro", 1630, 2, 6.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("basecaminhao", 1680, 2, 11.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("basetrator", 1730, 2, 8.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("basecompacta", 1780, 2, 5.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("baseindustrial", 1830, 2, 9.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            new Ride("basemina", 1880, 2, 11.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(140, 1, 0, 0, 20), new Leg(80, 1, 1, 0, 20), new Leg(80, 0, 0, 1, 0))),
            // enfeitado: de noite, farois, freadas e fumaca pelos escapamentos
            new Ride("enfeitado", 1930, 2, 11.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(100, 1, 0, 0, 30), new Leg(60, 0, 0, 1, 10), new Leg(40, 0, 0, 0, 10, GLFW.GLFW_KEY_N), new Leg(80, 1, 0, 0, 30), new Leg(60, 0, 0, 1, 20))),
            // a maquina completa: anda de esteira, gira no lugar, gira a torre, ergue o braco, desliga e fica montada para o fim
            new Ride("escavaesteira", 1980, 2, 13.0F, 60.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(100, 1, 0, 0, 30), new Leg(70, 0, 1, 0, 20), Leg.arm(50, 25, 0, 1, 0), Leg.arm(30, 15, 1, 0, 0),
                    new Leg(40, 0, 0, 0, 5, GLFW.GLFW_KEY_R), new Leg(20, 0, 0, 0, 0))),
            // asa enflechada com diedro e cauda em V: corre, sobe, recolhe o trem, solta o manche, vira e solta de novo
            new Ride("caudav", 2100, 3, 22.0F, 40.0F, List.of(new Leg(40, 0, 0, 0, 5), new Leg(220, 0, 0, 1, 30), new Leg(160, -1, 0, 1, 30), new Leg(80, 0, 0, 0, 10, GLFW.GLFW_KEY_K), new Leg(120, 0, 0, 0, 15),
                    new Leg(50, 0, 1, 0, 15), new Leg(160, 0, 0, 0, 20))),
            // o bimotor com carvao na cauda: decola e, solto, o nariz foge sem que nada o segure
            // rotor de verdade com rotor de cauda: sobe, anda, vira e desce; e o mesmo sem rotor de cauda, que gira sozinho
            new Ride("rotor", 2400, 2, 15.0F, 35.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(120, 0, 0, 1, 24), new Leg(120, 0, 0, 0, 12), new Leg(80, 1, 0, 0, 16), new Leg(80, 0, 1, 0, 16),
                    new Leg(120, 0, 0, 0, 12), new Leg(260, 0, 0, -1, 12))),
            new Ride("semcauda", 2450, 2, 13.0F, 35.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(120, 0, 0, 1, 24), new Leg(80, 0, 0, 0, 16))),
            new Ride("caudapesada", 2250, 3, 22.0F, 40.0F, List.of(new Leg(40, 0, 0, 0, 5), new Leg(220, 0, 0, 1, 30), new Leg(100, -1, 0, 1, 30), new Leg(200, 0, 0, 1, 40))),
            // o navio com a helice de navio de sete blocos no meio, alem das duas dos lados
            new Ride("naviogrande", 2750, 15, 40.0F, 150.0F, List.of(new Leg(100, 0, 0, 0, 5), new Leg(500, 1, 0, 0, 50), new Leg(160, 1, 1, 0, 25))),
            // dois rotores gigantes coaxiais: sobe, para no ar e anda para a frente
            new Ride("rotorgigante", 2850, 2, 34.0F, 35.0F, List.of(new Leg(60, 0, 0, 0, 5), new Leg(200, 0, 0, 1, 40), new Leg(120, 0, 0, 0, 15), new Leg(120, 1, 0, 0, 20))),
            // motor a diesel montado por pecas, como o do jogador: o virabrequim e as rodas tem que girar
            new Ride("pecas", 2950, 2, 6.0F, 120.0F, List.of(new Leg(60, 0, 0, 0, 10), new Leg(80, 1, 0, 0, 40), new Leg(60, 1, 1, 0, 0), new Leg(80, 0, 0, 1, 0))));
    /** Nestes, o painel aparece. */
    private static final Set<String> PANEL = Set.of("pecas", "escavaesteira", "basecarro", "basecaminhao", "basetrator", "basecompacta", "baseindustrial", "basemina", "marchas", "seco", "montado", "eletrico", "fervendo", "gerador", "submarino", "bimotor", "caudav", "caudapesada", "rotor", "semcauda", "jato", "nave", "verga", "trator", "molas", "solto", "balanca", "ar", "atola", "preso", "quatro", "freia", "esteira", "duplo", "dobra", "basculante");
    /** Roda so estes, se alguem pediu: a mensagem do envio tem [so:nome,nome]. */
    private static final Set<String> ONLY = only(System.getenv("VITRINE_MSG"));

    private static Set<String> only(String message) {
        Matcher m = Pattern.compile("\\[so:([a-z,]+)]").matcher(message == null ? "" : message);
        return m.find() ? Set.of(m.group(1).split(",")) : Set.of();
    }

    private final int parkZ;
    private final BiConsumer<Minecraft, String> camera;
    private int ride = -1;
    private int leg;
    private int tick;
    private int frame;
    private float distance = 4.0F;

    TestDrive(int parkZ, BiConsumer<Minecraft, String> camera) {
        this.parkZ = parkZ;
        this.camera = camera;
        NeoForge.EVENT_BUS.addListener(this::onCamera);
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System event) -> LogUtils.getLogger().info("[vitrine] aviso: {}", event.getMessage().getString()));
    }

    private void onCamera(CalculateDetachedCameraDistanceEvent event) {
        event.setDistance(distance);
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        if (ride < 0 || leg >= RIDES.get(ride).legs().size()) {
            hold(game, new Leg(0, 0, 0, 0, 0));
            if (ride >= 0) {
                note(game, "fim");
                if (!RIDES.get(ride).name().equals("escavaesteira")) { // esta fica montada: o mundo e salvo com ela
                    KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_G, 0));
                }
            }
            do {
                ride++;
            } while (ride < RIDES.size() && !ONLY.isEmpty() && !ONLY.contains(RIDES.get(ride).name()));
            if (ride >= RIDES.size()) {
                return false;
            }
            leg = -1;
            tick = 0;
        }
        Ride r = RIDES.get(ride);
        tick++;
        if (leg < 0) {
            board(game, r);
            return true;
        }
        Leg l = r.legs().get(leg);
        hold(game, l);
        look(game, r);
        game.options.hideGui = !PANEL.contains(r.name());
        if (l.tap() == REFUEL) {
            refuel(game, tick);
        } else if (l.tap() == HOLD) {
            descend(game, tick);
        } else if (l.tap() == HATCH) {
            hatch(game, tick);
        } else if (l.tap() == WINDOW && game.player.getVehicle() instanceof StructureEntity craft) {
            game.options.setCameraType(CameraType.FIRST_PERSON);
            game.player.setYRot((float) Cabin.yawDegrees(craft.replica().current(), Face.SOUTH));
            game.player.setXRot(4.0F);
        } else if (tick == 1 && l.tap() != 0) {
            KeyMapping.click(InputConstants.getKey(l.tap(), 0));
            if (l.tap() == GLFW.GLFW_KEY_J) {
                game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().overworld().setDayTime(leg == 4 ? 14500L : 5000L));
            }
        }
        if (l.tap() != WINDOW && l.tap() != HATCH && l.tap() != HOLD && game.player.getVehicle() instanceof StructureEntity) {
            game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        int first = l.ticks() - l.photos() * FRAME_TICKS;
        if (tick > first && (tick - first) % FRAME_TICKS == 0 && l.photos() > 0) {
            camera.accept(game, r.name() + String.format("_%d_%02d", leg, frame++));
        }
        if (tick >= l.ticks()) {
            note(game, "trecho " + leg);
            Showcase.heard(game, r.name() + " " + leg);
            leg++;
            tick = 0;
            frame = 0;
        }
        return true;
    }

    /** Espera a desmontagem do anterior, vai ate o painel, clica nele e liga o motor. */
    private void board(Minecraft game, Ride r) {
        BlockPos cockpit = new BlockPos(r.x(), GROUND + r.height(), parkZ);
        if (tick == BOARD / 2) {
            note(game, "chegada; o anterior deixou o jogador");
        } else if (tick == BOARD || tick == 3 * BOARD / 2 && game.player.distanceToSqr(Vec3.atCenterOf(cockpit)) > 100.0) { // longe, o primeiro pode se perder
            game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.stopRiding();
                player.setGameMode(GameType.CREATIVE);
                boolean deck = r.height() > 5; // num navio ele ja chega no conves, atras do painel
                player.connection.teleport(r.x() + 0.5, GROUND + (deck ? r.height() : 0), deck ? parkZ - 1.5 : parkZ + 3.5, 180.0F, 0.0F);
            });
        } else if (tick == 2 * BOARD) {
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                ServerLevel level = player.serverLevel();
                level.getBlockState(cockpit).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(cockpit), Direction.NORTH, cockpit, false));
            });
        } else if (tick == 3 * BOARD) {
            distance = r.distance();
            KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_R, 0));
            note(game, "embarque");
            leg = 0;
            tick = 0;
        }
    }

    /** Poe carvao na mao, olha do assento para o motor (dois blocos atras, um ao lado, um abaixo) e clica. */
    private static void refuel(Minecraft game, int tick) {
        if (tick == 1) {
            game.getSingleplayerServer().execute(() -> game.getSingleplayerServer().getPlayerList().getPlayers().get(0)
                    .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 64)));
        } else if (tick == 10 && game.player.getVehicle() instanceof StructureEntity craft) {
            craft.visibleBlocks().stream().filter(b -> b.state().getBlock() instanceof VehicleEngineBlock).findFirst().ifPresent(b -> {
                Vector3d at = craft.replica().current().toWorld(new Vector3d(b.pos().x() + 0.5, b.pos().y() + 0.5, b.pos().z() + 0.5), new Vector3d());
                game.player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(at.x, at.y, at.z));
            });
            KeyMapping.click(game.options.keyUse.getKey());
        }
    }

    /** Levanta e vai para o fundo do segundo porao, olhando em primeira pessoa. */
    private static void descend(Minecraft game, int tick) {
        if (tick == 1 && game.player.getVehicle() instanceof StructureEntity craft) {
            Vector3d at = craft.replica().current().toWorld(new Vector3d(0.5, -4.95, 7.5), new Vector3d());
            game.options.setCameraType(CameraType.FIRST_PERSON);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.stopRiding();
                player.setGameMode(GameType.SURVIVAL);
                player.connection.teleport(at.x, at.y, at.z, game.player.getYRot(), 5.0F);
            });
        } else if (tick == 40 || tick == 75) {
            LogUtils.getLogger().info("[vitrine] porao: na agua {}, olhos na agua {}, altura {}, ar {}", game.player.isInWater(), game.player.isUnderWater(), game.player.getY(), game.player.getAirSupply());
            game.player.setXRot(tick == 40 ? -20.0F : 5.0F);
        }
    }

    /** Levanta, fica embaixo da escotilha, clica nela para sair, e de novo, la de cima, para entrar. */
    private static void hatch(Minecraft game, int tick) {
        if (tick == 1 && game.player.getVehicle() instanceof StructureEntity craft) {
            Vector3d at = craft.replica().current().toWorld(new Vector3d(0.5, 0.02, -2.5), new Vector3d());
            game.options.setCameraType(CameraType.FIRST_PERSON);
            game.getSingleplayerServer().execute(() -> {
                ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                player.stopRiding();
                player.setGameMode(GameType.SURVIVAL);
                player.connection.teleport(at.x, at.y, at.z, 180.0F, -89.0F);
            });
        } else if (tick == 30 || tick == 80) {
            game.player.setXRot(tick == 30 ? -89.0F : 89.0F);
            KeyMapping.click(game.options.keyUse.getKey());
        } else if (tick == 28 || tick == 50 || tick == 78 || tick == 110) {
            LogUtils.getLogger().info("[vitrine] escotilha {}: altura {}, na agua {}, no chao {}", tick, game.player.getY(), game.player.isInWater(), game.player.onGround());
            game.player.setXRot(20.0F);
        }
    }

    private static void hold(Minecraft game, Leg l) {
        game.options.keyUp.setDown(l.forward() > 0);
        game.options.keyDown.setDown(l.forward() < 0);
        game.options.keyRight.setDown(l.side() > 0);
        game.options.keyLeft.setDown(l.side() < 0);
        game.options.keyJump.setDown(l.vertical() > 0);
        game.options.keySprint.setDown(l.vertical() < 0);
        int[] keys = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP, GLFW.GLFW_KEY_PAGE_DOWN};
        for (int i = 0; i < keys.length; i++) {
            KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(keys[i]), (l.arms() >> i & 1) != 0);
        }
    }

    /** De frente e de lado, um pouco acima. */
    private void look(Minecraft game, Ride r) {
        if (game.player.getVehicle() instanceof StructureEntity craft && craft.replica() != null) {
            double nose = Cabin.yawDegrees(craft.replica().current(), Face.SOUTH);
            if (r.name().equals("esteira") && leg < 3 || r.name().equals("guindaste") || r.name().equals("escavadeira") || r.name().equals("dobra") && leg < 3 || r.name().equals("escavaesteira") && leg >= 2) {
                nose = 0.0; // parada, para se ver o veiculo girar
            }
            float yaw = r.name().equals("enfeitado") && (leg == 2 || leg == 5) ? -35.0F - 180.0F : r.yaw();
            game.player.setYRot((float) nose + 180.0F + yaw);
            game.player.setXRot(18.0F);
        }
    }

    private void note(Minecraft game, String when) {
        String panel = game.player.getVehicle() instanceof StructureEntity craft ? String.valueOf(craft.instruments()) : "fora do veiculo em " + game.player.position();
        LogUtils.getLogger().info("[vitrine] {} {}: {}", RIDES.get(ride).name(), when, panel);
        if (game.player.getVehicle() instanceof StructureEntity craft) {
            String name = RIDES.get(ride).name();
            game.getSingleplayerServer().execute(() -> {
                net.minecraft.world.entity.Entity e = game.getSingleplayerServer().overworld().getEntity(craft.getId());
                LogUtils.getLogger().info("[vitrine] {} {} tracao: {}", name, when, e == null ? "?" : com.mechanica.structures.minecraft.StructureManager.get(game.getSingleplayerServer().overworld()).debugVehicle(e));
            });
        }
    }

    static void build(ServerLevel level, ServerPlayer player, int parkZ) {
        Garage.car(new Garage.Yard(level, player, RIDES.get(0).x(), parkZ));
        Garage.helicopter(new Garage.Yard(level, player, RIDES.get(1).x(), parkZ));
        Garage.airplane(new Garage.Yard(level, player, RIDES.get(2).x(), parkZ));
        Garage.airship(new Garage.Yard(level, player, RIDES.get(3).x(), parkZ));
        Garage.jeep(new Garage.Yard(level, player, RIDES.get(4).x(), parkZ));
        Garage.geared(new Garage.Yard(level, player, RIDES.get(5).x(), parkZ));
        Garage.monster(new Garage.Yard(level, player, RIDES.get(6).x(), parkZ));
        Garage.hauler(new Garage.Yard(level, player, RIDES.get(7).x(), parkZ));
        Garage.driveshaft(new Garage.Yard(level, player, RIDES.get(8).x(), parkZ));
        Garage.dry(new Garage.Yard(level, player, RIDES.get(9).x(), parkZ));
        Garage.built(new Garage.Yard(level, player, RIDES.get(10).x(), parkZ));
        Garage.electric(new Garage.Yard(level, player, RIDES.get(11).x(), parkZ));
        Garage.cart(new Garage.Yard(level, player, RIDES.get(12).x(), parkZ));
        Garage.roadster(new Garage.Yard(level, player, RIDES.get(13).x(), parkZ));
        Garage.pickup(new Garage.Yard(level, player, RIDES.get(14).x(), parkZ));
        Garage.truck(new Garage.Yard(level, player, RIDES.get(15).x(), parkZ));
        Garage.mining(new Garage.Yard(level, player, RIDES.get(16).x(), parkZ), true);
        Garage.mining(new Garage.Yard(level, player, RIDES.get(17).x(), parkZ), false);
        Garage.generator(new Garage.Yard(level, player, RIDES.get(18).x(), parkZ));
        Garage.boat(new Garage.Yard(level, player, RIDES.get(19).x(), parkZ), true);
        Garage.overloaded(new Garage.Yard(level, player, RIDES.get(20).x(), parkZ));
        Garage.ship(new Garage.Yard(level, player, RIDES.get(21).x(), parkZ));
        Garage.submarine(new Garage.Yard(level, player, RIDES.get(22).x(), parkZ));
        Garage.twin(new Garage.Yard(level, player, RIDES.get(23).x(), parkZ + 1));
        Garage.jet(new Garage.Yard(level, player, RIDES.get(24).x(), parkZ + 1));
        Garage.freighter(new Garage.Yard(level, player, RIDES.get(25).x(), parkZ + 3));
        Garage.craft(new Garage.Yard(level, player, RIDES.get(26).x(), parkZ + 2), new BlockPos(RIDES.get(26).x() + 300, GROUND, parkZ + 900));
        Garage.freightCraft(new Garage.Yard(level, player, RIDES.get(27).x(), parkZ + 2));
        Garage.tractor(new Garage.Yard(level, player, RIDES.get(28).x(), parkZ));
        Garage.sagging(new Garage.Yard(level, player, RIDES.get(29).x(), parkZ));
        Garage.sprung(new Garage.Yard(level, player, RIDES.get(30).x(), parkZ), Damper.REINFORCED);
        Garage.sprung(new Garage.Yard(level, player, RIDES.get(31).x(), parkZ), null);
        Garage.bogie(new Garage.Yard(level, player, RIDES.get(32).x(), parkZ));
        Garage.airbags(new Garage.Yard(level, player, RIDES.get(33).x(), parkZ));
        Garage.bogged(new Garage.Yard(level, player, RIDES.get(34).x(), parkZ));
        Garage.bogged(new Garage.Yard(level, player, RIDES.get(35).x(), parkZ));
        Garage.fourByFour(new Garage.Yard(level, player, RIDES.get(36).x(), parkZ));
        Garage.braked(new Garage.Yard(level, player, RIDES.get(37).x(), parkZ));
        Garage.crawler(new Garage.Yard(level, player, RIDES.get(38).x(), parkZ));
        Garage.twinTracks(new Garage.Yard(level, player, RIDES.get(39).x(), parkZ));
        Garage.loader(new Garage.Yard(level, player, RIDES.get(40).x(), parkZ));
        Garage.crane(new Garage.Yard(level, player, RIDES.get(41).x(), parkZ));
        Garage.excavator(new Garage.Yard(level, player, RIDES.get(42).x(), parkZ));
        Garage.tipper(new Garage.Yard(level, player, RIDES.get(43).x(), parkZ));
        String[] bases = {"car", "truck", "tractor", "compact", "industrial", "mining"};
        for (int i = 0; i < bases.length; i++) {
            Garage.bare(new Garage.Yard(level, player, RIDES.get(44 + i).x(), parkZ), bases[i]);
        }
        Garage.dressed(new Garage.Yard(level, player, RIDES.get(50).x(), parkZ));
        Garage.excavator(new Garage.Yard(level, player, RIDES.get(51).x(), parkZ), true, false);
        Garage.shapedTwin(new Garage.Yard(level, player, RIDES.get(52).x(), parkZ + 1), false);
        Garage.rotorcraft(new Garage.Yard(level, player, RIDES.get(53).x(), parkZ), true);
        Garage.rotorcraft(new Garage.Yard(level, player, RIDES.get(54).x(), parkZ), false);
        Garage.shapedTwin(new Garage.Yard(level, player, RIDES.get(55).x(), parkZ + 1), true);
        Garage.ship(new Garage.Yard(level, player, RIDES.get(56).x(), parkZ), true);
        Garage.heavyLift(new Garage.Yard(level, player, RIDES.get(57).x(), parkZ));
        Garage.pieces(new Garage.Yard(level, player, RIDES.get(RIDES.size() - 1).x(), parkZ));
        Shelf.build(level);
        Shelf.parts(level, player);
    }
}
