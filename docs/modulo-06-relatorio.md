# Relatório — Módulo 06 (Registro de materiais)

## Decisões
- Materiais são um registry de DATAPACK (`mechanica:material`): configuráveis e substituíveis por datapacks sem tocar no código.
- Divisão com o Módulo 07: aqui ficam identidade, categoria, itens/tags vanilla que representam o material e um conjunto GENÉRICO de propriedades numéricas (chaves livres em minúsculas). As propriedades físicas padronizadas (densidade, dureza...) com unidades/escalas documentadas serão definidas no Módulo 07.
- Nenhum item novo é criado: os materiais referenciam itens vanilla (não duplica recursos).

## Entregue
- `MaterialCategory` (metal, alloy, mineral, gem, wood, fuel, composite), `SourceRef` (item ou `#tag`), `MaterialDefinition` (implementa `IMaterial`, validação, cópia imutável), `MaterialCodecs` (codec com validação ao carregar o datapack).
- Registro: `MechanicaRegistries.MATERIAL_KEY`, listener `DataPackRegistryEvent.NewRegistry`, acessor `materials(RegistryAccess)`.
- 8 materiais iniciais em `data/mechanica/mechanica/material/`: ferro, cobre, ouro, redstone, diamante, carvão, madeira, pedra (sem propriedades físicas ainda), com traduções en_us e pt_br.

## Verificado (executado)
- `javac 21 -Xlint:all` na parte sem Minecraft: sem avisos.
- 36 testes (Módulos 01–06) com shim mínimo de JUnit: 36/36 passaram. Novos: `SourceRef`, `MaterialDefinition` (erros, imutabilidade), categorias.
- Checagem em Python dos 8 JSON: categoria válida, fontes bem formadas, sem fonte repetida entre materiais, chaves de tradução presentes nos dois idiomas. Isso NÃO é um teste do repositório nem valida o carregamento real pelo jogo.

## NÃO verificado
- Compilação de `MaterialCodecs`, `MechanicaRegistries` e `MechanicaRegistration` (DFU/NeoForge) e tudo pendente dos Módulos 01–05.
- Carregamento real do datapack, caminho da pasta dos JSON, sincronização com o cliente.
- Que os ids de itens vanilla usados nos JSON existam em 1.21.1 (escolhidos de memória; itens inexistentes seriam ignorados ou apontados quando existir o índice item→material).

## APIs/convenções a confirmar no primeiro build
- `DataPackRegistryEvent.NewRegistry#dataPackRegistry(key, codec, networkCodec)`.
- Pasta de dados: `data/<ns>/mechanica/material/<id>.json` para registry `mechanica:material`.
- `Codec#validate`, `DataResult.error(Supplier)`, `Codec.unboundedMap`, `optionalFieldOf`, `RegistryAccess#registryOrThrow`.

## Limitações
- Ainda não existe índice item/tag -> material (será necessário para Módulos 09/37/38). Duplicidade de fontes ENTRE materiais só é detectada na checagem externa acima, não em tempo de execução.
- Propriedades físicas ausentes (Módulo 07). Ligas e componentes fabricados virão com as etapas seguintes.
- Valores de propriedades não têm faixa por chave enquanto o Módulo 07 não definir as chaves oficiais.
