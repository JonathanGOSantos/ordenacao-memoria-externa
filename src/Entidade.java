import java.util.Objects;

public class Entidade implements Comparable<Entidade> {
    private final String url;
    private final long visitas;

    private Entidade(String url, long visitas) {
        this.url = url;
        this.visitas = visitas;
    }

    public static Entidade deLinha(String linha) {
        int divisor = linha.lastIndexOf(' ');
        String url = linha.substring(0, divisor);
        long visitas = Long.parseLong(linha.substring(divisor + 1));
        return new Entidade(url, visitas);
    }

    public String getUrl() {
        return url;
    }

    public long getVisitas() {
        return visitas;
    }

    public String paraLinha() {
        return url + " " + visitas;
    }

    /**
     * Quicksort deve ordernar em ordem decrescente.
     * Max-Heap normal.
     */
    @Override
    public int compareTo(Entidade o) {
        if (this.visitas == o.getVisitas()) {
            return o.getUrl().compareTo(this.url);
        }
        return Long.compare(this.visitas, o.getVisitas());
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Entidade entidade = (Entidade) o;
        return visitas == entidade.visitas && Objects.equals(url, entidade.url);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, visitas);
    }
}
