# Relatório — Módulo 11 (Matemática mecânica) — início da Etapa 03

## Entregue
`Integrators`, `AngularMath`, `Frame`, `MathUtil` em `physics.math`, sobre JOML (decisão e convenções em `docs/modulo-11-matematica.md`); `testImplementation` do JOML no `build.gradle`.

## Verificado (executado)
- Baixei o JAR do JOML 1.10.5 (e 1.10.8) e compilei/testei de verdade contra ele: `javac 21 -Xlint:all` sem avisos.
- 97 testes (Módulos 01–11) com shim mínimo de JUnit: 97/97 com JOML 1.10.5 e com 1.10.8. Novos (19): RK4 de 4ª ordem (ordem observada ≈ 4) e Verlet de 2ª ordem (≈ 2); energia do oscilador limitada (Verlet e Euler semi-implícito); integração de orientação contra a rotação analítica (mundo e corpo, e a diferença entre elas importa); 1 volta a 60 RPM em 100 000 passos volta à origem e mantém norma 1; ida e volta da velocidade angular (inclui caminho mais curto com −q); velocidade de ponto; validação de inércia (positiva, desigualdade triangular); inércia no mundo (esfera invariante; giro de 90° troca eixos); torque numa esfera; **pião assimétrico livre integrado por RK4 por 20 s conserva momento angular e energia (1e-8)**; referenciais (rotação, inverso, composição, cópia imutável).
- Achado por teste: `Quaterniond.integrate` do JOML aproxima seno/cosseno por série em rotações minúsculas por passo; meu primeiro teste exigia 1e-12 e falhou (erro ≈ 5e-11). Ajustei a tolerância para 1e-9 e corrigi a documentação, que afirmava erroneamente "exato".
- Também errei duas vezes o uso de `Quaterniond.length()`, que não existe nessa versão do JOML; corrigido.

## NÃO verificado
- Dependência do JOML no classpath principal do Gradle/MDG (assumido via Minecraft) e a versão exata embutida no 1.21.1.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Sem integração de rotação de ordem superior em quaternions (só mapa exponencial por passo, ordem 1 em ω variável).
- Sem solver de corpo rígido completo (Módulo 28) nem de colisões.
- `Frame` não modela escala nem espelhamento.
- Determinismo entre plataformas depende de `Math.sin/cos` do Java; como a física é autoritativa no servidor, não é um problema de multiplayer, mas dificulta replays bit-a-bit.
