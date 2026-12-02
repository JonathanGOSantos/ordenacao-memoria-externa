import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class IntercaladorFitas {
    private static final String NOME_FITA_SAIDA = "fita-saida.txt";

    private final Metricas metricas;
    private int quantidadePassadas;

    private IntercaladorFitas(
            Path diretorioFitas,
            int quantidadeFitas,
            int quantidadeRodadas,
            long tamanhoBlocoInicial,
            Path arquivoSaida
    ) throws IOException {
        this.metricas = new Metricas();
        this.quantidadePassadas = 0;

        metricas.iniciarTempo();

        Path diretorioSaida = arquivoSaida.getParent();
        if (diretorioSaida != null && !Files.exists(diretorioSaida)) {
            Files.createDirectories(diretorioSaida);
        }

        if (quantidadeFitas == 0 || quantidadeRodadas == 0) {
            Files.writeString(arquivoSaida, "");
            metricas.pararTempo();
            return;
        }

        Path fitaSaidaTemp = diretorioFitas.resolve(NOME_FITA_SAIDA);
        long tamanhoBloco = tamanhoBlocoInicial;
        int blocosRestantes = quantidadeRodadas;

        try {
            while (blocosRestantes > quantidadeFitas) {
                int blocosGerados = executarPassada(diretorioFitas, quantidadeFitas, tamanhoBloco, fitaSaidaTemp);
                quantidadePassadas++;

                long novoTamanhoBloco = multiplicarSeguro(tamanhoBloco, quantidadeFitas);
                redistribuirBlocos(fitaSaidaTemp, diretorioFitas, quantidadeFitas, novoTamanhoBloco);

                tamanhoBloco = novoTamanhoBloco;
                blocosRestantes = blocosGerados;
            }

            int fitasNaFinal = Math.min(quantidadeFitas, blocosRestantes);
            executarPassada(diretorioFitas, fitasNaFinal, tamanhoBloco, arquivoSaida);
            quantidadePassadas++;
        } finally {
            Files.deleteIfExists(fitaSaidaTemp);
        }

        metricas.pararTempo();
    }

    private int executarPassada(
            Path diretorioFitas,
            int numFitas,
            long tamanhoBloco,
            Path destino
    ) throws IOException {
        BufferedReader[] leitores = new BufferedReader[numFitas];
        boolean[] eof = new boolean[numFitas];
        MaxHeap heap = new MaxHeap(numFitas, metricas);
        int blocosGerados = 0;

        try (BufferedWriter escritor = Files.newBufferedWriter(destino)) {
            for (int i = 0; i < numFitas; i++) {
                leitores[i] = Files.newBufferedReader(GeradorFitas.caminhoFita(diretorioFitas, i + 1));
            }

            while (true) {
                long[] lidosNoBloco = new long[numFitas];

                for (int i = 0; i < numFitas; i++) {
                    if (!eof[i]) {
                        Entidade entidade = lerProximaEntidade(leitores[i]);
                        if (entidade != null) {
                            heap.inserir(new NoHeap(entidade, i));
                            lidosNoBloco[i] = 1;
                        } else {
                            eof[i] = true;
                        }
                    }
                }

                if (heap.estaVazio()) {
                    break;
                }

                blocosGerados++;

                while (!heap.estaVazio()) {
                    NoHeap maior = heap.extrairMax();
                    escritor.write(maior.entidade().paraLinha());
                    escritor.write('\n');

                    int origem = maior.indiceFita();
                    if (!eof[origem] && lidosNoBloco[origem] < tamanhoBloco) {
                        Entidade proxima = lerProximaEntidade(leitores[origem]);
                        if (proxima != null) {
                            heap.inserir(new NoHeap(proxima, origem));
                            lidosNoBloco[origem]++;
                        } else {
                            eof[origem] = true;
                        }
                    }
                }
            }
        } finally {
            fecharTodos(leitores);
        }

        return blocosGerados;
    }

    private void redistribuirBlocos(
            Path fitaSaida,
            Path diretorioFitas,
            int numFitas,
            long tamanhoBloco
    ) throws IOException {
        BufferedWriter[] escritores = new BufferedWriter[numFitas];
        try (BufferedReader leitor = Files.newBufferedReader(fitaSaida)) {
            for (int i = 0; i < numFitas; i++) {
                escritores[i] = Files.newBufferedWriter(GeradorFitas.caminhoFita(diretorioFitas, i + 1));
            }

            String linha;
            int fitaAtual = 0;
            long escritasNoBloco = 0;
            while ((linha = leitor.readLine()) != null) {
                if (linha.isBlank()) continue;
                escritores[fitaAtual].write(linha);
                escritores[fitaAtual].write('\n');
                escritasNoBloco++;
                if (escritasNoBloco == tamanhoBloco) {
                    escritasNoBloco = 0;
                    fitaAtual = (fitaAtual + 1) % numFitas;
                }
            }
        } finally {
            fecharTodos(escritores);
        }
    }

    private static Entidade lerProximaEntidade(BufferedReader leitor) throws IOException {
        String linha;
        while ((linha = leitor.readLine()) != null) {
            if (!linha.isBlank()) {
                return Entidade.deLinha(linha);
            }
        }
        return null;
    }

    private static long multiplicarSeguro(long a, int b) {
        if (a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    private static void fecharTodos(Closeable[] recursos) throws IOException {
        IOException primeiroErro = null;
        for (int i = 0; i < recursos.length; i++) {
            if (recursos[i] != null) {
                try {
                    recursos[i].close();
                } catch (IOException e) {
                    if (primeiroErro == null) {
                        primeiroErro = e;
                    }
                } finally {
                    recursos[i] = null;
                }
            }
        }
        if (primeiroErro != null) {
            throw primeiroErro;
        }
    }

    public Metricas getMetricas() {
        return metricas;
    }

    public int getQuantidadePassadas() {
        return quantidadePassadas;
    }

    public static IntercaladorFitas intercalar(
            Path diretorioFitas,
            int quantidadeFitas,
            Path arquivoSaida
    ) throws IOException {
        if (quantidadeFitas < 0) {
            throw new IllegalArgumentException("'quantidadeFitas' não pode ser negativa.");
        }
        return new IntercaladorFitas(diretorioFitas, quantidadeFitas, quantidadeFitas, Long.MAX_VALUE, arquivoSaida);
    }

    public static IntercaladorFitas intercalar(
            Path diretorioFitas,
            int quantidadeFitas,
            int quantidadeRodadas,
            int tamanhoBlocoInicial,
            Path arquivoSaida
    ) throws IOException {
        if (quantidadeFitas < 0) {
            throw new IllegalArgumentException("'quantidadeFitas' não pode ser negativa.");
        }
        if (quantidadeRodadas < 0) {
            throw new IllegalArgumentException("'quantidadeRodadas' não pode ser negativa.");
        }
        if (quantidadeRodadas > quantidadeFitas) {
            if (quantidadeFitas < 2) {
                throw new IllegalArgumentException("São necessárias pelo menos 2 fitas para intercalação em múltiplas passadas.");
            }
            if (tamanhoBlocoInicial <= 0) {
                throw new IllegalArgumentException("'tamanhoBlocoInicial' não pode ser menor que 1.");
            }
        }
        long blocoInicial = quantidadeRodadas <= quantidadeFitas ? Long.MAX_VALUE : tamanhoBlocoInicial;
        return new IntercaladorFitas(diretorioFitas, quantidadeFitas, quantidadeRodadas, blocoInicial, arquivoSaida);
    }
}
