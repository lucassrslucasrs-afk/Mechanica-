# Relatório — Módulo 48 (Integração com inventários vanilla)

Sem blocos novos: os que já existiam passaram a conversar com os do jogo.

## Entregue
| Item do plano | Situação |
|---|---|
| Baús, barris | já recebiam e entregavam; agora entram no armazém |
| Funis | já funcionavam nas máquinas; agora também embaixo da esteira |
| Dispensers | colocam os blocos de armazenamento com o conteúdo |
| Droppers | entregam pela interface padrão, sem código próprio |
| Outros inventários | vagonetes e barcos com baú; caixas de shulker; outros mods |
| Interfaces adequadas, sem mexer em blocos vanilla | capabilities do NeoForge, tag de bloco e registro de dispenser do jogo |

Comparadores passaram a ler todas as máquinas e a logística.

## Verificado (executado)
- 581 testes com shim mínimo de JUnit e substituto da JOML: 581/581 (3 novos): baú duplo contado uma vez, escala do comparador, retirada da esteira.
- **Ensaio do armazém** com a classe real e pilhas simuladas, fora do projeto: 4 mil armazéns sorteados, 80 mil inserções. O simulado sempre bateu com o real, e nem guardar, nem tirar, nem organizar perdeu ou criou itens.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Toda a tabela de compatibilidade em jogo: ela descreve como as interfaces do NeoForge funcionam, não um teste feito.

## Limitações
- Funil embaixo da esteira tira tudo o que alcança, sem filtro.
- Vagonetes em movimento podem passar sem ser atendidos.
- Blocos de mods que não usam a interface padrão não são vistos.
