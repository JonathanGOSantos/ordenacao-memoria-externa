import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GeradorFitasTest {

    @Test
    void gerarFitasComUltimoBlocoIncompleto(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path dirFitas = tempDir.resolve("fitas");

        Files.writeString(entrada, """
                http://www.google.com 3
                http://www.uol.com.br 5
                http://progiv.ifmg.edu.br 6
                http://www.sabara.ifmg.edu.br 1
                http://www.ifmg.edu.br/cursos 2""");

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 2);

        assertEquals(3, gerador.getQuantidadeFitasGeradas());
        assertEquals(
                "http://www.uol.com.br 5\nhttp://www.google.com 3\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 1))
        );
        assertEquals(
                "http://progiv.ifmg.edu.br 6\nhttp://www.sabara.ifmg.edu.br 1\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 2))
        );
        assertEquals(
                "http://www.ifmg.edu.br/cursos 2\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 3))
        );
        assertFalse(Files.exists(GeradorFitas.caminhoFita(dirFitas, 4)));
        assertTrue(gerador.getMetricas().getComparacoes() > 0);
        assertTrue(gerador.getMetricas().getTempoTotalNs() > 0);
    }

    @Test
    void gerarFitasMultiploExato(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path dirFitas = tempDir.resolve("fitas");

        Files.writeString(entrada, """
                http://a.com 1
                http://b.com 4
                http://c.com 2
                http://d.com 3
                """);

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 2);

        assertEquals(2, gerador.getQuantidadeFitasGeradas());
        assertEquals(
                "http://b.com 4\nhttp://a.com 1\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 1))
        );
        assertEquals(
                "http://d.com 3\nhttp://c.com 2\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 2))
        );
        assertFalse(Files.exists(GeradorFitas.caminhoFita(dirFitas, 3)));
    }

    @Test
    void gerarFitasArquivoVazio(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("vazio.txt");
        Path dirFitas = tempDir.resolve("fitas");
        Files.writeString(entrada, "");

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 3);

        assertEquals(0, gerador.getQuantidadeFitasGeradas());
        assertFalse(Files.exists(GeradorFitas.caminhoFita(dirFitas, 1)));
    }

    @Test
    void gerarFitasIgnoraLinhasEmBranco(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("com_brancos.txt");
        Path dirFitas = tempDir.resolve("fitas");

        Files.writeString(entrada, "\nhttp://b.com 5\n   \nhttp://a.com 5\n\n");

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 2);

        assertEquals(1, gerador.getQuantidadeFitasGeradas());
        assertEquals(
                "http://a.com 5\nhttp://b.com 5\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 1))
        );
    }

    @Test
    void gerarFitasTudoCabeEmMemoria(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("pequeno.txt");
        Path dirFitas = tempDir.resolve("fitas");

        Files.writeString(entrada, """
                http://www.google.com 3
                http://www.uol.com.br 5
                http://progiv.ifmg.edu.br 6
                http://www.sabara.ifmg.edu.br 1
                http://www.ifmg.edu.br/cursos 2
                """);

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 10);

        assertEquals(1, gerador.getQuantidadeFitasGeradas());
        assertEquals("""
                        http://progiv.ifmg.edu.br 6
                        http://www.uol.com.br 5
                        http://www.google.com 3
                        http://www.ifmg.edu.br/cursos 2
                        http://www.sabara.ifmg.edu.br 1
                        """,
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 1))
        );
        assertTrue(gerador.getMetricas().getComparacoes() > 0);
    }

    @Test
    void gerarFitasNumEntidadesInvalido(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path dirFitas = tempDir.resolve("fitas");
        Files.writeString(entrada, "http://a.com 1\n");

        assertThrows(IllegalArgumentException.class, () -> GeradorFitas.gerar(entrada, dirFitas, 0));
        assertThrows(IllegalArgumentException.class, () -> GeradorFitas.gerar(entrada, dirFitas, -5));
        assertThrows(IllegalArgumentException.class, () -> GeradorFitas.gerar(entrada, dirFitas, 2, 1));
    }

    @Test
    void gerarFitasComLimiteDeFitasDistribuiCiclicamente(@TempDir Path tempDir) throws IOException {
        Path entrada = tempDir.resolve("entrada.txt");
        Path dirFitas = tempDir.resolve("fitas");

        Files.writeString(entrada, """
                http://a.com 1
                http://b.com 5
                http://c.com 2
                http://d.com 6
                http://e.com 3
                """);

        GeradorFitas gerador = GeradorFitas.gerar(entrada, dirFitas, 2, 2);

        assertEquals(2, gerador.getQuantidadeFitasGeradas());
        assertEquals(3, gerador.getQuantidadeRodadasGeradas());
        assertEquals(5, gerador.getTotalEntidades());
        assertEquals(
                "http://b.com 5\nhttp://a.com 1\nhttp://e.com 3\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 1))
        );
        assertEquals(
                "http://d.com 6\nhttp://c.com 2\n",
                Files.readString(GeradorFitas.caminhoFita(dirFitas, 2))
        );
        assertFalse(Files.exists(GeradorFitas.caminhoFita(dirFitas, 3)));
    }
}
