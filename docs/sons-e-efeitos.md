# Sons, fumaça e faíscas

Todos os sons são do mod, feitos por cálculo, sem gravação de outros jogos. Nada toca nem solta fumaça parado: o que se ouve e vê segue o que a peça está fazendo.

## O que faz barulho
| Peça | Som | Muda com |
|---|---|---|
| Motores de veículo | um para cada tamanho; o pesado é mais grave | força e rotação |
| Hélices | sopro das pás | velocidade da ponta das pás |
| Motor a jato | rugido com assobio, e fumaça na saída | força do motor |
| Propulsor de plasma | zumbido, com chama azul no bocal | força |
| Hélice de barco | água batida, com bolhas e espuma | rotação |
| Rodas | pneu rolando | velocidade; no ar, silêncio |
| Motor a combustível, turbina, gerador, motor elétrico, bomba | próprio de cada um | rotação do eixo |
| Engrenagens, Eixo de Curva, inversor, variador, pistão de rosca | dentes batendo, baixinho | rotação do eixo |
| Britador, triturador, moedor | pedra quebrando | só trabalhando |
| Serra, torno, furadeira, fresadora | corte | só trabalhando |
| Misturador, separador, esteiras | próprio de cada um | só trabalhando |
| Prensa, compactador, montadora, carregador | uma batida por curso, junto com o desenho | ritmo da máquina |

Também têm som: partida e parada do motor, troca de marcha, embreagem, disjuntor, curto, vapor escapando, fornalha, prender e soltar peças, núcleo de física, e o baque do mancal ou do pistão no fim do curso. Motor sem carvão só faz um ruído de recusa.

## O que aparece
- **Fumaça** nas máquinas com fogo e no escapamento dos veículos: mais força, mais fumaça.
- **Faíscas** quando serra, torno, furadeira ou fresadora corta metal, e quando um fusível ou cabo queima.
- **Lascas** do próprio material em britadores, misturadores, serras e afins.
- **Vapor** quando a caldeira alivia a pressão, o condensador transborda ou a turbina trabalha sem condensador.
- **Terra** levantada pelas rodas, do bloco em que elas estão.

## Ajustes
Em *Mods > Mechanica > Configurar > Tela*:

- **Volume das máquinas:** de 0 a 1, para o barulho contínuo e as batidas. Os outros sons seguem o volume de blocos do jogo.
- **Fumaça e faíscas:** liga ou desliga.

As legendas do jogo mostram os nomes dos sons. Numa fábrica grande, só as máquinas mais próximas de cada tipo tocam, até três.

## Para quem mexe no código
`python3 tools/sound/build.py` refaz os arquivos (precisa de numpy e ffmpeg); as receitas estão em `tools/sound/sounds.py`. As partículas saem de `tools/art/particles.py`.
