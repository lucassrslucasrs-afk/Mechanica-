# Jogar junto

## O que muda com mais gente
- **Carona:** qualquer assento sem painel ao lado é de passageiro.
- **Em pé em cima:** quem fica de pé num veículo que anda vai junto, e os outros o veem parado no lugar certo.
- **Duas pessoas erguem o dobro.** Uma sozinha ergue até uns 200 kg; duas seguram uma viga de até 400 kg, cada uma num lado.
- **O piloto saiu do jogo:** os comandos voltam ao neutro, o veículo para sozinho e quem estava de carona continua a bordo. Ao voltar, o piloto aparece perto de onde saiu.
- **Rede ruim:** o jogo espera um pouco mais para mostrar os veículos, e o movimento continua liso.

## Permissões
Em `mechanica-server.toml`, `machineAccess` vale também para o que está montado:

| Valor | Quem pilota, segura, solta e desmonta |
|---|---|
| `OPEN` (padrão) | todos |
| `TEAM` | o dono e a equipe dele |
| `OWNER` | só o dono |

O dono de um veículo, para pilotar, é quem colocou o painel de comando. Carona é livre.

**Terrenos protegidos:** montar e desmontar perguntam aos outros mods, como se o jogador quebrasse ou colocasse um bloco em cada chunk. Se o mod de terrenos proíbe, nada sai do lugar. Mancais, pistões e núcleos ligados por redstone não perguntam.

## Muitos veículos
Medidas num computador emprestado do GitHub, sem placa de vídeo, com o servidor e dois jogos ao mesmo tempo. Num computador comum os números são melhores; o que vale é a comparação.

| Carros andando ao mesmo tempo | Tempo da física em dia |
|---|---|
| 10 | 100% |
| 25 | 100% |
| 50 | 99% |
| 100 | 95%: um pouco de câmera lenta |
| 20 escavadeiras de esteira, com os 100 carros parados ao lado | 92% |

Parados e desligados, veículos quase não custam: os 100 carros deixam o tick em 12,6 ms, e somar as 20 escavadeiras paradas leva a 12,7 ms. As mesmas 20 andando somam uns 3 ms.

| 100 carros à vista | Antes | Agora |
|---|---|---|
| Quadros por segundo, sem placa de vídeo | 6 a 8 | 9 a 17 |

O que mudou: as faces de cada bloco são escolhidas uma vez, e não a cada quadro; as que estão de costas ou finas demais para aparecer ficam de fora; e a física guarda o terreno já lido.

Se o servidor não dá conta, os veículos ficam em câmera lenta em vez de travar o jogo. `tickBudgetMillis` dá mais tempo a eles; o padrão passou de 10 para 20. Mundos que já existem mantêm o valor antigo: troque no arquivo.

## Outros mods
Testado com todos estes ao mesmo tempo, em dois jogos e num servidor: Create 6.0.10, JEI 19.76, Jade 15.10, Sodium 0.8.15, Lithium 0.15.4, ModernFix 5.29, FerriteCore 7.0.3 e Open Parties and Claims 0.34.

- **JEI:** mostra as receitas de todas as máquinas, da mesa de moldagem e do forno de tratamento. O que vai ao cadinho e as ligas ainda não aparecem.
- **Create:** convive, mas não se liga: os eixos de um não giram os do outro.
- **Iris (sombras):** não testado.

## Para quem mexe no código
`.github/scripts/duo.sh` liga um servidor e dois jogos, com teclas simuladas, e mede o que cada um vê. Roda num envio com `[dupla]` na mensagem; com `[mods]`, junto com os mods acima.
