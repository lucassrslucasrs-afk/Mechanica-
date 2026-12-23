# Relatório — Módulo 32 (Aerodinâmica)

Feito a pedido do usuário antes da aprovação da Etapa 06 no jogo.

## Entregue
`Airfoil`, `LiftingSurface`, `BodyDrag`, `StabilityAnalysis`. Configuração `structureWeightPercent`, aplicada em `StructureManager`, que também passou a aplicar o arrasto.

Dependências: Módulos 03, 28, 30 e 31.

## Verificado (executado)
- 429 testes com shim mínimo de JUnit e substituto da JOML: 429/429 (10 novos): sustentação linear e estol; continuidade em 360°; direção e módulo da força; vento de frente igual a movimento; silhueta; velocidade terminal; arrasto nunca cria energia e freia a rotação; análise de estabilidade; planador que se acomoda, sofre uma rajada e volta ao mesmo planeio; versão sem cauda que capota; entradas inválidas.
- Medição informal: ≈ 2 µs por estrutura e tick, com 96 painéis.
- Alterações em `StructureManager` e `ServerConfig`: `StructureManager` só com sintaxe e tipos, contra stubs; `ServerConfig` não foi compilado.

## NÃO verificado
- Build e execução com o NeoForge real.
- Nenhuma asa existe no jogo: hoje só o arrasto dos blocos atua.

## Limitações
- Sem interferência entre superfícies (a esteira da asa sobre a cauda), efeito solo ou compressibilidade.
- A silhueta ignora a forma do bloco: laje e escada contam como bloco inteiro.
- Um corpo de blocos sozinho não gera sustentação própria, só pressão nas faces.
- Os coeficientes são representativos, sem fonte citável conferida.
