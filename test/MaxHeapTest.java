import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MaxHeapTest {

    @Test
    void tamanhoInvalidoLancaExcecao() {
        Metricas m = new Metricas();
        assertThrows(IllegalArgumentException.class, () -> new MaxHeap(0, m));
        assertThrows(IllegalArgumentException.class, () -> new MaxHeap(-3, m));
    }

    @Test
    void extrairDeHeapVazioLancaExcecao() {
        MaxHeap heap = new MaxHeap(3, new Metricas());
        assertTrue(heap.estaVazio());
        assertThrows(NoSuchElementException.class, heap::extrairMax);
    }

    @Test
    void inserirEmHeapCheioLancaExcecao() {
        MaxHeap heap = new MaxHeap(2, new Metricas());
        heap.inserir(new NoHeap(Entidade.deLinha("http://a.com 1"), 1));
        heap.inserir(new NoHeap(Entidade.deLinha("http://b.com 2"), 2));

        assertTrue(heap.estaCheio());
        assertThrows(IllegalStateException.class,
                () -> heap.inserir(new NoHeap(Entidade.deLinha("http://c.com 3"), 3)));
    }

    @Test
    void capacidadeUm() {
        MaxHeap heap = new MaxHeap(1, new Metricas());
        NoHeap unico = new NoHeap(Entidade.deLinha("http://unico.com 42"), 1);

        heap.inserir(unico);
        assertTrue(heap.estaCheio());
        assertFalse(heap.estaVazio());

        assertEquals(unico, heap.extrairMax());
        assertTrue(heap.estaVazio());
    }

    @Test
    void extrairEmOrdemComEmpatesEPreservandoIndiceFita() {
        Metricas metricas = new Metricas();
        MaxHeap heap = new MaxHeap(5, metricas);

        NoHeap n1 = new NoHeap(Entidade.deLinha("http://c.com 10"), 1);
        NoHeap n2 = new NoHeap(Entidade.deLinha("http://a.com 10"), 2);
        NoHeap n3 = new NoHeap(Entidade.deLinha("http://b.com 20"), 3);
        NoHeap n4 = new NoHeap(Entidade.deLinha("http://b.com 10"), 4);
        NoHeap n5 = new NoHeap(Entidade.deLinha("http://a.com 20"), 5);

        heap.inserir(n1);
        heap.inserir(n2);
        heap.inserir(n3);
        heap.inserir(n4);
        heap.inserir(n5);

        assertEquals(n5, heap.extrairMax());
        assertEquals(n3, heap.extrairMax());
        assertEquals(n2, heap.extrairMax());
        assertEquals(n4, heap.extrairMax());
        assertEquals(n1, heap.extrairMax());
        assertTrue(heap.estaVazio());
        assertTrue(metricas.getComparacoes() > 0);
        assertTrue(metricas.getMovimentacoes() > 0);
    }

    @Test
    void simulacaoIntercalacaoComInsercoesEExtracoesAlternadas() {
        // Simula o exemplo da página 4 do enunciado (4 fitas já ordenadas)
        int[][] fitas = {
                {8, 7, 4, 3, 2, 1},
                {16, 12, 10, 9, 8, 4},
                {14, 12, 9, 6, 4, 1},
                {29, 18, 14, 12, 9, 8}
        };
        int[] ponteiros = new int[fitas.length];

        MaxHeap heap = new MaxHeap(fitas.length, new Metricas());
        for (int f = 0; f < fitas.length; f++) {
            heap.inserir(new NoHeap(Entidade.deLinha("http://p.com " + fitas[f][0]), f));
            ponteiros[f] = 1;
        }

        long[] resultado = new long[24];
        int idx = 0;
        while (!heap.estaVazio()) {
            NoHeap max = heap.extrairMax();
            resultado[idx++] = max.entidade().getVisitas();

            int f = max.indiceFita();
            if (ponteiros[f] < fitas[f].length) {
                heap.inserir(new NoHeap(Entidade.deLinha("http://p.com " + fitas[f][ponteiros[f]]), f));
                ponteiros[f]++;
            }
        }

        long[] esperado = {29, 18, 16, 14, 14, 12, 12, 12, 10, 9, 9, 9, 8, 8, 8, 7, 6, 4, 4, 4, 3, 2, 1, 1};
        assertArrayEquals(esperado, resultado);
    }

    @Test
    void grandeVolumeAleatorio() {
        int n = 1_000;
        Random random = new Random(42);
        Metricas metricas = new Metricas();
        MaxHeap heap = new MaxHeap(n, metricas);

        Entidade[] entrada = new Entidade[n];
        for (int i = 0; i < n; i++) {
            entrada[i] = Entidade.deLinha("http://site" + random.nextInt(10_000) + ".com/" + i + " " + random.nextInt(200));
            heap.inserir(new NoHeap(entrada[i], i));
        }

        Entidade[] esperado = Arrays.copyOf(entrada, n);
        Arrays.sort(esperado, Collections.reverseOrder());

        Entidade[] resultado = new Entidade[n];
        for (int i = 0; i < n; i++) {
            resultado[i] = heap.extrairMax().entidade();
        }

        assertTrue(heap.estaVazio());
        assertArrayEquals(esperado, resultado);
        assertTrue(metricas.getComparacoes() > 0);
        assertTrue(metricas.getMovimentacoes() > 0);
    }
}
