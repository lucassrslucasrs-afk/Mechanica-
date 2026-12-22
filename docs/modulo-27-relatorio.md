# Relatório — Módulo 27 (Montagem e desmontagem)

## Entregue
- `structures.assembly`: `QuarterTurn`, `StructureWorld`, `AssembledStructure`, `AssemblyResult`, `DisassemblyResult`, `StructureAssembler`.
- `structures.minecraft`: `BlockSnapshot`, `LevelStructureWorld`, `StructureNbt`.

Modelo: `docs/modulo-27-montagem.md`. Dependências: Módulos 04 e 26.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge e sem JOML.
- 333 testes com shim mínimo de JUnit: 333/333 (11 novos), sobre um mundo falso com inventários:
  - ida e volta idêntica; estrutura não pode ser colocada duas vezes; giro de posições, lados, apoios e colas; obstáculos; prévia desatualizada; conteúdo alterado durante a viagem;
  - uma falha forçada em **cada** operação da montagem e da desmontagem, de quatro tipos (antes, no meio, depois e recusa): o mundo volta exatamente como era;
  - 20 000 sequências com várias falhas, inclusive durante o desfazer: nenhum bloco ou item perdido ou duplicado;
  - erro ao avisar vizinhos.
- **Duplicação achada por teste e corrigida**: um erro logo após recolocar um bloco deixava-o no mundo e na estrutura ao mesmo tempo.
- Classes de `structures.minecraft`: só sintaxe e tipos, contra stubs escritos de memória.

## NÃO verificado — importante
- **Nada disso rodou no Minecraft.** Os testes provam a lógica, não o comportamento de `LevelStructureWorld` com baús, fornalhas e máquinas reais.
- `StructureNbt` não foi executado (depende do NBT do jogo).
- Build real com NeoForge, pendente desde o Módulo 01.
- 24 testes anteriores que usam JOML não rodaram nesta sessão (código não alterado).

Antes de usar em um mundo com valor: testar em mundo novo com baú simples e duplo, fornalha acesa, estante com livro, funil, barril de loot não aberto e bloco alagado.

## Limitações
- Se o jogo fechar à força entre o salvamento do chunk e o da estrutura, blocos podem sumir ou duplicar. O Minecraft tem o mesmo risco com entidades; a mitigação fica para o Módulo 30, junto com o salvamento da entidade.
- Quadros, molduras, carrinhos e outras entidades não vão junto.
- Ticks agendados (redstone em andamento) são perdidos.
- Block entities de outros mods que guardam coordenadas absolutas podem não funcionar após a mudança; as que não se deixam esvaziar dependem só da retirada da block entity.
- Entidades no destino não impedem a desmontagem.
- Sem item, comando ou entidade que use a montagem: Módulos 28 a 30.
