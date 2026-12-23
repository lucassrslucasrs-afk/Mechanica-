# Guindaste e escavadeira

As duas trabalham com o eixo atrás, de 100 a 400 RPM. Um motor a carvão pequeno basta. O braço só anda com o eixo girando.

## Escavadeira
Cava uma cava quadrada **na frente e abaixo dela**, camada por camada. Com a caçamba cheia (6 blocos), volta e despeja em si mesma: 9 espaços. Clique com a mão vazia pega tudo; funis tiram por baixo.

| Armações de veículo no braço | Cava |
|---|---|
| nenhuma | 3 × 3, 4 de fundo |
| 1 | 5 × 5, 6 de fundo |
| 2 | 7 × 7, 8 de fundo |

- Clique com a armação para instalar.
- Tira o que uma picareta de ferro tira. Pula água, lava, blocos muito duros e tudo que guarda alguma coisa, como baús e máquinas.
- Chão duro demora mais. Ao terminar, descansa e olha a cava de novo a cada 5 segundos.

## Guindaste
Leva **blocos inteiros**, com tudo que há dentro.

1. Ponha a base e empilhe de 3 a 16 **armações de veículo** em cima: é o mastro. O alcance é a altura do mastro mais 4 blocos.
2. Com o **marcador de guindaste**, clique no guindaste, no bloco a pegar e na face onde colocar.
3. Sempre que houver um bloco no ponto de carga, ele o leva. No destino, empilha até 4.

Aguenta 2 toneladas; quanto mais pesado, mais devagar sobe. Não pega portas, camas, baús duplos nem tochas. Se você quebrar o guindaste com carga, ela volta para o ponto de carga.

Agachado, com a mão vazia, você liga e desliga qualquer uma das duas.

No código: `ExcavatorProgram` e `CraneProgram` decidem os passos, sem Minecraft; `ArmProgram` transforma energia em movimento; `ArmMachineBlockEntity` os liga ao mundo.
