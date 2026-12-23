# Relatório — Módulo 57 (Segurança e integridade dos dados)

## Entregue
| Item do plano | Onde |
|---|---|
| Validação de pacotes, de operações | `PacketGuard`, permissões do Módulo 56 |
| Dados inválidos, inventários | tamanho e quantidade conferidos ao ler |
| Duplicação de itens | leitura parcial descartada |
| Salvamento consistente, recuperação | cópia de segurança das estruturas; bloco ilegível protegido |

## Verificado (executado)
- 634 testes com shim mínimo de JUnit e substituto da JOML: 634/634 (10 novos).
- 11 tipos de estado salvo, 20 mil leituras cada com valores absurdos (infinito, negativo, texto inventado): sempre um estado válido ou uma recusa com o erro certo.
- 20 mil programas de controlador embaralhados: nenhum trava.
- Caixa a granel: 200 mil operações, nenhum item criado ou perdido.
- Arquivo cortado ou com um bit trocado, 200 casos: todos detectados e recuperados.
- Enchente de 100 mil pedidos em 10 s: menos de 80 atendidos; o uso normal nunca é limitado.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real.
- A correção da duplicação foi conferida lendo o código. O teste de verdade exige corromper um bloco salvo e abrir o mundo.
- Queda real de energia durante o salvamento.

## Limitações
- Se o servidor cair entre o salvamento de dois chunks vizinhos, um item que passava de um para o outro pode sumir ou aparecer duas vezes. O jogo tem o mesmo limite com funis.
- Itens de um mod removido somem do inventário ao abrir o mundo, como nos baús do jogo.
- A cópia de segurança cobre as estruturas móveis. Os blocos comuns ficam nos arquivos do jogo: faça cópias do mundo.
- Se a gravação do jogo for feita em segundo plano, a cópia pode ficar um salvamento atrás.
