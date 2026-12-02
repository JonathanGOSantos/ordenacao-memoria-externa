public record ResultadoOrdenacao(
        long totalEntidades,
        int quantidadeRodadas,
        int quantidadeFitas,
        int quantidadePassadas,
        Metricas metricasGeracao,
        Metricas metricasIntercalacao,
        Metricas metricasTotal
) {
}
