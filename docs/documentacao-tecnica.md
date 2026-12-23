# Documentação técnica

## Regra principal
A física e a lógica não conhecem o Minecraft e são testadas sem ele. Os pacotes chamados `minecraft` ligam a lógica ao jogo.

| Pacote | Conteúdo |
|---|---|
| `api` | contratos: redes, máquinas, sensores, atuadores |
| `physics` | matemática, corpos rígidos, colisão, aerodinâmica, propulsão |
| `mechanical`, `electrical`, `thermal`, `fluid` | redes de cada tipo de energia |
| `materials` | propriedades, resistência, desgaste |
| `industrial` | motores, processamento, metalurgia, usinagem, máquinas modulares |
| `automation` | sensores, atuadores, lógica, programas, painéis |
| `storage` | transporte, armazenamento, abastecimento |
| `structures` | seleção, montagem, física e pilotagem de estruturas |
| `world` | permissões e comércio |
| `data`, `network`, `config` | salvamento, pacotes, opções |
| `client` | telas e desenho; nunca citado pelo resto |
| `gametest` | testes dentro do jogo, fora do JAR |

Unidades internas: SI (metro, quilo, segundo, kelvin, joule, watt). Um tick são 0,05 s.

## Um tick
1. Cada máquina lê a rotação do eixo, trabalha e diz quanto pesa.
2. No fim do tick, a rede mecânica calcula as novas rotações.
3. As estruturas móveis avançam, com teto de tempo.

## Dados mudáveis por datapack
| Pasta em `data/<nome>/` | O quê |
|---|---|
| `mechanica/material` | materiais |
| `mechanica/process` | processamento |
| `mechanica/machining`, `cutting_tool` | usinagem |
| `mechanica/charge`, `alloy`, `casting`, `heat_treatment` | metalurgia |
| `recipe`, `advancement`, `loot_table`, `loot_modifiers` | como no jogo |

## Salvamento
Blocos herdam de `PersistentBlockEntity`: versão nos dados, migração e cópia preservada se a leitura falhar. Redes não são salvas; são refeitas ao carregar.

Cada módulo tem um documento `docs/modulo-NN-*.md` com fórmulas e decisões.
