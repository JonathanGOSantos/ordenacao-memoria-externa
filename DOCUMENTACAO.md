# Trabalho Prático: Ordenação em Memória Externa

**Geração de Fitas Ordenadas com Quicksort (Mediana de Três) e Intercalação Balanceada k-Vias com Max-Heap**

- **Autor:** Jonathan Santos
- **Professor:** Prof. Daniel Conrado
- **Linguagem:** Java (OpenJDK 21)
- **Data:** 2 de dezembro de 2026

---

## 1. Introdução

Em sistemas modernos de *Web Analytics*, o volume de registros coletados diariamente — como URLs de páginas web e suas respectivas contagens de visitas — pode atingir dezenas ou centenas de gigabytes, ultrapassando com facilidade a capacidade da memória principal (RAM) disponível em um computador convencional. Quando o conjunto de dados não cabe integralmente em memória principal, algoritmos clássicos de ordenação interna tornam-se inviáveis ou sofrem severa degradação causada por paginação excessiva (*thrashing*) do sistema operacional.

O problema abordado neste trabalho consiste em ordenar um arquivo de texto contendo pares `<URL> <visitas>` em **ordem decrescente do número de visitas**, utilizando a **ordem alfabética crescente da URL** como critério de desempate, respeitando um limite rígido de $m$ entidades carregáveis simultaneamente em memória principal (parâmetro `NUM_ENTIDADES`). Além disso, por restrição do trabalho, nenhuma estrutura de dados de coleção da biblioteca padrão (como `List`, `Queue`, `Stack`, `Vector` ou `PriorityQueue`) foi utilizada no código de produção; todas as estruturas e algoritmos centrais foram implementados manualmente sobre vetores primitivos.

A solução empregada baseia-se na técnica clássica de **ordenação externa em duas fases**:

1. **Geração de Fitas Ordenadas (Fase 1):** lê blocos de até $m$ entidades, ordena cada bloco em memória principal via **Quicksort com escolha de pivô por Mediana de Três** e grava o resultado em arquivos auxiliares (`fita-n.txt`).
2. **Intercalação de Fitas (Fase 2):** combina as fitas ordenadas utilizando um **Max-Heap binário** para produzir o arquivo final ordenado.

Também foi implementado o **desafio opcional**, que permite restringir o número de fitas de entrada para um valor configurável $f \ge 2$ (mais uma fita auxiliar de saída), realizando $P(n) = \lceil \log_f(\lceil n/m \rceil) \rceil$ passadas de intercalação balanceada.

---

## 2. Método

Seguindo o princípio da divisão e conquista e da responsabilidade única, o sistema foi estruturado em classes Java concisas e desacopladas, cada uma encapsulando uma responsabilidade bem definida. O diagrama de classes e o diagrama de sequência abaixo apresentam a arquitetura e o fluxo de colaboração entre os módulos.

### 2.1 Diagrama de Classes

```mermaid
classDiagram
    class Main {
        +main(args: String[]) void
        -imprimirUso() void
        -imprimirResumo(r: ResultadoOrdenacao) void
    }

    class OrdenadorExterno {
        +ordenar(entrada: Path, saida: Path, numEntidades: int) ResultadoOrdenacao
        +ordenar(entrada: Path, saida: Path, numEntidades: int, numFitas: int) ResultadoOrdenacao
        -executarOrdenacao(...) ResultadoOrdenacao
        -limparDiretorio(diretorio: Path) void
    }

    class ResultadoOrdenacao {
        <<record>>
        +totalEntidades: long
        +quantidadeRodadas: int
        +quantidadeFitas: int
        +quantidadePassadas: int
        +metricasGeracao: Metricas
        +metricasIntercalacao: Metricas
        +metricasTotal: Metricas
    }

    class GeradorFitas {
        -diretorioFitas: Path
        -buffer: Entidade[]
        -escritores: BufferedWriter[]
        -metricas: Metricas
        -fitasGeradas: int
        -rodadasGeradas: int
        -totalEntidades: long
        +gerar(entrada: Path, dir: Path, m: int) GeradorFitas
        +gerar(entrada: Path, dir: Path, m: int, maxFitas: int) GeradorFitas
        +caminhoFita(dir: Path, numFita: int) Path
    }

    class IntercaladorFitas {
        -metricas: Metricas
        -quantidadePassadas: int
        +intercalar(dir: Path, k: int, saida: Path) IntercaladorFitas
        +intercalar(dir: Path, f: int, rodadas: int, m: int, saida: Path) IntercaladorFitas
        -executarPassada(dir: Path, numFitas: int, tamanhoBloco: long, dest: Path) int
        -redistribuirBlocos(origem: Path, dir: Path, numFitas: int, tamanhoBloco: long) void
    }

    class QuickSort {
        -entidades: Entidade[]
        -metricas: Metricas
        +ordenar(entidades: Entidade[], quantidade: int) Metricas
        -quicksort(inicio: int, fim: int) void
        -particionar(inicio: int, fim: int) int
        -trocar(entidades: Entidade[], a: int, b: int) void
    }

    class MaxHeap {
        -heap: NoHeap[]
        -metricas: Metricas
        -tamanho: int
        +inserir(no: NoHeap) void
        +extrairMax() NoHeap
        +estaVazio() boolean
        +estaCheio() boolean
        -subir(i: int) void
        -descer(i: int) void
    }

    class NoHeap {
        <<record>>
        +entidade: Entidade
        +indiceFita: int
        +compareTo(o: NoHeap) int
    }

    class Entidade {
        -url: String
        -visitas: long
        +deLinha(linha: String) Entidade
        +paraLinha() String
        +compareTo(o: Entidade) int
    }

    class Metricas {
        -comparacoes: long
        -movimentacoes: long
        -tempoInicioNs: long
        -tempoTotalNs: long
        +registrarComparacao() void
        +registrarMovimentacao() void
        +iniciarTempo() void
        +pararTempo() void
        +acumular(outra: Metricas) void
        +combinar(a: Metricas, b: Metricas) Metricas
    }

    Main --> OrdenadorExterno
    OrdenadorExterno ..> ResultadoOrdenacao
    OrdenadorExterno --> GeradorFitas
    OrdenadorExterno --> IntercaladorFitas
    ResultadoOrdenacao --> Metricas
    GeradorFitas --> QuickSort
    GeradorFitas --> Entidade
    GeradorFitas --> Metricas
    IntercaladorFitas --> MaxHeap
    IntercaladorFitas --> Metricas
    QuickSort --> Entidade
    QuickSort --> Metricas
    MaxHeap --> NoHeap
    MaxHeap --> Metricas
    NoHeap --> Entidade
```

