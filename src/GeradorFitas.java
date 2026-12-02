import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class GeradorFitas {
    private final Path diretorioFitas;
    private final Entidade[] buffer;
    private final Metricas metricas;
    private final int maxFitas;
    private final BufferedWriter[] escritores;

    private int fitasGeradas;
    private int rodadasGeradas;
    private long totalEntidades;

    private GeradorFitas(Path arquivoEntrada, Path diretorioFitas, int numEntidades, int maxFitas) throws IOException {
        this.diretorioFitas = diretorioFitas;
        this.buffer = new Entidade[numEntidades];
        this.metricas = new Metricas();
        this.maxFitas = maxFitas;
        this.escritores = maxFitas > 0 ? new BufferedWriter[maxFitas] : null;
        this.fitasGeradas = 0;
        this.rodadasGeradas = 0;
        this.totalEntidades = 0;

        metricas.iniciarTempo();
        try (BufferedReader br = Files.newBufferedReader(arquivoEntrada)) {
            String linha;
            int lidas = 0;
            while ((linha = br.readLine()) != null) {
                if (linha.isBlank()) continue;
                buffer[lidas] = Entidade.deLinha(linha);
                lidas++;
                totalEntidades++;
                if (lidas == numEntidades) {
                    processarFita(lidas);
                    lidas = 0;
                }
            }
            if (lidas != 0) {
                processarFita(lidas);
            }
        } finally {
            fecharEscritores();
        }
        metricas.pararTempo();
    }

    private void processarFita(int lidas) throws IOException {
        metricas.acumular(QuickSort.ordenar(buffer, lidas));
        if (maxFitas == 0) {
            escreverFita(++fitasGeradas, lidas);
        } else {
            escreverRodadaEmFitaLimitada(lidas);
        }
        rodadasGeradas++;
    }

    private void escreverFita(int numFita, int fim) throws IOException {
        if (!Files.exists(diretorioFitas)) {
            Files.createDirectories(diretorioFitas);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(caminhoFita(diretorioFitas, numFita))) {
            for (int i = 0; i < fim; i++) {
                writer.write(buffer[i].paraLinha());
                writer.write('\n');
            }
        }
    }

    private void escreverRodadaEmFitaLimitada(int fim) throws IOException {
        int indiceFita = rodadasGeradas % maxFitas;
        if (escritores[indiceFita] == null) {
            if (!Files.exists(diretorioFitas)) {
                Files.createDirectories(diretorioFitas);
            }
            escritores[indiceFita] = Files.newBufferedWriter(caminhoFita(diretorioFitas, indiceFita + 1));
            fitasGeradas++;
        }
        BufferedWriter writer = escritores[indiceFita];
        for (int i = 0; i < fim; i++) {
            writer.write(buffer[i].paraLinha());
            writer.write('\n');
        }
    }

    private void fecharEscritores() throws IOException {
        if (escritores == null) return;
        IOException primeiroErro = null;
        for (int i = 0; i < escritores.length; i++) {
            if (escritores[i] != null) {
                try {
                    escritores[i].close();
                } catch (IOException e) {
                    if (primeiroErro == null) {
                        primeiroErro = e;
                    }
                } finally {
                    escritores[i] = null;
                }
            }
        }
        if (primeiroErro != null) {
            throw primeiroErro;
        }
    }

    public static Path caminhoFita(Path diretorioFitas, int numFita) {
        return diretorioFitas.resolve("fita-" + numFita + ".txt");
    }

    public int getQuantidadeFitasGeradas() {
        return fitasGeradas;
    }

    public int getQuantidadeRodadasGeradas() {
        return rodadasGeradas;
    }

    public long getTotalEntidades() {
        return totalEntidades;
    }

    public Metricas getMetricas() {
        return metricas;
    }

    public static GeradorFitas gerar(Path arquivoEntrada, Path diretorioFitas, int numEntidades) throws IOException {
        if (numEntidades <= 0) throw new IllegalArgumentException("'numEntidades' não pode ser menor que 1.");
        return new GeradorFitas(arquivoEntrada, diretorioFitas, numEntidades, 0);
    }

    public static GeradorFitas gerar(Path arquivoEntrada, Path diretorioFitas, int numEntidades, int maxFitas) throws IOException {
        if (numEntidades <= 0) throw new IllegalArgumentException("'numEntidades' não pode ser menor que 1.");
        if (maxFitas < 2) throw new IllegalArgumentException("'maxFitas' não pode ser menor que 2.");
        return new GeradorFitas(arquivoEntrada, diretorioFitas, numEntidades, maxFitas);
    }
}
