# Relatório — Módulo 03 (Sistema de configurações)

## Entregue
- Três arquivos de config (ModConfigSpec): `mechanica-common.toml`, `mechanica-server.toml` (sincronizada com clientes pelo NeoForge), `mechanica-client.toml` (registrada só em `MechanicaClient`).
- Servidor: temperatura ambiente (°C, convertida para K), dificuldade, orçamento de tempo por tick, máximo de nós por rede, intervalo de simulação fora de alcance.
- Cliente: unidade de temperatura exibida, dicas detalhadas, distância de animação, opacidade do HUD. Tela de config automática (padrão do MDK).
- Comum: logs de depuração.
- `ConfigLimits`: ÚNICA fonte de mínimos/padrões/máximos (specs e validações usam os mesmos valores; faixa inconsistente falha na construção).
- `ServerSettings`: cópia imutável e validada (T > 0 K, faixas) para uso nos sistemas; `MechanicaConfig.serverSettings()` devolve padrões antes do carregamento.
- `Temperature` / `TemperatureDisplayUnit`: conversões centralizadas (interno em K).
- `SimulationDifficulty`: multiplicadores de desgaste/perdas (aproximações de gameplay; só escalam perdas, não criam energia).

## Verificado (executado)
- `javac 21 -Xlint:all` em tudo que não depende do Minecraft: sem avisos.
- 14 testes (Módulos 01–03) com shim mínimo de JUnit: 14/14 passaram.

## NÃO verificado
- Compilação de `CommonConfig`, `ServerConfig`, `MechanicaConfig`, `ClientConfig`, `MechanicaClient`, `Mechanica` (dependem do NeoForge).
- Geração dos .toml, aplicação dos limites pelo NeoForge, sincronização de servidor, tela de config, ausência de carga da ClientConfig em servidor dedicado.
- Módulos 01 e 02 também seguem sem build real.

## APIs a confirmar no primeiro build
- `ModConfigSpec.Builder#push/pop/defineEnum/defineInRange`, `ModContainer#registerConfig` (usadas no template oficial ou na doc: parte confirmada; `push/pop/defineEnum` não aparecem no template lido).
- `ModConfigSpec#isLoaded()` e `ModConfigEvent#getConfig().getSpec()`.
- Comportamento ao descarregar a config de servidor (o código captura `IllegalStateException` e volta aos padrões).

## Limitações
- Sem traduções das opções (a tela de config mostrará os nomes crus).
- Multiplicadores de dificuldade e limites de processamento são valores de gameplay a rebalancear no Módulo 54.
- Parâmetros físicos específicos (atrito, eficiências) NÃO são configuráveis de propósito: pertencem a dados de materiais/componentes.
- O teste `difficultyNeverCreatesEnergy` é fraco (só checa multiplicadores > 0); a conservação real será testada nos módulos de física/energia.
