# Módulo 52 — Recursos e materiais de fabricação

Os 31 itens de fabricação, cada um com um papel e uma função. Passar o mouse sobre qualquer um mostra os dois no jogo.

| Papel | Itens |
|---|---|
| Material básico | chapas de ferro e de cobre; pós de ferro, de cobre e de carvão |
| Combustível | serragem, briquete |
| Liga | aço, aço temperado, liga vermelha |
| Peça semiacabada | chapa de aço, haste, anel de rolamento, corpo de válvula |
| Peça mecânica | engrenagens de ferro e de aço, rolamento, válvula, estrutura de máquina |
| Componente elétrico | fio de cobre, bobina |
| Componente térmico | bico, **radiador** (novo) |
| Material avançado | engrenagem de precisão, pá de turbina |
| Ferramental | três moldes, três ferramentas de corte |

## O que mudou
- **Liga vermelha** não servia para nada. Agora é o condutor do módulo lógico, no lugar do redstone puro: ela conduz melhor que o cobre.
- **Radiador**, único item novo: quatro chapas de cobre e uma haste, na montadora. Substitui as bobinas do módulo de resfriamento, que era a única peça térmica feita com um componente elétrico.
- **Torno, furadeira e montadora** usam aço temperado em vez de chapa de cobre.

## Regra contra itens redundantes
`MaterialRoleTest` lê as receitas de verdade e recusa:
- um item sem uso (derreter de volta não conta);
- dois itens do mesmo papel usados exatamente nas mesmas coisas;
- um item sem papel, com dois papéis, ou sem texto.

## Compatibilidade
Os itens também entram nas tags comuns do NeoForge (`c:plates/iron`, `c:ingots/steel`, `c:gears/steel`, `c:dusts/iron`, `c:rods/steel`, `c:wires/copper` e outras), então máquinas de outros mods os reconhecem. As receitas do Mechanica continuam pedindo os itens do próprio mod, para que o aço de outro mod não pule a árvore.

## Arquitetura
- `materials.MaterialRole`: os papéis. Quem é o quê fica nas tags de item `mechanica:material/<papel>`.
- `client.materials.MaterialTooltips`: a dica na tela, só no cliente.