### 2.2 Descrição das Classes e Estruturas de Dados

| Classe / Record | Responsabilidade Principal e Detalhes de Implementação |
| :--- | :--- |
| `Entidade` | Representa um par imutável `(url, visitas)` com `visitas` do tipo `long`. Implementa `Comparable<Entidade>` de modo que entidades com mais visitas sejam consideradas maiores; em caso de empate, inverte a ordem lexicográfica (`o.getUrl().compareTo(this.url)`), garantindo que tanto o Quicksort decrescente quanto o Max-Heap extraiam primeiro a URL alfabeticamente menor. Possui os conversores `deLinha(String)` e `paraLinha()`. |
| `Metricas` | Instrumenta a contagem de `comparacoes`, `movimentacoes` e o tempo de execução em nanossegundos (`System.nanoTime()`). Fornece `acumular(Metricas)` para somar operações de múltiplas rodadas do Quicksort e `combinar(a, b)` para consolidar as métricas da Fase 1 e da Fase 2. |
| `QuickSort` | Implementação manual do algoritmo Quicksort *in-place* sobre `Entidade[]` para ordenação decrescente, utilizando **Mediana de Três**, particionamento de **Lomuto** e **eliminação de recursão de cauda**. |
| `NoHeap` | Record imutável `(entidade, indiceFita)` que associa cada entidade presente no heap ao índice da fita de origem, delegando `compareTo` para `Entidade`. |
| `MaxHeap` | Heap binário de máximo implementado manualmente sobre vetor fixo `NoHeap[]` de capacidade definida na construção. Implementa `inserir` (com `subir`), `extrairMax` (com `descer`), `estaVazio` e `estaCheio`, registrando todas as comparações e movimentações em `Metricas`. |
| `GeradorFitas` | Executa a **Fase 1**. Aloca um único buffer fixo `Entidade[numEntidades]`, lê sequencialmente o arquivo de entrada, ordena cada bloco completo (e o bloco final parcial, se houver) com `QuickSort` e escreve as fitas `fita-n.txt`. No modo desafio (`maxFitas >= 2`), mantém um vetor `BufferedWriter[maxFitas]` e distribui as rodadas ciclicamente (*round-robin*) entre no máximo $f$ fitas. |
| `IntercaladorFitas` | Executa a **Fase 2**. Abre um vetor `BufferedReader[]` sobre as fitas ativas e usa `MaxHeap` para intercalar os registros em ordem decrescente. No modo padrão, executa uma única passada gravando diretamente no arquivo de saída; no modo desafio, executa múltiplas passadas intercalando blocos de tamanho $B$ em `fita-saida.txt` e redistribuindo blocos de tamanho $f \cdot B$ de volta às $f$ fitas de entrada até restarem $\le f$ blocos, quando grava a passada final diretamente no arquivo de saída. |
| `OrdenadorExterno` e `ResultadoOrdenacao` | Orquestram a execução sequencial de `GeradorFitas` e `IntercaladorFitas`, gerenciando o ciclo de vida de um diretório temporário para as fitas (com remoção garantida em bloco `finally`) e consolidando estatísticas e métricas no record `ResultadoOrdenacao`. |
| `Main` | Interface de linha de comando que valida os parâmetros (`arquivo_entrada`, `arquivo_saida`, `num_entidades` e o opcional `num_fitas`), aciona `OrdenadorExterno` e exibe o resumo das métricas obtidas. |

### 2.3 Diagrama de Sequência

