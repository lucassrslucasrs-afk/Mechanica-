# Fluidos e vapor

Um balde vale 40 litros; o reservatório de um metro guarda 16.

## Fluidos
- **Cano:** liga-se sozinho a canos, bombas, válvulas, reservatórios e tanques de outros mods. Clique para ver fluido e vazão. Um fluido por vez em cada conjunto.
- **Sem bomba**, o líquido só desce ou iguala os níveis.
- **Bomba:** empurra para a frente; o eixo entra por qualquer um dos outros quatro lados. A pressão cresce com o quadrado da rotação: 35 bar a 240 RPM. Até 150 mB/s. Com a boca de trás em água ou lava, puxa do mundo. Parada, não deixa passar.
- **Válvula:** clique abre e fecha. Redstone fecha aos poucos: sinal 15 fecha tudo. Aceita controladores.

## Vapor
1. **Caldeira:** ponha um balde de água (só com ela sem pressão) e combustível. Chega a 25 bar em cerca de um minuto e meio. Água por canos nos lados sem fogo; vapor por cima.
2. **Cano de vapor** de cima da caldeira até cima da **turbina**. O eixo sai por trás.
3. Embaixo da turbina, encostado ou por cano de vapor, um **condensador** transforma o escape em água e aumenta a potência. Encoste água nele: cada lado molhado esfria mais. Sem condensador, o escape vai para o ar.
4. Uma **bomba** repõe a água da caldeira, de um reservatório ou do próprio condensador.

| | Potência | Combustível queimado |
|---|---|---|
| Motor pequeno | até 15 kW | 50 kW |
| Turbina soltando no ar | cerca de 39 kW | 300 kW |
| Turbina com condensador molhado | cerca de 49 kW | 340 kW |

O vapor dá mais força num espaço menor, mas gasta mais combustível por kW. Várias caldeiras e turbinas podem dividir a mesma linha.

Sem carga, a turbina para em 300 RPM. Agachado, com a mão vazia, você a liga e desliga; redstone fecha o vapor.

No código: `PipeGrid` e `PipeRun` montam a rede de pressão (`FluidNetwork`) a cada 4 ticks; `Boiler`, `SteamEngine` e `Condenser` são a usina sem Minecraft.
