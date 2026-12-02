import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class OrdenadorExternoTest {

    @Test
    void exemploDoEnunciadoModoPadrao(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path saida = tempDir.resolve("saida.txt");

        Files.writeString(entrada, """
                http://www.google.com 3
                http://www.uol.com.br 5
                http://progiv.ifmg.edu.br 6
                http://www.sabara.ifmg.edu.br 1
                http://www.ifmg.edu.br/cursos 2
                """);

        ResultadoOrdenacao resultado = OrdenadorExterno.ordenar(entrada, saida, 2);

        String esperado = """
                http://progiv.ifmg.edu.br 6
                http://www.uol.com.br 5
                http://www.google.com 3
                http://www.ifmg.edu.br/cursos 2
                http://www.sabara.ifmg.edu.br 1
                """;

        assertEquals(esperado, Files.readString(saida));
        assertEquals(5, resultado.totalEntidades());
        assertEquals(3, resultado.quantidadeRodadas());
        assertEquals(3, resultado.quantidadeFitas());
        assertEquals(1, resultado.quantidadePassadas());
    }

    @Test
    void arquivoVazio(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("vazio.txt");
        Path saida = tempDir.resolve("saida.txt");
        Files.writeString(entrada, "");

        ResultadoOrdenacao resultado = OrdenadorExterno.ordenar(entrada, saida, 5);

        assertEquals("", Files.readString(saida));
        assertEquals(0, resultado.totalEntidades());
        assertEquals(0, resultado.quantidadeRodadas());
        assertEquals(0, resultado.quantidadeFitas());
        assertEquals(0, resultado.quantidadePassadas());
    }

    @Test
    void grandeVolumeAleatorioPadraoEDesafio(@TempDir Path tempDir) throws IOException {
        int n = 2_503; // Não múltiplo de m
        int m = 100;
        Random random = new Random(12345);

        Entidade[] entidades = new Entidade[n];
        StringBuilder sbEntrada = new StringBuilder();
        for (int i = 0; i < n; i++) {
            int visitas = random.nextInt(300);
            String linha = "http://site" + random.nextInt(5000) + ".com/p" + i + ".html " + visitas;
            entidades[i] = Entidade.deLinha(linha);
            sbEntrada.append(linha).append('\n');
        }

        Path entrada = tempDir.resolve("entrada.txt");
        Files.writeString(entrada, sbEntrada.toString());

        Entidade[] ordenadasEsperadas = Arrays.copyOf(entidades, n);
        Arrays.sort(ordenadasEsperadas, Collections.reverseOrder());
        StringBuilder sbEsperado = new StringBuilder();
        for (Entidade e : ordenadasEsperadas) {
            sbEsperado.append(e.paraLinha()).append('\n');
        }
        String esperado = sbEsperado.toString();

        // Modo padrão: ceil(2503 / 100) = 26 fitas, 1 passada
        Path saidaPadrao = tempDir.resolve("saida-padrao.txt");
        ResultadoOrdenacao rPadrao = OrdenadorExterno.ordenar(entrada, saidaPadrao, m);
        assertEquals(esperado, Files.readString(saidaPadrao));
        assertEquals(n, rPadrao.totalEntidades());
        assertEquals(26, rPadrao.quantidadeRodadas());
        assertEquals(26, rPadrao.quantidadeFitas());
        assertEquals(1, rPadrao.quantidadePassadas());

        // Modo desafio com f = 2 fitas: ceil(log_2(26)) = 5 passadas
        Path dirFitas2 = tempDir.resolve("fitas-2");
        Path saidaF2 = tempDir.resolve("saida-f2.txt");
        ResultadoOrdenacao rF2 = OrdenadorExterno.ordenar(entrada, saidaF2, dirFitas2, m, 2);
        assertEquals(esperado, Files.readString(saidaF2));
        assertEquals(26, rF2.quantidadeRodadas());
        assertEquals(2, rF2.quantidadeFitas());
        assertEquals(5, rF2.quantidadePassadas());
        assertTrue(Files.exists(GeradorFitas.caminhoFita(dirFitas2, 1)));
        assertTrue(Files.exists(GeradorFitas.caminhoFita(dirFitas2, 2)));
        assertFalse(Files.exists(GeradorFitas.caminhoFita(dirFitas2, 3)));
        assertFalse(Files.exists(dirFitas2.resolve("fita-saida.txt")));

        // Modo desafio com f = 3 fitas: ceil(log_3(26)) = 3 passadas
        Path saidaF3 = tempDir.resolve("saida-f3.txt");
        ResultadoOrdenacao rF3 = OrdenadorExterno.ordenar(entrada, saidaF3, m, 3);
        assertEquals(esperado, Files.readString(saidaF3));
        assertEquals(3, rF3.quantidadeFitas());
        assertEquals(3, rF3.quantidadePassadas());

        // Modo desafio com f = 50 (> 26 rodadas): apenas 26 fitas usadas e 1 passada
        Path saidaF50 = tempDir.resolve("saida-f50.txt");
        ResultadoOrdenacao rF50 = OrdenadorExterno.ordenar(entrada, saidaF50, m, 50);
        assertEquals(esperado, Files.readString(saidaF50));
        assertEquals(26, rF50.quantidadeFitas());
        assertEquals(1, rF50.quantidadePassadas());
    }

    @Test
    void memoriaMinimaUmElementoComDuasFitas(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path saida = tempDir.resolve("saida.txt");

        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 17; i++) {
            sb.append("http://url").append(i).append(".com ").append(i).append('\n');
        }
        Files.writeString(entrada, sb.toString());

        ResultadoOrdenacao r = OrdenadorExterno.ordenar(entrada, saida, 1, 2);

        StringBuilder esperado = new StringBuilder();
        for (int i = 17; i >= 1; i--) {
            esperado.append("http://url").append(i).append(".com ").append(i).append('\n');
        }

        assertEquals(esperado.toString(), Files.readString(saida));
        assertEquals(17, r.quantidadeRodadas());
        assertEquals(2, r.quantidadeFitas());
        assertEquals(5, r.quantidadePassadas()); // ceil(log_2(17)) = 5
    }

    @Test
    void todasEntidadesEmpatadasEIdenticas(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("iguais.txt");
        Path saida = tempDir.resolve("saida.txt");

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            sb.append("http://igual.com 42\n");
        }
        Files.writeString(entrada, sb.toString());

        OrdenadorExterno.ordenar(entrada, saida, 50, 2);
        assertEquals(sb.toString(), Files.readString(saida));
    }

    @Test
    void parametrosInvalidosLancamExcecao(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path saida = tempDir.resolve("saida.txt");
        Files.writeString(entrada, "http://a.com 1\n");

        assertThrows(IllegalArgumentException.class, () -> OrdenadorExterno.ordenar(entrada, saida, 0));
        assertThrows(IllegalArgumentException.class, () -> OrdenadorExterno.ordenar(entrada, saida, 5, 1));
    }
}
