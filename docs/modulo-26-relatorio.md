# Relatório — Módulo 26 (Detecção e seleção de estruturas) — início da Etapa 06

## Entregue
- `structures.selection`: `GridPos`, `GridBox`, `Mobility`, `StructureRole`, `BlockTraits`, `StructureView`, `Bond`, `SelectionMode`, `StructureLimits`, `SelectionRequest`, `SelectionIssue`, `StructureSelection` (implementa `IPhysicalBody`), `StructureSelector`.
- `structures.minecraft`: `StructureTags`, `LevelStructureView`; cinco tags de bloco; traduções.
- Em código anterior: `Face.opposite()` e três limites novos em `ConfigLimits`, `ServerSettings` e `ServerConfig`. O construtor antigo de `ServerSettings` continua valendo.

Modelo: `docs/modulo-26-selecao-estruturas.md`. Dependências: Módulos 02, 03 e 05.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge e sem JOML.
- 322 testes com shim mínimo de JUnit: 322/322 (15 novos): chassi sem levar o chão; casa encostada; exclusão e região; mesma estrutura a partir de qualquer bloco; construção de 216 mil blocos parando no limite com menos de 7 mil leituras; tamanho e massa; imóveis; cola; mancais; metades; apoiados; chunk descarregado sem ser lido; funções exigidas; água; mudança após a prévia; 300 mundos aleatórios contra uma segunda implementação; limites da configuração.
- Medição informal: 2197 blocos em ≈ 4 ms; 32 768 (limite máximo configurável) em ≈ 100 ms, o que passa de um tick.
- `LevelStructureView` e `StructureTags`: só sintaxe e tipos, contra stubs escritos de memória.

## NÃO verificado
- Build real com NeoForge, pendente desde o Módulo 01; em especial propriedades de bloco e nomes de classes usados em `LevelStructureView`, tags e a nova seção de configuração.
- 24 testes anteriores que usam JOML não rodaram nesta sessão (código não alterado).

## Limitações
- Não há item de seleção, cola nem contorno visual: a seleção existe só em código.
- A massa de cada bloco é recebida como função; a tabela a partir dos materiais fica para o Módulo 28.
- O apoio de blocos de outros mods é deduzido (o que o pistão destrói se apoia embaixo) e pode errar em casos incomuns.
- Só vizinhos por face; blocos em diagonal não se ligam.
- Seleções muito grandes rodam num tick só.
