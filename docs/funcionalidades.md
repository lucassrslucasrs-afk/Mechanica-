# Funcionalidades

"No jogo" quer dizer que há blocos, itens e receitas, e que o código está ligado ao Minecraft. Testes automáticos dentro do jogo confirmam os blocos, a prensa, a esteira, o contêiner, os baús, uma troca com aldeão e a montagem de estruturas. **O resto ainda não foi confirmado jogando.**

## No jogo
| Área | O que há |
|---|---|
| Energia | manivela, roda de água pequena (3 kW) e grande (9 kW), motor a combustão, eixos, engrenagens, polias com correia ou corrente, cardã com barras de 5, 10 e 15 blocos, Eixo de Curva, inversor, embreagem, variador de 16 marchas; motores de veículo de 100, 300 e 900 kW; motores montados por peças, de 120, 400 e 1200 kW, com radiadores e desgaste; rodas de 1 a 3 blocos com suspensão |
| Fluidos | cano, válvula com redstone, bomba movida a eixo; liga reservatórios e tanques de outros mods |
| Vapor | caldeira, cano de vapor, turbina, condensador |
| Processamento | britador, triturador, moedor, prensa, misturador, separador, compactador |
| Metalurgia | fundição, mesa de moldagem, forno de tratamento; aço, aço temperado, liga vermelha |
| Usinagem | serra, torno, furadeira, fresadora, montadora; 41 operações |
| Máquinas grandes | motor e processador modulares, com seis tipos de módulo |
| Automação | sensor, acionador, módulo lógico, controlador programado em livro, painel com gráficos |
| Eletricidade | gerador, cabo, motor, baterias, transformador, disjuntor, fusível, lâmpada |
| Calor | aquecedor elétrico, condutor de calor |
| Física | núcleo de física e cola forte: soltam no mundo qualquer conjunto de blocos; pegar, erguer e empurrar corpos com a mão; mancal giratório e pistão de rosca: giram ou empurram o que estiver colado, movidos por eixo |
| Veículos | carro com motor, eixos, engrenagens e direção ligados peça por peça; helicóptero, avião e dirigível com hélices ligadas ao motor por eixo e asas móveis ligadas ao painel por barras |
| Barcos e navios | casco que boia pelo que desloca, enche e afunda se passar da borda; porão seco para andar; hélice, leme e eixo vedado: `veiculos.md` |
| Chassis e pneus | 6 chassis com limite de carga, que entortam se passar dele; 15 pneus com aderência por terreno, limites e desgaste: `veiculos.md` |
| Suspensão | 8 arquiteturas, 7 molas, 5 amortecedores e suspensão a ar com compressor: `veiculos.md` |
| Transmissão, direção e freios | 4 transmissões, 3 caixas fixas, 3 diferenciais, 2 caixas entre eixos, 3 peças de direção e 6 freios: `veiculos.md` |
| Esteiras | 6 rodas de esteira, 9 esteiras, estrutura e diferencial próprio; viram por diferença de velocidade e giram no lugar: `veiculos.md` |
| Articulações | articulação de chassi que o volante dobra, junta de braço e base giratória, com quatro pares de teclas: `veiculos.md` |
| Hidráulica | bomba, reservatório, mangueira, distribuidor, válvula, filtro, cilindro, motor, direção e suspensão a óleo; caçamba que cava: `veiculos.md` |
| Caminhões | até 64 blocos de comprimento, caixa de 7 marchas, vários eixos, carga que pesa e gerador a bordo: `veiculos.md` |
| Carroceria | lataria pintada com corante, para-brisa, faróis que iluminam o caminho, buzina e porta-malas que abre com o veículo montado: `veiculos.md` |
| Logística | esteira, elevador, calha, classificador, desvio, carregador, expedidor, posto |
| Armazenamento | contêiner, caixa a granel, reservatório, central de armazém |
| Gestão | mesa de produção com gargalos e estoque |
| Oficina | ficha do veículo antes de montar, troca de peças, projetos salvos e seis chassis prontos: `veiculos.md` |
| Progressão | 43 tecnologias, da força mecânica às naves |
| Mundo | peças em 15 tipos de baú, 8 trocas com aldeões |
| Multijogador | carona, corpos pesados erguidos por duas pessoas, permissões por dono ou equipe, também nos veículos: `jogar-junto.md` |
| Outros mods | receitas no JEI; respeita terrenos protegidos |
| Submarinos | casco fechado, lastro que segura a profundidade, escotilha, janelas e motor elétrico: `veiculos.md` |
| Aviões | trem de pouso que se recolhe, flapes, bimotores, voo reto e pouso com ajuda: `veiculos.md` |
| Jatos | motor a jato e turbofan montados por peças, tanque de combustível, reversor e aviões de carga: `veiculos.md` |
| Naves | propulsores de plasma, giroscópio, reator, bateria de cristal e piloto automático: `veiculos.md` |
| Aprender | manual com 42 lições em 3D, no livro ou na tecla `H`: `manual.md` |
| Consultar | catálogo com uma página por item, peça em 3D e exemplos: Shift+H ou o botão Catálogo do manual |
| Entregas | quadro de contratos, pedidos de aldeões, caixotes de 300 a 2600 kg e jazidas de carvão, cobre e ferro: `entregas.md` |
| Sons e efeitos | 34 sons próprios, fumaça, vapor, faíscas, lascas e terra levantada, que seguem o trabalho das máquinas: `sons-e-efeitos.md` |
| Consulta | `/mechanica recipe [item]` |

## Só para teste, por comando de administrador
`/mechanica structure` monta qualquer estrutura, e `structure kit` põe peças invisíveis num veículo.

## Só o cálculo, sem blocos no jogo
Prontos e testados fora do Minecraft, mas **o jogador não tem como usar**:

- resistência estrutural dos blocos.

## Não existe
Esteira inclinada; integração com JEI ou EMI.