```mermaid
sequenceDiagram
    participant M as Main
    participant O as OrdenadorExterno
    participant G as GeradorFitas
    participant Q as QuickSort
    participant I as IntercaladorFitas
    participant H as MaxHeap / Disco

    M->>O: ordenar(entrada, saida, m, [f])
    O->>G: gerar(entrada, dirFitas, m, [f])

    loop Enquanto houver linhas na entrada (lê até m entidades)
        G->>Q: ordenar(buffer, lidas)
        Q-->>G: Metricas (comparacoes, movimentacoes)
        G->>H: escrever bloco em fita-n.txt (ou fita-(r mod f + 1).txt)
    end

    G-->>O: GeradorFitas (fitas, rodadas, metricasFase1)
    O->>I: intercalar(dirFitas, fitas, rodadas, m, saida)

    loop Passadas P = ceil(log_f(R))
        I->>H: inserir() / extrairMax() no MaxHeap
        I->>H: gravar bloco intercalado (fita-saida.txt ou saida final)
        opt blocosRestantes > f
            I->>H: redistribuir blocos de tamanho f*B nas f fitas
        end
    end

    I-->>O: IntercaladorFitas (passadas, metricasFase2)
    O-->>M: ResultadoOrdenacao (Fase 1, Fase 2 e Total)
```

### 2.4 Discussão sobre a Escolha do Pivô no Quicksort

O desempenho do Quicksort depende criticamente do balanceamento das partições produzidas em cada chamada recursiva, o que é determinado diretamente pela escolha do pivô. Três estratégias clássicas foram analisadas antes da implementação:

- **Pivô fixo (primeiro ou último elemento):** possui custo $O(1)$ por partição, mas degenera para o pior caso $O(m^2)$ em entradas já ordenadas, inversamente ordenadas ou quase ordenadas — cenários frequentes em logs e séries históricas de acesso web.
- **Pivô aleatório:** reduz a probabilidade do pior caso independentemente da ordem da entrada, mas introduz custo adicional de geração pseudoaleatória por chamada e torna a contagem de comparações não determinística entre execuções sobre o mesmo arquivo.
- **Mediana de Três (estratégia adotada):** seleciona a mediana entre os elementos nas posições `inicio`, `meio = inicio + (fim - inicio) / 2` e `fim`. Com apenas três comparações (e no máximo três trocas), ordenam-se essas três posições em ordem decrescente e posiciona-se a mediana em `fim` como pivô para o particionamento de Lomuto.

A **Mediana de Três** oferece vantagens decisivas para este trabalho:
1. Para vetores já ordenados ou inversamente ordenados, o elemento central é exatamente a mediana real do subvetor, produzindo partições balanceadas e garantindo desempenho $O(m \log m)$ em vez de $O(m^2)$.
2. Em entradas aleatórias, reduz a variância do tamanho das partições, diminuindo o número esperado de comparações em relação ao pivô fixo.
3. Mantém comportamento totalmente determinístico, facilitando a verificação experimental.

Adicionalmente, aplicou-se **eliminação de recursão de cauda** no método `quicksort`: recorre-se sempre sobre a menor partição e itera-se em laço `while` sobre a maior, garantindo profundidade de pilha estritamente limitada a $O(\log m)$ mesmo em casos degenerados (como vetores compostos exclusivamente por chaves idênticas).

### 2.5 Intercalação Balanceada Multipassadas (Desafio de $f$ Fitas)

No modo padrão, são criadas $k = \lceil n/m \rceil$ fitas de entrada, o que permite concluir a Fase 2 em uma única passada. Contudo, quando $n \gg m$, o número de arquivos abertos simultaneamente pode exceder o limite de descritores de arquivo do sistema operacional (por exemplo, `ulimit -n = 1024` no Linux) ou consumir memória excessiva com buffers de E/S.

Para resolver essa limitação, o parâmetro opcional `num_fitas` ($f \ge 2$) ativa o modo multipassadas usando exatamente $f$ fitas de entrada (`fita-1.txt` a `fita-f.txt`) mais 1 fita temporária de saída (`fita-saida.txt`):

- Na **Fase 1**, cada rodada $r$ ordenada de tamanho $m$ é anexada ciclicamente à fita $(r \bmod f) + 1$.
- Na **Fase 2**, mantém-se o invariante de que todo bloco nas fitas tem tamanho exato $B$ (inicialmente $B = m$), exceto possivelmente o último bloco residual (de tamanho $\le B$). A cada passada, `IntercaladorFitas` controla um contador `lidosNoBloco[i] < B` por fita para intercalar os $f$ blocos correspondentes em um único bloco ordenado de tamanho até $f \cdot B$ em `fita-saida.txt`.
- Enquanto o número de blocos restantes superar $f$, os blocos resultantes são redistribuídos ciclicamente de volta às $f$ fitas de entrada e $B$ é multiplicado por $f$.
- Na passada final (quando restam $\le f$ blocos), a intercalação grava diretamente no arquivo de saída final, eliminando uma cópia completa de disco e totalizando exatamente $P(n) = \lceil \log_f(\lceil n/m \rceil) \rceil$ passadas.

---

## 3. Análise de Complexidade

Seja $n$ o número total de entidades no arquivo de entrada, $m$ a capacidade máxima em memória principal (`NUM_ENTIDADES`), $R = \lceil n/m \rceil$ o número de rodadas iniciais geradas e $f$ o número de fitas de entrada utilizadas na intercalação (com $f = R$ no modo padrão e $2 \le f < R$ no modo desafio).

