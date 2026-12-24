# Relatório de testes — depois da 0.10.0-beta.1

| Verificação | Resultado |
|---|---|
| Testes de cálculo e integração | **726 de 726** |
| Texturas, modelos, textos, receitas | completos: nada faltando |
| Faces sobrepostas nos modelos (piscam no jogo) | havia 196; restaram **0** |
| Compilação com o NeoForge real | **passou** (21.1.265, Java 21) |
| Testes dentro do jogo (19) | **19 de 19** |
| Servidor dedicado novo, com o JAR: ligar, comandar, salvar e desligar, duas vezes | **passou**, sem erros do mod |
| Cliente do jogo: montar as cenas e fotografar | feito, em computador do GitHub, sem placa de vídeo |
| Aparência e movimento dos blocos | vistos em fotos seguidas |
| Carro de armação, com duas engrenagens, e carro de blocos comuns colados, com engrenagem reduzida e dois motores | dirigidos pelo teste automático: aceleram, viram e freiam; o reduzido parou nos 53 km/h, para um limite calculado de 54 |
| Helicóptero, avião e dirigível | com as hélices ligadas ao motor por eixo, juntas e engrenagens, e as superfícies do avião ligadas ao painel por barras; pilotados pelo teste automático, com as teclas; pouso do avião não visto |
| Núcleo de física: colar, soltar, cair de uma escada, sair do mundo, voltar e prender com um clique | visto em fotos, com um conjunto de 36 blocos |
| Pessoa jogando | **não executado** |
| Dois jogadores de verdade | **não executado** |

## Ainda não visto no jogo
Cola aplicada por uma pessoa com o mouse, desvirar um veículo com a tecla G, permissões com um segundo jogador, metal derretido só com calor elétrico, cabo derretido no mundo e controle por redstone das peças elétricas.

## Para completar
Execução de 23/12/2026: github.com/lucassrslucasrs-afk/Mechanica-/actions/runs/51468746359. O `build.yml` repete tudo a cada envio.

Falta abrir o jogo e jogar seguindo os roteiros dos módulos 55 e 56.
