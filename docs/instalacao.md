# Instalação

## Baixar pronto
Em **Releases**, na página do projeto no GitHub, baixe o arquivo `.jar` da versão mais nova.

## Gerar o JAR
**Pelo GitHub:** envie o projeto a um repositório. Em **Actions**, espere a execução terminar e baixe `mechanica` em **Artifacts**.

**No computador:** instale o Java 21 (JDK) e, na pasta do projeto, rode:

- Windows: `gradlew.bat build`
- Linux e macOS: `./gradlew build`

A primeira vez demora, porque baixa o Minecraft e o NeoForge. O arquivo fica em `build/libs/mechanica-0.10.0-beta.1.jar`.

## Instalar
1. Instale o NeoForge **21.1.265** ou mais novo da série 21.1, para Minecraft **1.21.1**.
2. Copie o JAR para a pasta `mods`.
3. Num servidor, copie também para o servidor. Todos os jogadores precisam do mod.

Faça uma cópia do mundo antes: é uma versão beta.

## Dependências
Só Minecraft e NeoForge. Nenhum outro mod.

## Configurar
Em **Mods > Mechanica > Config**, ou nos arquivos:

| Arquivo | Conteúdo |
|---|---|
| `mechanica-client.toml` | tela de cada jogador |
| `mechanica-server.toml` | mundo: limites, dificuldade, permissões |
| `mechanica-common.toml` | registro detalhado |

## Remover
Sem o mod, os blocos e itens dele somem do mundo ao abrir. Desmonte antes as estruturas móveis: os blocos delas, inclusive os do jogo, ficam guardados pelo mod.
