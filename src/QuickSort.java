public class QuickSort {
    private Entidade[] entidades;
    private Metricas metricas;

    private QuickSort(Entidade[] entidades, int fim, Metricas metricas) {
        this.entidades = entidades;
        this.metricas = metricas;
        metricas.iniciarTempo();
        quicksort(0, fim);
        metricas.pararTempo();
    }

    public static Metricas ordenar(Entidade[] entidades, int quantidadeEntidades) {
        Metricas metricas = new Metricas();
        new QuickSort(entidades, quantidadeEntidades - 1, metricas);
        return metricas;
    }

    private void quicksort(int inicio, int fim) {
        if (entidades == null || inicio >= fim) {
            return;
        }
        int divisor = particionar(inicio, fim);
        quicksort(inicio, divisor - 1);
        quicksort(divisor + 1, fim);
    }

    // Pivô: Mediana de 3
    // Particionamento: Lomuto
    private int particionar(int inicio, int fim) {
        int meio = inicio + (fim - inicio) / 2;
        if (entidades[inicio].compareTo(entidades[meio]) < 0) {
            trocar(entidades, inicio, meio);
        }
        metricas.registrarComparacao();

        if (entidades[inicio].compareTo(entidades[fim]) < 0) {
            trocar(entidades, inicio, fim);
        }
        metricas.registrarComparacao();

        if (entidades[meio].compareTo(entidades[fim]) < 0) {
            trocar(entidades, meio, fim);
        }
        metricas.registrarComparacao();

        trocar(entidades, meio, fim);

        int i = inicio - 1;
        for (int j = inicio; j < fim; j++) {
            if (entidades[j].compareTo(entidades[fim]) >= 0) {
                i++;
                trocar(entidades, i, j);
            }
            metricas.registrarComparacao();
        }
        i++;
        trocar(entidades, i, fim);
        return i;
    }

    private void trocar(Entidade[] entidades, int a, int b) {
        if (a == b) return;
        Entidade aux = entidades[a];
        entidades[a] = entidades[b];
        metricas.registrarMovimentacao();
        entidades[b] = aux;
        metricas.registrarMovimentacao();
    }
}
