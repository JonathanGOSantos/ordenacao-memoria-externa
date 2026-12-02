public class Metricas {
    private long comparacoes;
    private long movimentacoes;
    private long tempoInicioNs;
    private long tempoTotalNs;

    public Metricas() {
        this.comparacoes = 0L;
        this.movimentacoes = 0L;
        this.tempoInicioNs = 0L;
        this.tempoTotalNs = 0L;
    }

    public void registrarComparacao() {
        this.comparacoes++;
    }

    public void registrarMovimentacao() {
        this.movimentacoes++;
    }

    public void iniciarTempo() {
        this.tempoInicioNs = System.nanoTime();
    }

    public void pararTempo() {
        this.tempoTotalNs = System.nanoTime() - this.tempoInicioNs;
    }

    public long getComparacoes() {
        return comparacoes;
    }

    public long getMovimentacoes() {
        return movimentacoes;
    }

    public long getTempoInicioNs() {
        return tempoInicioNs;
    }

    public long getTempoTotalNs() {
        return tempoTotalNs;
    }

    public double getTempoMs() {
        return tempoTotalNs / 1_000_000.0;
    }

    public void acumular(Metricas outra) {
        this.movimentacoes += outra.getMovimentacoes();
        this.comparacoes += outra.getComparacoes();
    }

    public static Metricas combinar(Metricas a, Metricas b) {
        Metricas total = new Metricas();
        total.comparacoes = a.comparacoes + b.comparacoes;
        total.movimentacoes = a.movimentacoes + b.movimentacoes;
        total.tempoTotalNs = a.tempoTotalNs + b.tempoTotalNs;
        return total;
    }
}