| Procedimento / Fase | Tempo (CPU) | Operações de E/S | Espaço em Memória Principal |
| :--- | :--- | :--- | :--- |
| `QuickSort.particionar` | $O(m)$ | $O(1)$ | $O(1)$ auxiliar |
| `QuickSort.ordenar` | Médio/Melhor: $O(m \log m)$<br>Pior caso: $O(m^2)$ | $O(1)$ | $O(\log m)$ na pilha (recursão de cauda) |
| `MaxHeap.inserir` / `extrairMax` | $O(\log f)$ | $O(1)$ | $O(f)$ para o vetor do heap |
| **Fase 1 — `GeradorFitas.gerar`** | $O(R \cdot m \log m) = O(n \log m)$ | $\Theta(n)$ (1 leitura + 1 escrita) | $O(m)$ para `buffer[m]` (+ $O(f)$ escritores no desafio) |
| **Fase 2 (Padrão, $f = R$)** | $O(n \log(n/m))$ | $\Theta(n)$ (1 leitura + 1 escrita) | $O(n/m)$ (heap + leitores) |
| **Fase 2 (Desafio, $f < R$)** | $O(P \cdot n \log f) = O(n \log(n/m))$ | $\Theta(n \cdot \log_f(n/m))$ | $O(f)$ (heap + leitores) |
| **Algoritmo Completo** | **$O(n \log n)$** | Padrão: $\Theta(n)$<br>Desafio: $\Theta(n \cdot \log_f(n/m))$ | **$O(\max(m, f))$** |

### Demonstração da Complexidade Total

Na Fase 1, ordenam-se $R = \lceil n/m \rceil$ blocos de tamanho $m$, resultando em $(n/m) \cdot O(m \log m) = O(n \log m)$ comparações. Na Fase 2 (modo padrão), cada uma das $n$ entidades é inserida e extraída exatamente uma vez do Max-Heap de tamanho $k = n/m$, custando $O(\log(n/m))$ por operação, logo $O(n \log(n/m))$. Somando as duas fases:

$$T_{\text{total}}(n, m) = O(n \log m) + O\!\left(n \log\frac{n}{m}\right) = O\bigl(n \cdot (\log m + \log n - \log m)\bigr) = O(n \log n)$$

No modo desafio com $f$ fitas, executam-se $P = \lceil \log_f(n/m) \rceil$ passadas de intercalação. Em cada passada, as $n$ entidades passam por um heap de tamanho $f$, custando $O(n \log f)$. Assim, o custo total de CPU permanece $O(\log_f(n/m) \cdot n \log f) = O(n \log(n/m))$ pela mudança de base logarítmica; entretanto, o volume de leitura e escrita em disco cresce proporcionalmente ao número de passadas $P$ (além de $P - 1$ redistribuições completas), totalizando $\Theta(n \cdot \log_f(n/m))$ transferências de disco.

**Comportamento esperado ao dobrar a entrada ($n \to 2n$) com $m$ fixo:**
- Na **Fase 1**, como $m$ é constante, $O(n \log m) = \Theta(n)$ — espera-se que tempo e operações aproximadamente **dobrem (razão $\approx 2{,}0\times$)**.
- Na **Fase 2**, $k = n/m$ dobra e $\log_2(k)$ aumenta em $+1$, logo a razão teórica de operações é $2 \cdot \frac{\log_2(k) + 1}{\log_2(k)} > 2{,}0\times$, convergindo gradualmente para $2{,}0\times$ conforme $k$ cresce.

---

## 4. Análise Experimental

### 4.1 Configuração da Máquina e Metodologia

Todos os experimentos foram conduzidos com arquivos gerados pelo programa oficial `GeraCarga` (distribuição normal de profundidade de URI e popularidade de visitas). Para atenuar variações decorrentes da compilação JIT da JVM e escalonamento do sistema operacional, cada configuração passou por **3 execuções de aquecimento (*warm-up*) descartadas**, seguidas por **10 execuções medidas**, reportando-se a média aritmética e o desvio padrão (DP) do tempo, além das contagens exatas de comparações e movimentações (determinísticas para cada arquivo).

| Componente | Especificação |
| :--- | :--- |
| **Processador** | Intel(R) Xeon(R) CPU @ 2.30 GHz (2 núcleos físicos, 2 threads) |
| **Memória RAM** | 7,8 GiB (Swap 8,0 GiB não utilizado) |
| **Sistema Operacional** | Linux 6.18.65 x86_64 (Ubuntu 24.04) |
| **Ambiente Java** | OpenJDK 21.0.13 (64-Bit Server VM) |
| **Armazenamento** | Sistema de arquivos overlay em disco virtual SSD |
| **Limite de Arquivos Abertos** | `ulimit -n = 1024` descritores |

### 4.2 Métricas e Parâmetros Avaliados

Foram coletadas três métricas complementares, analisadas **separadamente para a Fase 1, Fase 2 e em conjunto (Total)**:

- **Número de comparações** entre entidades (`Entidade.compareTo`), caracterizando o trabalho algorítmico independente de hardware.
- **Número de movimentações** de referências em memória (trocas no Quicksort e rearranjos no Max-Heap), refletindo acessos de escrita em RAM.
- **Tempo de execução (ms)** medido com `System.nanoTime()`, fundamental em ordenação externa por incorporar o custo real de leitura/escrita em disco, alocação de objetos e manipulação de arquivos temporários.

