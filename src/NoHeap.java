public record NoHeap(Entidade entidade, int indiceFita) implements Comparable<NoHeap> {
    @Override
    public int compareTo(NoHeap o) {
        return entidade.compareTo(o.entidade);
    }
}
