import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class EntidadeTest {

    @Test
    void compareToVisitasDiferentes() {
        Entidade a = Entidade.deLinha("http://a.com 5");
        Entidade b = Entidade.deLinha("http://b.com 10");
        assertTrue(a.compareTo(b) < 0);
    }

    @Test
    void compareToVisitasIguais() {
        Entidade a = Entidade.deLinha("http://a.com 5");
        Entidade b = Entidade.deLinha("http://b.com 5");
        assertTrue(a.compareTo(b) > 0);
    }

    @Test
    void ordenacao() {
        String entrada = """
                http://www.google.com 3
                http://www.uol.com.br 5
                http://progiv.ifmg.edu.br 6
                http://www.sabara.ifmg.edu.br 1
                http://www.ifmg.edu.br/cursos 2
                """;
        List<Entidade> entidades = Arrays.stream(entrada.split("\n")).map(Entidade::deLinha).sorted(Collections.reverseOrder()).toList();
        String esperado = """
                http://progiv.ifmg.edu.br 6
                http://www.uol.com.br 5
                http://www.google.com 3
                http://www.ifmg.edu.br/cursos 2
                http://www.sabara.ifmg.edu.br 1
                """;
        StringBuilder resultado = new StringBuilder();
        entidades.forEach(e -> resultado.append(e.paraLinha()).append("\n"));

        assertEquals(esperado, resultado.toString());
    }
}