Os parâmetros variados nos quatro experimentos foram: número de elementos ($n$), organização inicial da entrada (aleatória, já ordenada e inversamente ordenada), capacidade de memória por rodada ($m$) e número de fitas na intercalação ($f$).

---

### 4.3 Experimento 1 — Escalabilidade por Tamanho da Entrada (10 Arquivos)

Geraram-se 10 arquivos de tamanhos crescentes dobrando a cada passo, de $n = 1.000$ até $n = 512.000$ entidades, mantendo-se fixa a capacidade de memória em $m = 1.000$ entidades por rodada (gerando de 1 a 512 fitas no modo padrão).

#### Tempos Médios e Razões de Crescimento (média ± DP de 10 execuções)

| $n$ | Fitas ($k$) | Fase 1 (ms ± DP) | Razão F1 | Fase 2 (ms ± DP) | Razão F2 | Total (ms ± DP) | Razão Tot. |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1.000 | 1 | 3,90 ± 2,33 | — | 2,95 ± 0,48 | — | **6,85** ± 2,56 | — |
| 2.000 | 2 | 5,18 ± 1,85 | 1,33× | 4,79 ± 1,26 | 1,62× | **9,97** ± 2,71 | 1,45× |
| 4.000 | 4 | 9,87 ± 6,33 | 1,90× | 9,39 ± 6,78 | 1,96× | **19,27** ± 13,09 | 1,93× |
| 8.000 | 8 | 11,47 ± 1,63 | 1,16× | 8,69 ± 0,61 | 0,93× | **20,16** ± 1,90 | 1,05× |
| 16.000 | 16 | 27,39 ± 27,62 | 2,39× | 22,97 ± 22,70 | 2,64× | **50,37** ± 49,63 | 2,50× |
| 32.000 | 32 | 38,88 ± 34,28 | 1,42× | 46,70 ± 45,34 | 2,03× | **85,58** ± 67,83 | 1,70× |
| 64.000 | 64 | 55,67 ± 4,82 | 1,43× | 58,35 ± 3,79 | 1,25× | **114,02** ± 4,53 | 1,33× |
| 128.000 | 128 | 115,83 ± 9,53 | 2,08× | 115,41 ± 4,30 | 1,98× | **231,24** ± 11,72 | 2,03× |
| 256.000 | 256 | 227,85 ± 48,17 | 1,97× | 264,15 ± 35,46 | 2,29× | **492,00** ± 55,37 | 2,13× |
| 512.000 | 512 | 483,57 ± 154,35 | 2,12× | 609,88 ± 47,72 | 2,31× | **1093,45** ± 143,99 | 2,22× |

#### Comparações e Movimentações por Fase

| $n$ | Fitas | Comp. Fase 1 | Mov. Fase 1 | Comp. Fase 2 | Mov. Fase 2 | Comp. Total | Mov. Total |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1.000 | 1 | 11.101 | 11.984 | 0 | 1.000 | **11.101** | **12.984** |
| 2.000 | 2 | 21.944 | 22.890 | 1.996 | 5.954 | **23.940** | **28.844** |
| 4.000 | 4 | 45.616 | 48.506 | 14.302 | 22.557 | **59.918** | **71.063** |
| 8.000 | 8 | 90.376 | 93.922 | 46.983 | 63.215 | **137.359** | **157.137** |
| 16.000 | 16 | 179.077 | 179.752 | 127.233 | 157.101 | **306.310** | **336.853** |
| 32.000 | 32 | 350.911 | 358.992 | 316.457 | 369.239 | **667.368** | **728.231** |
| 64.000 | 64 | 703.754 | 723.678 | 752.966 | 845.345 | **1.456.720** | **1.569.023** |
| 128.000 | 128 | 1.404.975 | 1.456.716 | 1.741.749 | 1.899.801 | **3.146.724** | **3.356.517** |
| 256.000 | 256 | 2.823.707 | 2.895.862 | 3.944.167 | 4.205.087 | **6.767.874** | **7.100.949** |
| 512.000 | 512 | 5.649.495 | 5.842.658 | 8.813.387 | 9.240.191 | **14.462.882** | **15.082.849** |

![Tempo Médio de Execução vs. Tamanho da Entrada](docs/imagens/exp1_tempo.svg)

![Comparações e Movimentações por Fase vs. Tamanho da Entrada](docs/imagens/exp1_operacoes.svg)

**Avaliação dos resultados (Experimento 1):**

- **Fase 1 (linear em $n$ para $m$ fixo):** ao dobrar $n$ de 256.000 para 512.000, as comparações na Fase 1 multiplicaram exatamente por **2,00×** e o tempo de execução por **2,12×**, refletindo $O(n \log m) = \Theta(n)$ para $m = 1.000$ constante.
- **Fase 2 (superlinear $O(n \log(n/m))$):** para $n = 1.000$ ($k = 1$ fita), não há comparações no heap (0 comparações), restando apenas o custo de cópia de E/S. Conforme $k$ dobra de 256 para 512, $\log_2(k)$ passa de 8 para 9 (fator teórico $2 \times 9/8 = 2{,}25\times$); empiricamente, as comparações da Fase 2 cresceram **2,23×** e o tempo **2,31×** — praticamente idênticos à previsão teórica.
- **Conjunto Total e desvios observados:** o tempo total acompanha de perto a curva teórica $c \cdot n \cdot \log_2(n)$, crescendo **2,22×** no último salto. Pequenos desvios abaixo de 2,0× nos arquivos menores ($n \le 8.000$) explicam-se pelo custo fixo de criação do diretório temporário e pela atuação do *page cache* do sistema operacional, que absorve quase integralmente a E/S quando os arquivos têm poucos kilobytes. A partir de $n = 128.000$, a Fase 2 supera a Fase 1 em tempo de execução devido ao crescimento simultâneo da altura do heap e do número de descritores abertos (até 512 fitas).

