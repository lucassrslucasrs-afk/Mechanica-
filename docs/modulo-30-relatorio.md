# Relatório — Módulo 30 (Renderização e integração com o mundo) — fecha a Etapa 06 em código

## Entregue
- `structures.sync`: `PoseInterpolator`, `PoseSender`, `DataParts`, `StepThrottle`, `StructureReplica`, `Rider`.
- `structures.recovery`: `StructureRecord`, `StructureRecovery`.
- `structures.entity`: `StructureEntity`, `StructureTracker`.
- `structures.minecraft`: `StructureManager`, `StructureSavedData`, `StructureNetwork`, `StructureCommands`, `StructureEvents`.
- `client.structure.StructureEntityRenderer`; tipo de entidade `mechanica:structure`; traduções.
- Ligação em `Mechanica` e `MechanicaClient`.

Modelo e roteiro de teste: `docs/modulo-30-mundo-render.md`. Dependências: Módulos 26 a 29.

## Verificado (executado)
- 406 testes com shim mínimo de JUnit e substituto da JOML: 406/406 (12 novos): suavização com atraso variável e 5 % de perda; servidor mudo; teleporte; economia de envio; divisão e remontagem de dados; orçamento; passageiro parado em relação ao convés por 60 m e 4 radianos de curva; 400 quedas simuladas com chunks salvos em momentos diferentes, cada bloco em um lugar só; confirmação após dois salvamentos.
- **Erro achado por teste e corrigido**: o passageiro escorregava aos poucos nas curvas.
- Todas as classes que usam Minecraft e NeoForge: só sintaxe e tipos, contra stubs escritos **de memória**. Isso pega erro de digitação, não método inexistente ou comportamento errado.

## NÃO verificado
**Nada deste módulo rodou no jogo.** Compilação com o NeoForge pendente desde o Módulo 01. Pelo critério do prompt, o módulo **não está aprovado** até compilar e passar no roteiro de teste. Pontos mais prováveis de erro na compilação: `EntityType.Builder`, `SavedData.Factory`, `StreamCodec`, eventos de tick, `loadWithComponents` e `renderSingleBlock`.

## Limitações
- O desenho refaz os blocos visíveis a cada quadro, sem malha em cache: estruturas grandes vão pesar na placa de vídeo. A malha em cache depende de testar no jogo e deve ser a primeira melhoria depois da compilação.
- Uma única luz para a estrutura inteira; blocos com desenho próprio animado podem aparecer parados.
- Em servidor dedicado, `allow-flight=true` é necessário: sem isso o jogo pode expulsar quem fica de pé numa estrutura.
- Não dá para interagir com os blocos montados (abrir baú, quebrar, sentar).
- A colisão do jogador é corrigida depois do movimento normal; contra uma estrutura muito rápida pode haver solavanco.
- Outros jogadores vistos sobre uma estrutura podem tremer.
- Depois de uma queda, um bloco recém-desmontado que o jogador já tinha quebrado pode voltar para a estrutura.

## Estado da Etapa 06
Código dos Módulos 26 a 30 escrito. O prompt manda não avançar se as estruturas móveis não estiverem funcionais, e isso só pode ser confirmado no jogo.
