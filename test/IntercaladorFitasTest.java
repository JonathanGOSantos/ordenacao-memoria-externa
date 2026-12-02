import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class IntercaladorFitasTest {

    @Test
    void intercalarExemploDoEnunciadoQuatroFitas(@TempDir Path tempDir) throws IOException {
        Path dirFitas = tempDir.resolve("fitas");
        Files.createDirectories(dirFitas);
        Path saida = tempDir.resolve("saida.txt");

        // Exemplo da página 4 do enunciado (4 fitas ordenadas com 6 entidades cada)
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 1),
                "http://p.com 8\nhttp://p.com 7\nhttp://p.com 4\nhttp://p.com 3\nhttp://p.com 2\nhttp://p.com 1\n");
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 2),
                "http://p.com 16\nhttp://p.com 12\nhttp://p.com 10\nhttp://p.com 9\nhttp://p.com 8\nhttp://p.com 4\n");
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 3),
                "http://p.com 14\nhttp://p.com 12\nhttp://p.com 9\nhttp://p.com 6\nhttp://p.com 4\nhttp://p.com 1\n");
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 4),
                "http://p.com 29\nhttp://p.com 18\nhttp://p.com 14\nhttp://p.com 12\nhttp://p.com 9\nhttp://p.com 8\n");

        IntercaladorFitas intercalador = IntercaladorFitas.intercalar(dirFitas, 4, saida);

        String esperado = """
                http://p.com 29
                http://p.com 18
                http://p.com 16
                http://p.com 14
                http://p.com 14
                http://p.com 12
                http://p.com 12
                http://p.com 12
                http://p.com 10
                http://p.com 9
                http://p.com 9
                http://p.com 9
                http://p.com 8
                http://p.com 8
                http://p.com 8
                http://p.com 7
                http://p.com 6
                http://p.com 4
                http://p.com 4
                http://p.com 4
                http://p.com 3
                http://p.com 2
                http://p.com 1
                http://p.com 1
                """;

        assertEquals(esperado, Files.readString(saida));
        assertEquals(1, intercalador.getQuantidadePassadas());
        assertTrue(intercalador.getMetricas().getComparacoes() > 0);
        assertTrue(intercalador.getMetricas().getMovimentacoes() > 0);
        assertTrue(intercalador.getMetricas().getTempoTotalNs() > 0);
    }

    @Test
    void intercalarComDesempateAlfabetico(@TempDir Path tempDir) throws IOException {
        Path dirFitas = tempDir.resolve("fitas");
        Files.createDirectories(dirFitas);
        Path saida = tempDir.resolve("saida.txt");

        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 1),
                "http://b.com 10\nhttp://d.com 5\n");
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 2),
                "http://a.com 10\nhttp://c.com 10\nhttp://a.com 5\n");

        IntercaladorFitas.intercalar(dirFitas, 2, saida);

        String esperado = """
                http://a.com 10
                http://b.com 10
                http://c.com 10
                http://a.com 5
                http://d.com 5
                """;
        assertEquals(esperado, Files.readString(saida));
    }

    @Test
    void intercalarZeroFitasCriaArquivoVazio(@TempDir Path tempDir) throws IOException {
        Path dirFitas = tempDir.resolve("fitas");
        Path saida = tempDir.resolve("sub/saida.txt");

        IntercaladorFitas intercalador = IntercaladorFitas.intercalar(dirFitas, 0, saida);

        assertEquals(0, intercalador.getQuantidadePassadas());
        assertTrue(Files.exists(saida));
        assertEquals("", Files.readString(saida));
    }

    @Test
    void intercalarUmaFita(@TempDir Path tempDir) throws IOException {
        Path dirFitas = tempDir.resolve("fitas");
        Files.createDirectories(dirFitas);
        Path saida = tempDir.resolve("saida.txt");

        String conteudo = "http://a.com 10\nhttp://b.com 5\n";
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 1), conteudo);

        IntercaladorFitas intercalador = IntercaladorFitas.intercalar(dirFitas, 1, saida);

        assertEquals(1, intercalador.getQuantidadePassadas());
        assertEquals(conteudo, Files.readString(saida));
    }

    @Test
    void intercalarMultiplasPassadasDuasFitas(@TempDir Path tempDir) throws IOException {
        Path dirFitas = tempDir.resolve("fitas");
        Files.createDirectories(dirFitas);
        Path saida = tempDir.resolve("saida.txt");

        // Mesmo exemplo de 24 elementos (4 blocos de 6) distribuído em 2 fitas (2 blocos por fita)
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 1),
                "http://p.com 8\nhttp://p.com 7\nhttp://p.com 4\nhttp://p.com 3\nhttp://p.com 2\nhttp://p.com 1\n" +
                "http://p.com 14\nhttp://p.com 12\nhttp://p.com 9\nhttp://p.com 6\nhttp://p.com 4\nhttp://p.com 1\n");
        Files.writeString(GeradorFitas.caminhoFita(dirFitas, 2),
                "http://p.com 16\nhttp://p.com 12\nhttp://p.com 10\nhttp://p.com 9\nhttp://p.com 8\nhttp://p.com 4\n" +
                "http://p.com 29\nhttp://p.com 18\nhttp://p.com 14\nhttp://p.com 12\nhttp://p.com 9\nhttp://p.com 8\n");

        IntercaladorFitas intercalador = IntercaladorFitas.intercalar(dirFitas, 2, 4, 6, saida);

        String esperado = """
                http://p.com 29
                http://p.com 18
                http://p.com 16
                http://p.com 14
                http://p.com 14
                http://p.com 12
                http://p.com 12
                http://p.com 12
                http://p.com 10
                http://p.com 9
                http://p.com 9
                http://p.com 9
                http://p.com 8
                http://p.com 8
                http://p.com 8
                http://p.com 7
                http://p.com 6
                http://p.com 4
                http://p.com 4
                http://p.com 4
                http://p.com 3
                http://p.com 2
                http://p.com 1
                http://p.com 1
                """;

        assertEquals(esperado, Files.readString(saida));
        assertEquals(2, intercalador.getQuantidadePassadas());
        assertFalse(Files.exists(dirFitas.resolve("fita-saida.txt")));
    }

    @Test
    void parametrosInvalidosLancamExcecao(@TempDir Path tempDir) {
        Path dirFitas = tempDir.resolve("fitas");
        Path saida = tempDir.resolve("saida.txt");

        assertThrows(IllegalArgumentException.class, () -> IntercaladorFitas.intercalar(dirFitas, -1, saida));
        assertThrows(IllegalArgumentException.class, () -> IntercaladorFitas.intercalar(dirFitas, 1, 3, 5, saida));
        assertThrows(IllegalArgumentException.class, () -> IntercaladorFitas.intercalar(dirFitas, 2, 4, 0, saida));
    }
}
