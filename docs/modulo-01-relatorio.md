# Relatório — Módulo 01 (Inicialização e estrutura principal)

## Entregue
- Projeto Gradle baseado no MDK oficial 1.21.1 (NeoForgeMDKs/MDK-1.21.1-ModDevGradle), com mod id `mechanica`, grupo `com.mechanica`.
- Versões fixadas conforme o plano: NeoForge 21.1.265, ModDevGradle 2.0.137, Java 21.
- `Mechanica` (entrada comum) e `MechanicaClient` (entrada exclusiva do cliente, `dist = CLIENT`).
- `SystemRegistry`: registro central de subsistemas, ordenação por dependência, inicialização isolada
  (falha desabilita o sistema e seus dependentes), erros de programação falham cedo (duplicado, ciclo, dependência ausente).
- Estrutura de pacotes com `package-info.java` por pacote.
- `neoforge.mods.toml` com metadados e dependências.
- Execuções (client, server, gameTestServer, data) herdadas do MDK.

## Verificação REALMENTE executada
- Compilação com `javac 21` das classes de `core/` (sem Minecraft): OK, sem avisos com `-Xlint:all`.
- 5 testes de `SystemRegistryTest` executados com um shim mínimo de JUnit (não o JUnit real): 5/5 passaram.

## NÃO executado (ambiente sem acesso ao Maven do NeoForge/Gradle)
- `./gradlew build`, `runClient`, `runServer`, `runData`, `test` com JUnit real.
- Compilação de `Mechanica.java` e `MechanicaClient.java` (dependem das APIs do NeoForge).
- Critérios de aceitação do módulo (cliente inicia, servidor dedicado inicia, mod na lista de mods) ainda PENDENTES.

## Pontos a validar no primeiro build
1. O template oficial atual usa NeoForge 21.1.268, MDG 2.0.150 e Gradle 9.2.1; o projeto mantém 21.1.265 e 2.0.137 (conforme o plano). Compatibilidade da combinação com o wrapper Gradle 9.2.1 não verificada.
2. `FMLEnvironment.dist` (em `Mechanica.commonSetup`) precisa existir com essa assinatura em 21.1.265.
3. Versão do JUnit (5.11.4) e resolução no Maven Central.
4. Parchment 2024.11.17 copiado do template.

## Limitações conhecidas
- Nenhum sistema registrado ainda (infraestrutura apenas). Sem blocos, itens, configs ou dados (Módulos 02-04).
- `gradle-wrapper.jar` copiado do MDK oficial; verifique o checksum se desejar.