---

### 4.4 Experimento 2 — Influência da Organização Inicial da Entrada

Avaliou-se o comportamento do algoritmo para $n = 128.000$ e $m = 4.000$ (32 fitas) sob três organizações iniciais distintas: **Aleatório**, **Já Ordenado** (ordem decrescente de visitas) e **Inversamente Ordenado** (ordem crescente de visitas).

| Organização Inicial | Fase 1 (ms ± DP) | Fase 2 (ms ± DP) | Total (ms ± DP) | Comp. F1 | Mov. F1 | Comp. F2 | Mov. F2 |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Aleatório | 115,13 ± 5,06 | 94,50 ± 6,17 | **209,63** ± 9,32 | 1.717.114 | 1.788.344 | 1.267.359 | 1.480.673 |
| Já Ordenado (Decres.) | 82,96 ± 2,03 | 72,48 ± 3,81 | **155,44** ± 4,96 | 1.473.856 | 262.016 | 1.047.940 | 1.651.812 |
| Inversamente Ordenado | 104,71 ± 4,21 | 71,41 ± 2,02 | **176,13** ± 4,80 | 2.619.456 | 2.246.016 | 1.048.000 | 1.652.000 |

![Impacto da Organização Inicial no Tempo de Execução](docs/imagens/exp2_organizacao.svg)

**Avaliação dos resultados (Experimento 2):**

- **Eficácia da Mediana de Três na Fase 1:** diferentemente de um Quicksort com pivô fixo (que degeneraria para $O(m^2)$ e executaria cerca de 256 milhões de comparações em 32 blocos de 4.000 elementos), a Mediana de Três manteve o custo rigorosamente na ordem de $O(m \log m)$ em todos os cenários: **1.473.856** comparações na entrada já ordenada (*82,96 ms*), **1.717.114** na aleatória (*115,13 ms*) e **2.619.456** na inversamente ordenada (*104,71 ms* — quase 100× menos comparações que o caso quadrático). Na entrada já ordenada, as movimentações caem em 85% (**262.016** vs. **1.788.344**) porque, no particionamento de Lomuto, elementos já posicionados à esquerda do pivô satisfazem `a == b` e dispensam trocas; na entrada inversamente ordenada, embora haja mais comparações e movimentações (**2.246.016**) devido à leve assimetria das partições após a inversão parcial dos blocos, o tempo ainda supera o caso aleatório graças à previsibilidade de desvios (*branch prediction*).
- **Comportamento do Max-Heap e E/S na Fase 2:** nas entradas Já Ordenada e Inversamente Ordenada, as 32 fitas contêm faixas de visitas praticamente disjuntas entre si. Embora cada extração seguida de reinserção da mesma fita vencedora mova elementos da folha até a raiz no heap (elevando levemente as movimentações de **1.480.673** para **1.651.812**), `subir` executa apenas 1 comparação por nível (contra 2 em `descer`), reduzindo as comparações na Fase 2 de **1.267.359** para **1.047.940** (ordenado) e **1.048.000** (inverso). Mais importante: como o algoritmo lê sequencialmente uma única fita por vez em vez de alternar entre 32 fluxos aleatórios, o *read-ahead* do sistema operacional atua com máxima eficiência, reduzindo o tempo da Fase 2 em cerca de **24%** (de *94,50 ms* para *71,41–72,48 ms*).

---

### 4.5 Experimento 3 — Influência da Capacidade de Memória ($m$)

Fixando o arquivo aleatório de $n = 128.000$ entidades no modo padrão, variou-se o limite de memória principal $m$ de 500 até 128.000 entidades (reduzindo o número de fitas de 256 até 1).

| $m$ (entidades) | Fitas ($k$) | Fase 1 (ms) | Fase 2 (ms) | Total (ms) | Comp. Fase 1 | Comp. Fase 2 | Comp. Total |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 500 | 256 | 105,42 | 127,68 | **233,10** | 1.261.397 | 1.971.136 | 3.232.533 |
| 1.000 | 128 | 104,19 | 113,08 | **217,26** | 1.404.975 | 1.741.749 | 3.146.724 |
| 2.000 | 64 | 110,58 | 106,74 | **217,32** | 1.561.180 | 1.507.668 | 3.068.848 |
| 4.000 | 32 | 120,83 | 98,04 | **218,87** | 1.717.114 | 1.267.359 | 2.984.473 |
| 8.000 | 16 | 165,75 | 109,32 | **275,07** | 1.864.235 | 1.018.170 | 2.882.405 |
| 16.000 | 8 | 133,71 | 80,68 | **214,40** | 2.007.290 | 751.887 | 2.759.177 |
| 32.000 | 4 | 167,57 | 73,68 | **241,25** | 2.160.093 | 458.520 | 2.618.613 |
| 64.000 | 2 | 185,81 | 73,95 | **259,76** | 2.281.766 | 127.999 | 2.409.765 |
| 128.000 | 1 | 209,27 | 98,07 | **307,34** | 2.445.270 | 0 | 2.445.270 |

