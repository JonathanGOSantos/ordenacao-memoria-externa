import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class QuickSortTest {

    @Test
    void ordenarPadrao() {
        String entrada = """
                http://www.google.com 3
                http://www.uol.com.br 5
                http://progiv.ifmg.edu.br 6
                http://www.sabara.ifmg.edu.br 1
                http://www.ifmg.edu.br/cursos 2
                """;
        String saidaEsperada = """
                http://progiv.ifmg.edu.br 6
                http://www.uol.com.br 5
                http://www.google.com 3
                http://www.ifmg.edu.br/cursos 2
                http://www.sabara.ifmg.edu.br 1
                """;

        List<Entidade> entradaList = Arrays.stream(entrada.split("\n")).map(Entidade::deLinha).toList();
        Entidade[] entidades = entradaList.toArray(new Entidade[0]);
        QuickSort.ordenar(entidades, entidades.length);

        StringBuilder resultado = new StringBuilder();
        for (Entidade e : entidades) {
            resultado.append(e.paraLinha()).append("\n");
        }

        assertEquals(saidaEsperada, resultado.toString());
    }

    @Test
    void ordenarVetorVazio() {
        Entidade[] entidades = new Entidade[0];
        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);

        assertEquals(0, entidades.length);
        assertEquals(0, metricas.getComparacoes());
        assertEquals(0, metricas.getMovimentacoes());
    }

    @Test
    void ordenarUmElemento() {
        Entidade unica = Entidade.deLinha("http://unica.com 42");
        Entidade[] entidades = {unica};
        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(new Entidade[]{unica}, entidades);
        assertEquals(0, metricas.getComparacoes());
        assertEquals(0, metricas.getMovimentacoes());
    }

    @Test
    void ordenarDoisElementos() {
        Entidade menor = Entidade.deLinha("http://b.com 5");
        Entidade maior = Entidade.deLinha("http://a.com 10");
        Entidade[] entidades = {menor, maior};

        QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(new Entidade[]{maior, menor}, entidades);
    }

    @Test
    void ordenarComEmpatesDeVisitas() {
        Entidade[] entidades = {
                Entidade.deLinha("http://c.com 10"),
                Entidade.deLinha("http://a.com 10"),
                Entidade.deLinha("http://b.com 20"),
                Entidade.deLinha("http://b.com 10"),
                Entidade.deLinha("http://a.com 20")
        };

        Entidade[] esperado = Arrays.copyOf(entidades, entidades.length);
        Arrays.sort(esperado, Collections.reverseOrder());

        QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(esperado, entidades);
    }

    @Test
    void ordenarGrandeCrescente() {
        int n = 10_000;
        Entidade[] entidades = new Entidade[n];
        for (int i = 0; i < n; i++) {
            entidades[i] = Entidade.deLinha("http://site" + i + ".com " + i);
        }

        Entidade[] esperado = Arrays.copyOf(entidades, n);
        Arrays.sort(esperado, Collections.reverseOrder());

        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(esperado, entidades);
        assertTrue(metricas.getComparacoes() > 0);
    }

    @Test
    void ordenarGrandeDecrescente() {
        int n = 10_000;
        Entidade[] entidades = new Entidade[n];
        for (int i = 0; i < n; i++) {
            entidades[i] = Entidade.deLinha("http://site" + i + ".com " + (n - i));
        }

        Entidade[] esperado = Arrays.copyOf(entidades, n);
        Arrays.sort(esperado, Collections.reverseOrder());

        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(esperado, entidades);
        assertTrue(metricas.getComparacoes() > 0);
    }

    @Test
    void ordenarGrandeAleatorioComEmpates() {
        int n = 10000;
        Random random = new Random(42);
        Entidade[] entidades = new Entidade[n];
        for (int i = 0; i < n; i++) {
            int visitas = random.nextInt(500);
            entidades[i] = Entidade.deLinha("http://site" + random.nextInt(100000) + ".com/" + i + " " + visitas);
        }

        Entidade[] esperado = Arrays.copyOf(entidades, n);
        Arrays.sort(esperado, Collections.reverseOrder());

        Metricas metricas = QuickSort.ordenar(entidades, entidades.length);

        assertArrayEquals(esperado, entidades);
        assertTrue(metricas.getComparacoes() > 0);
        assertTrue(metricas.getMovimentacoes() > 0);
    }
}