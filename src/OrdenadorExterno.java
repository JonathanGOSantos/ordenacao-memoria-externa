import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class OrdenadorExterno {

    private OrdenadorExterno() {
    }

    public static ResultadoOrdenacao ordenar(
            Path arquivoEntrada,
            Path arquivoSaida,
            int numEntidades
    ) throws IOException {
        return ordenarComDiretorioTemporario(arquivoEntrada, arquivoSaida, numEntidades, 0);
    }

    public static ResultadoOrdenacao ordenar(
            Path arquivoEntrada,
            Path arquivoSaida,
            int numEntidades,
            int numFitas
    ) throws IOException {
        if (numFitas < 2) {
            throw new IllegalArgumentException("'numFitas' não pode ser menor que 2.");
        }
        return ordenarComDiretorioTemporario(arquivoEntrada, arquivoSaida, numEntidades, numFitas);
    }

    public static ResultadoOrdenacao ordenar(
            Path arquivoEntrada,
            Path arquivoSaida,
            Path diretorioFitas,
            int numEntidades
    ) throws IOException {
        return executarOrdenacao(arquivoEntrada, arquivoSaida, diretorioFitas, numEntidades, 0);
    }

    public static ResultadoOrdenacao ordenar(
            Path arquivoEntrada,
            Path arquivoSaida,
            Path diretorioFitas,
            int numEntidades,
            int numFitas
    ) throws IOException {
        if (numFitas < 2) {
            throw new IllegalArgumentException("'numFitas' não pode ser menor que 2.");
        }
        return executarOrdenacao(arquivoEntrada, arquivoSaida, diretorioFitas, numEntidades, numFitas);
    }

    private static ResultadoOrdenacao ordenarComDiretorioTemporario(
            Path arquivoEntrada,
            Path arquivoSaida,
            int numEntidades,
            int numFitas
    ) throws IOException {
        if (numEntidades <= 0) {
            throw new IllegalArgumentException("'numEntidades' não pode ser menor que 1.");
        }
        Path diretorioTemporario = Files.createTempDirectory("ordenacao-externa-fitas-");
        try {
            return executarOrdenacao(arquivoEntrada, arquivoSaida, diretorioTemporario, numEntidades, numFitas);
        } finally {
            limparDiretorio(diretorioTemporario);
        }
    }

    private static ResultadoOrdenacao executarOrdenacao(
            Path arquivoEntrada,
            Path arquivoSaida,
            Path diretorioFitas,
            int numEntidades,
            int numFitas
    ) throws IOException {
        GeradorFitas gerador = numFitas == 0
                ? GeradorFitas.gerar(arquivoEntrada, diretorioFitas, numEntidades)
                : GeradorFitas.gerar(arquivoEntrada, diretorioFitas, numEntidades, numFitas);

        IntercaladorFitas intercalador = numFitas == 0
                ? IntercaladorFitas.intercalar(diretorioFitas, gerador.getQuantidadeFitasGeradas(), arquivoSaida)
                : IntercaladorFitas.intercalar(
                        diretorioFitas,
                        gerador.getQuantidadeFitasGeradas(),
                        gerador.getQuantidadeRodadasGeradas(),
                        numEntidades,
                        arquivoSaida
                );

        Metricas metricasGeracao = gerador.getMetricas();
        Metricas metricasIntercalacao = intercalador.getMetricas();
        Metricas metricasTotal = Metricas.combinar(metricasGeracao, metricasIntercalacao);

        return new ResultadoOrdenacao(
                gerador.getTotalEntidades(),
                gerador.getQuantidadeRodadasGeradas(),
                gerador.getQuantidadeFitasGeradas(),
                intercalador.getQuantidadePassadas(),
                metricasGeracao,
                metricasIntercalacao,
                metricasTotal
        );
    }

    private static void limparDiretorio(Path diretorio) {
        if (diretorio == null || !Files.exists(diretorio)) {
            return;
        }
        try (var arquivos = Files.list(diretorio)) {
            arquivos.forEach(arquivo -> {
                try {
                    Files.deleteIfExists(arquivo);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
        try {
            Files.deleteIfExists(diretorio);
        } catch (IOException ignored) {
        }
    }
}