![Trade-off de Comparações entre Fase 1 e Fase 2 ao Variar m](docs/imagens/exp3_memoria.svg)

**Avaliação dos resultados (Experimento 3):**

O gráfico demonstra visualmente a identidade algébrica $n \log m + n \log(n/m) = n \log n$: à medida que $m$ cresce de 500 para 128.000, as comparações da Fase 1 sobem de 1,26 milhão para 2,45 milhões enquanto as da Fase 2 caem de 1,97 milhão para 0 (com uma única fita), reduzindo gradualmente o total de comparações de 3,23 milhões para 2,45 milhões (pois o Quicksort executa menos comparações por nível que as 2 comparações/nível da descida no Max-Heap). Em termos de tempo de execução, observa-se um ponto ótimo intermediário entre $m = 1.000$ e $m = 16.000$ (menor tempo total em **$m = 16.000$ com 214,40 ms**): para $m$ muito pequeno (500), o custo de gerenciar 256 arquivos abertos penaliza a Fase 2 (127,68 ms); já para $m$ muito grande (64.000–128.000), o vetor `buffer[m]` ultrapassa o cache L2/L3 do processador e aumenta a pressão sobre o coletor de lixo (GC) da JVM, elevando a Fase 1 para 209,27 ms (além de o algoritmo ainda realizar a gravação da fita intermediária e sua releitura integral na Fase 2).

---

### 4.6 Experimento 4 — Influência do Número de Fitas $f$ (Desafio Multipassadas)

Para avaliar o desafio de intercalação multipassadas, fixou-se $n = 128.000$ (aleatório) e $m = 2.000$ (gerando $R = 64$ rodadas iniciais), variando-se o limite de fitas de entrada $f \in \{2, 4, 8, 16, 32, 64\}$.

| Fitas ($f$) | Passadas ($P$) | Fase 1 (ms) | Fase 2 (ms ± DP) | Total (ms) | Comp. Fase 2 | Mov. Fase 2 |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 2 | 6 | 105,33 | 621,53 ± 39,02 | **726,86** | 767.870 | 2.304.808 |
| 4 | 3 | 97,28 | 292,20 ± 4,18 | **389,47** | 1.375.803 | 2.176.379 |
| 8 | 2 | 97,20 | 194,77 ± 2,95 | **291,97** | 1.503.980 | 2.020.994 |
| 16 | 2 | 99,58 | 201,18 ± 15,66 | **300,76** | 1.476.639 | 1.982.767 |
| 32 | 2 | 103,24 | 199,64 ± 7,74 | **302,88** | 1.395.775 | 1.865.461 |
| 64 (padrão) | 1 | 113,60 | 108,41 ± 9,94 | **222,01** | 1.507.668 | 1.693.161 |

![Desafio: Tempo da Fase 2 e Total por Número de Fitas f](docs/imagens/exp4_fitas.svg)

**Avaliação dos resultados (Experimento 4):**

Os números de passadas observados confirmam exatamente a fórmula $P(n) = \lceil \log_f(64) \rceil$: 6 passadas para $f = 2$, 3 para $f = 4$, 2 para $f \in \{8, 16, 32\}$ e 1 para $f = 64$ (modo padrão). Este experimento evidencia um aspecto central da ordenação em memória externa: embora $f = 2$ execute *menos* comparações no heap (**767.870** vs. **1.507.668** com $f = 64$, pois um heap de 2 elementos realiza no máximo 1 comparação por descida), o tempo da Fase 2 saltou de **108,41 ms** para **621,53 ms** — quase 5,7× mais lento — porque 6 passadas exigem 6 leituras/escritas completas + 5 redistribuições integrais do arquivo em disco. Em contrapartida, utilizar $f = 8$ reduziu o número de fitas em 8× (de 64 para apenas 8 arquivos abertos), exigindo somente 2 passadas e levando **194,77 ms** na Fase 2 — evidenciando o poder do crescimento logarítmico de $P(n)$ na escolha de um número moderado de fitas em sistemas reais.

---

## 5. Conclusão

Neste trabalho foi projetado, implementado e avaliado experimentalmente um algoritmo completo de ordenação em memória externa em Java, composto pela geração de fitas ordenadas com Quicksort (Mediana de Três) e pela intercalação balanceada k-vias baseada em Max-Heap, incluindo o desafio opcional de intercalação multipassadas com número configurável de fitas $f$ e respeitando integralmente a restrição de não utilização de estruturas de dados da biblioteca padrão.

O desenvolvimento e a bateria experimental consolidaram aprendizados fundamentais sobre engenharia de algoritmos e memória secundária:

