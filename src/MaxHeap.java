import java.util.NoSuchElementException;

public class MaxHeap {
    private final NoHeap[] heap;
    private final Metricas metricas;

    private int tamanho;

    public MaxHeap(int tamanhoMaximo, Metricas metricas) {
        if (tamanhoMaximo <= 0) throw new IllegalArgumentException("Tamanho do heap não pode ser menor que 1");

        this.heap = new NoHeap[tamanhoMaximo];
        this.metricas = metricas;
    }

    public void inserir(NoHeap no) {
        if (estaCheio()) throw new IllegalStateException("Tamanho máximo do heap já atingido.");
        heap[tamanho] = no;
        metricas.registrarMovimentacao();
        subir(tamanho);
        tamanho += 1;
    }

    public NoHeap extrairMax() {
        if (estaVazio()) throw new NoSuchElementException("Não há elementos no heap para ser extraído.");
        NoHeap max = heap[0];
        tamanho--;
        heap[0] = heap[tamanho];
        heap[tamanho] = null;
        if (tamanho > 0) {
            metricas.registrarMovimentacao();
            descer(0);
        }
        return max;
    }

    public boolean estaVazio() {
        return tamanho == 0;
    }

    public boolean estaCheio() {
        return tamanho == heap.length;
    }

    private void subir(int i) {
        while (i > 0 && comparar(i, pai(i)) > 0) {
            trocar(i, pai(i));
            i = pai(i);
        }
    }

    private void descer(int i) {
        int maior = i;
        int esq = filhoEsquerdo(i);
        int dir = filhoDireito(i);
        if (esq < tamanho && comparar(esq, maior) > 0) {
            maior = esq;
        }
        if (dir < tamanho && comparar(dir, maior) > 0) {
            maior = dir;
        }
        if (maior != i) {
            trocar(maior, i);
            descer(maior);
        }
    }

    private int comparar(int a, int b) {
        metricas.registrarComparacao();
        return heap[a].compareTo(heap[b]);
    }

    private void trocar(int a, int b) {
        NoHeap aux = heap[a];
        heap[a] = heap[b];
        metricas.registrarMovimentacao();
        heap[b] = aux;
        metricas.registrarMovimentacao();
    }

    private int pai(int i) {
        return (i - 1) / 2;
    }

    private int filhoEsquerdo(int i) {
        return 2 * i + 1;
    }

    private int filhoDireito(int i) {
        return 2 * i + 2;
    }
}
