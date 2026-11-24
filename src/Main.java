public class Main {
    static void testarQuickSort(int tamanhoVetor, boolean crescente) {
        Entidade[] entidades = new Entidade[tamanhoVetor];
        for (int i = 0; i < entidades.length; i++) {
            if (crescente) {
                entidades[i] = Entidade.deLinha("irrelevante " + i);
            } else {
                entidades[i] = Entidade.deLinha("irrelevante " + (tamanhoVetor - i));
            }
        }

        System.out.println("------------------");
        System.out.println("Tamanho: " + tamanhoVetor);
        System.out.println("Ordem: " + (crescente ? "crescente" : "decrescente"));
        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);
        System.out.println("Comparações: " + metricas.getComparacoes());
        System.out.println("Movimentações: " + metricas.getMovimentacoes());
        System.out.println("Tempo total: " + metricas.getTempoMs() + "ms");
        System.out.println();
    }

    public static void main(String[] args) {
        testarQuickSort(10, true);
        testarQuickSort(10, false);
        testarQuickSort(25, true);
        testarQuickSort(25, false);
        testarQuickSort(50, true);
        testarQuickSort(50, false);
        testarQuickSort(100, true);
        testarQuickSort(100, false);
    }
}