1. A arquitetura modular orientada a responsabilidades únicas simplifica a implementação, a instrumentação de métricas e a validação por testes unitários.
2. A escolha criteriosa do pivô por Mediana de Três combinada à eliminação de recursão de cauda elimina na prática a degeneração quadrática do Quicksort em entradas ordenadas ou inversamente ordenadas.
3. A análise empírica validou quantitativamente as complexidades teóricas $O(n \log m)$ da Fase 1, $O(n \log(n/m))$ da Fase 2 e $O(n \log n)$ do algoritmo completo.
4. Em memória externa, o custo de E/S em disco domina o custo de comparações em CPU, tornando o balanceamento entre capacidade de memória $m$ e número de fitas $f$ decisivo para minimizar passadas de disco e obter alto desempenho.

---

## Referências Bibliográficas

1. CORMEN, T. H.; LEISERSON, C. E.; RIVEST, R. L.; STEIN, C. *Algoritmos: Teoria e Prática*. 3. ed. Rio de Janeiro: Elsevier, 2012.
2. KNUTH, D. E. *The Art of Computer Programming, Volume 3: Sorting and Searching*. 2. ed. Reading, MA: Addison-Wesley, 1998.
3. ZIVIANI, N. *Projeto de Algoritmos com Implementações em Java e C++*. 2. ed. São Paulo: Cengage Learning, 2007.
4. BLOG CYBERINI. *Quicksort com Mediana de Três*. Disponível em: https://www.blogcyberini.com/2018/08/quicksort-mediana-de-tres.html. Acesso em: nov. 2026.
5. CONRADO, D.; PAPPA, G. *Trabalho Prático: Ordenação em Memória Externa*. Enunciado da disciplina, 2026.

<div style="page-break-before: always;"></div>

---

## Apêndice — Instruções para Compilação e Execução

### 1. Pré-requisitos

- **JDK 21 ou superior** (com `javac` e `java` disponíveis no `PATH`).
- Verifique a versão instalada executando `java -version` e `javac -version`.

### 2. Estrutura do Código-Fonte

```text
ordenacao-memoria-externa/
├── src/
│   ├── Entidade.java            # Modelo (URL, visitas) e critério de comparação
│   ├── Metricas.java            # Contabilização de comparações, movimentações e tempo
│   ├── QuickSort.java           # Quicksort manual (Mediana de 3 + Lomuto)
│   ├── NoHeap.java              # Nó do Max-Heap (entidade + índice da fita)
│   ├── MaxHeap.java             # Heap binário de máximo manual sobre vetor
│   ├── GeradorFitas.java        # Fase 1: geração de fitas ordenadas
│   ├── IntercaladorFitas.java   # Fase 2: intercalação k-vias (1 ou múltiplas passadas)
│   ├── ResultadoOrdenacao.java  # Consolidação de resultados e métricas
│   ├── OrdenadorExterno.java    # Orquestrador completo das duas fases
│   └── Main.java                # Ponto de entrada de linha de comando (CLI)
├── test/                        # Testes unitários e de integração (JUnit 5)
└── GeraCarga/                   # Gerador oficial de arquivos de carga
```

### 3. Compilação

A partir do diretório raiz do repositório, compile todos os arquivos-fonte para o diretório `out/`:

```bash
mkdir -p out
javac -d out src/*.java
```

*(Opcional) Para compilar também o gerador de carga oficial:*

```bash
javac -d out GeraCarga/GeraCarga.java
```

### 4. Execução

A sintaxe geral de execução é:

```bash
java -cp out Main <arquivo_entrada> <arquivo_saida> <num_entidades> [num_fitas]
```

- `arquivo_entrada`: caminho do arquivo de entrada contendo uma entidade por linha (`<URL> <visitas>`).
- `arquivo_saida`: caminho do arquivo onde o resultado ordenado será gravado.
- `num_entidades`: número máximo de entidades carregadas simultaneamente em memória principal ($m \ge 1$).
- `num_fitas` *(opcional — Desafio)*: número máximo de fitas de entrada ($f \ge 2$) mais 1 fita auxiliar de saída. Quando omitido, utiliza-se o padrão $f = \lceil n/m \rceil$ (1 passada).

### 5. Exemplos de Uso

```bash
# 1. Gerar um arquivo de teste com 10.000 URLs usando o GeraCarga
java -cp out GeraCarga entrada.txt 10000

# 2. Executar no modo padrão (memória para 500 entidades; 20 fitas; 1 passada)
java -cp out Main entrada.txt saida_padrao.txt 500

# 3. Executar no modo desafio (memória para 500 entidades; apenas 4 fitas; 3 passadas)
java -cp out Main entrada.txt saida_4fitas.txt 500 4
```

> **Saída esperada:** o arquivo `<arquivo_saida>` conterá todas as entidades ordenadas em ordem decrescente de visitas (e alfabética crescente de URL em caso de empate), com cada linha terminando exatamente em `\n` e sem espaços extras. No terminal, o programa exibe um resumo das métricas (tempo, comparações, movimentações, fitas e passadas) das Fases 1, 2 e Total, removendo automaticamente as fitas temporárias ao final da execução.

### 6. Execução dos Testes Unitários (JUnit 5)

Os testes automatizados em `test/` (37 casos de teste cobrindo `Entidade`, `QuickSort`, `MaxHeap`, `GeradorFitas`, `IntercaladorFitas` e `OrdenadorExterno`) estão configurados com JUnit 5 no projeto IntelliJ IDEA (`TP.iml`) e podem ser executados diretamente pela IDE clicando com o botão direito sobre o diretório `test/` e selecionando *Run 'All Tests'*.
