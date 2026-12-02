import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class Main {

    public static void main(String[] args) {
        if (args.length < 3 || args.length > 4) {
            imprimirUso();
            System.exit(1);
        }

        Path arquivoEntrada = Path.of(args[0]);
        Path arquivoSaida = Path.of(args[1]);
        int numEntidades;
        int numFitas = 0;

        try {
            numEntidades = Integer.parseInt(args[2]);
            if (args.length == 4) {
                numFitas = Integer.parseInt(args[3]);
            }
        } catch (NumberFormatException e) {
            System.err.println("Erro: os parâmetros numéricos devem ser inteiros válidos.");
            imprimirUso();
            System.exit(1);
            return;
        }

        if (numEntidades <= 0) {
            System.err.println("Erro: NUM_ENTIDADES deve ser um inteiro positivo (>= 1).");
            System.exit(1);
        }

        if (args.length == 4 && numFitas < 2) {
            System.err.println("Erro: NUM_FITAS (f) deve ser um inteiro maior ou igual a 2.");
            System.exit(1);
        }

        if (!Files.exists(arquivoEntrada) || !Files.isRegularFile(arquivoEntrada)) {
            System.err.println("Erro: arquivo de entrada não encontrado: " + arquivoEntrada);
            System.exit(1);
        }

        try {
            ResultadoOrdenacao resultado = args.length == 4
                    ? OrdenadorExterno.ordenar(arquivoEntrada, arquivoSaida, numEntidades, numFitas)
                    : OrdenadorExterno.ordenar(arquivoEntrada, arquivoSaida, numEntidades);

            imprimirResumo(resultado);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Erro durante a ordenação externa: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void imprimirUso() {
        System.err.println("Uso: java Main <arquivo_entrada> <arquivo_saida> <num_entidades> [num_fitas]");
        System.err.println("  arquivo_entrada : caminho do arquivo com as entidades (URL visitas)");
        System.err.println("  arquivo_saida   : caminho do arquivo ordenado de saída");
        System.err.println("  num_entidades   : quantidade máxima de entidades em memória principal (m >= 1)");
        System.err.println("  num_fitas       : (opcional) número máximo de fitas de entrada (f >= 2; padrão: ceil(n/m))");
    }

    private static void imprimirResumo(ResultadoOrdenacao r) {
        System.out.printf(Locale.US, "Entidades ordenadas: %d%n", r.totalEntidades());
        System.out.printf(Locale.US, "Rodadas geradas: %d | Fitas utilizadas: %d | Passadas: %d%n",
                r.quantidadeRodadas(), r.quantidadeFitas(), r.quantidadePassadas());
        System.out.printf(Locale.US, "Fase 1 (Geração)      - Tempo: %.3f ms | Comparações: %d | Movimentações: %d%n",
                r.metricasGeracao().getTempoMs(),
                r.metricasGeracao().getComparacoes(),
                r.metricasGeracao().getMovimentacoes());
        System.out.printf(Locale.US, "Fase 2 (Intercalação) - Tempo: %.3f ms | Comparações: %d | Movimentações: %d%n",
                r.metricasIntercalacao().getTempoMs(),
                r.metricasIntercalacao().getComparacoes(),
                r.metricasIntercalacao().getMovimentacoes());
        System.out.printf(Locale.US, "Total                 - Tempo: %.3f ms | Comparações: %d | Movimentações: %d%n",
                r.metricasTotal().getTempoMs(),
                r.metricasTotal().getComparacoes(),
                r.metricasTotal().getMovimentacoes());
    }
}
