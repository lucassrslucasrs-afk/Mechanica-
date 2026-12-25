# Transmissões

| Bloco | O que faz | Perda |
|---|---|---|
| Engrenagem de eixo | encosta em outra igual, lado a lado: gira ao contrário, na mesma velocidade | 2% |
| Engrenagem de eixo grande | encosta numa pequena, na diagonal | 2% |
| Polia | gira igual a outra polia ligada por correia (até 8 blocos) ou corrente (até 4) | 5% ou 2% |
| Eixo de Curva (antiga junta cardan) | leva o eixo para um ângulo reto, no mesmo bloco | 1% |
| Cardã | leva a rotação na diagonal até outro cardã, por uma barra | 1% a 2% |
| Inversor de rotação | a saída gira ao contrário | 3% |

- **Redutor:** motor na pequena, máquina na grande: metade da velocidade, quase o dobro do torque.
- **Multiplicador:** o contrário: o dobro da velocidade, metade do torque.
- Duas grandes não se encaixam. Um conjunto que peça dois sentidos para o mesmo eixo trava; clicar no eixo mostra isso.
- **Correia:** clique numa polia e depois na outra, no mesmo plano. Com correntes, gasta uma por bloco de distância. Agachado e com a mão vazia, você a recolhe.
- **Eixo de Curva:** agachado e com a mão vazia, clique para escolher outra saída.
- **Cardã:** prenda um em cada ponta de eixo, de costas para ela, e clique nos dois com uma barra. Cada um dobra até 60°, para qualquer lado: serve para eixos desalinhados e para mudar de direção. Agachado e com a mão vazia, você recolhe a barra.

| Barra | Alcance | Feita com |
|---|---|---|
| comum | 5 blocos | eixo e chapas de ferro |
| reforçada | 10 blocos | barra comum e chapas de aço |
| pesada | 15 blocos | barra reforçada e aço temperado |

- A barra recusa ligar se houver um bloco inteiro no caminho. Um bloco posto depois ela atravessa, como a correia.
- Funciona também em veículos: vai junto ao montar e gira de verdade.
- As receitas da polia e da correia aparecem com o processamento; as outras, com a logística, porque usam engrenagem de ferro fundida.

No código: `ShaftGrid` liga dentes (`Cog`), correias e barras (`BeltKind`, `DriveBar`); `Corner` dá o sentido da junta; `Transmission` aceita razão negativa.
