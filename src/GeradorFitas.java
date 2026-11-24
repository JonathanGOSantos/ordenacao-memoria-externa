import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class GeradorFitas {
    private final Path diretorioFitas;
    private final Entidade[] buffer;
    private final Metricas metricas;

    private int fitasGeradas;

    private GeradorFitas(Path arquivoEntrada, Path diretorioFitas, int numEntidades) throws IOException {
        this.diretorioFitas = diretorioFitas;
        this.buffer = new Entidade[numEntidades];
        this.metricas = new Metricas();
        this.fitasGeradas = 0;

        metricas.iniciarTempo();
        try (BufferedReader br = Files.newBufferedReader(arquivoEntrada)) {
            String linha;
            int lidas = 0;
            while ((linha = br.readLine()) != null) {
                if (linha.isBlank()) continue;
                buffer[lidas] = Entidade.deLinha(linha);
                lidas++;
                if (lidas == numEntidades) {
                    processarFita(lidas);
                    lidas = 0;
                }
            }
            if (lidas != 0) {
                processarFita(lidas);
            }
        }
        metricas.pararTempo();
    }

    private void processarFita(int lidas) throws IOException {
        metricas.acumular(QuickSort.ordenar(buffer, lidas));
        escreverFita(++fitasGeradas, lidas);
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

    public static Path caminhoFita(Path diretorioFitas, int numFita) {
        return diretorioFitas.resolve("fita-" + numFita + ".txt");
    }

    public int getQuantidadeFitasGeradas() {
        return fitasGeradas;
    }

    public Metricas getMetricas() {
        return metricas;
    }

    public static GeradorFitas gerar(Path arquivoEntrada, Path diretorioFitas, int numEntidades) throws IOException {
        if (numEntidades <= 0) throw new IllegalArgumentException("'numEntidades' não pode ser menor que 1.");
        return new GeradorFitas(arquivoEntrada, diretorioFitas, numEntidades);
    }
}
