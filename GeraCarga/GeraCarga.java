import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gerador de carga para o TP das fitas.
 * 
 * (inspirado no código do prof. Wagner Meira)
 */
public class GeraCarga {

    static interface Observador {
        void gerou(int urlNo);
    }

    private GeradorURLs geradorURLs;
    private String nomeArquivo;
    private int quantidade;
    private int geradas;
    private boolean primeiraLinha;
    private BufferedWriter writer;
    private Observador observador;

    public GeraCarga(String nomeArquivo, int quantidade, Observador observador) throws Exception {
        this(nomeArquivo, quantidade, 3, 1, 100, 30, observador);
    }

    public GeraCarga(String nomeArquivo,
        int quantidade, 
        int mediaProfundidade, int varianciaProfundidade,
        int mediaPopularidade, int varianciaPopularidade,
        Observador observador) throws Exception {
        
        // pre-condicoes
        Precondicoes.checarNaoNulo(nomeArquivo, "Informe o nome do arquivo de saida");
        // arquivo de saida precisa ser "escrevível"
        try {
            writer = Files.newBufferedWriter(new File(nomeArquivo).toPath());
        } catch (IOException e) {
            throw new Exception("Não consegui criar o arquivo: " + nomeArquivo);
        }

        // valores dos parametros precisam ser positivos
        Precondicoes.checarPositivo(quantidade, "Quantidade deve ser positiva.");
        Precondicoes.checarPositivo(mediaProfundidade, "mediaProfundidade deve ser positiva.");
        Precondicoes.checarPositivo(varianciaProfundidade, "varianciaProfundidade deve ser positiva.");
        Precondicoes.checarPositivo(mediaPopularidade, "mediaPopularidade deve ser positiva.");
        Precondicoes.checarPositivo(varianciaPopularidade, "varianciaPopularidade deve ser positiva.");

        // termina de criar o gerador de carga
        this.nomeArquivo = nomeArquivo;
        this.quantidade = quantidade;
        this.geradas = 0;
        this.primeiraLinha = true;
        geradorURLs = new GeradorURLs(mediaProfundidade, varianciaProfundidade, mediaPopularidade, varianciaPopularidade);
        this.observador = observador;
    }

    public void gerarURL() throws IOException {
        String url = geradorURLs.geraProximaURL();
        
        if (!primeiraLinha) {
            writer.newLine();
        } else
            primeiraLinha = false;

        writer.write(url);
        geradas++;
        if (observador != null)
            observador.gerou(geradas);
    }

    public void gerarTodas() throws IOException {
        for (int i = geradas; i < quantidade; i++)
            gerarURL();
        writer.close();
    }

    public static void main(String... args) {
        if (args.length < 2 || args.length > 2 && args.length < 6) {
            System.out.println("GeraCarga gera um arquivo contendo várias URLs com popularidades aleatórias.\n");
            System.out.println("Uso: java GeraCarga <nomeArquivo> <quantidade> [<mediaProfundidade> <varianciaProfundidade> <mediaPopularidade> <varianciaPopularidade>]");
            System.exit(1);
        }
        
        String nomeArquivo = args[0];
        int quantidade = Integer.valueOf(args[1]);
        List<Integer> medias = new ArrayList<>();
        for (int i = 2; i < args.length; i++)
            medias.add(Integer.valueOf(args[i]));

        GeraCarga.Observador observador = new GeraCarga.Observador() {
            public void gerou(int urlNo) {
                System.out.printf("\r%d", urlNo);
            }
        };
        try {
            GeraCarga g;
            if (medias.size() == 4) {
                g = new GeraCarga(nomeArquivo, quantidade, medias.get(0), medias.get(1), medias.get(2), medias.get(3), observador);
            } else {
                g = new GeraCarga(nomeArquivo, quantidade, observador);
            }
            System.out.println("Gerando URLs...");
            g.gerarTodas();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("\n\nERRO: " + e.getMessage());
        }
    }
}

class Precondicoes {
    public static void checarPositivo(int v, String m) {
        if (v < 1)
            throw new IllegalArgumentException(m);
    }
    public static void checarNaoNulo(Object o, String m) {
        if (o == null)
            throw new IllegalArgumentException(m);
    }
}

class GeradorURLs {

	private Random random;
    private int mediaProfundidade;
    private int varianciaProfundidade;
    private int mediaPopularidade;
    private int varianciaPopularidade;

    public GeradorURLs(int mediaProfundidade, int varianciaProfundidade, int mediaPopularidade, int varianciaPopularidade) {
        random = new Random();
        this.mediaProfundidade = mediaProfundidade;
        this.varianciaProfundidade = varianciaProfundidade;
        this.mediaPopularidade = mediaPopularidade;
        this.varianciaPopularidade = varianciaPopularidade;
    }

    /**
     * Gera uma nova URL aleatória no formato
     * http://<servidor>/<caminho>/<arquivo>.html <popularidade>
     * 
     * @return
     */
    public String geraProximaURL() {
        StringBuilder sb = new StringBuilder();
        geraServidor(sb);
        geraURI(sb);
        geraPopularidade(sb);
        return sb.toString();
    }

	/**
     * gera um numero aleatorio
     * (distribuicao normal, media mu e variancia sigma)
     */
    protected double rand(double mu, double sigma) {
		return random.nextGaussian() * sigma + mu;
    }

    protected String geraPalavra(int tam) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tam; i++)
            sb.append( (char)(((char) random.nextInt(26)) + 'a') );
        return sb.toString();
    }

    protected void geraServidor(StringBuilder sb) {
        sb.append("http://");
        int tamServ = (int) rand(3.0, 1.0);
        tamServ = tamServ == 0 ? 1 : tamServ;

        for (int i = 0; i < tamServ; i++) {
            int tamPal = (int) rand(6.0, 2.0);
            tamPal = tamPal < 3 ? 3 : tamPal;
            sb.append(geraPalavra(tamPal))
                .append('.');
        }
        sb.append("com/");
    }

    protected void geraURI(StringBuilder sb) {
        int profund = (int) rand(mediaProfundidade, varianciaProfundidade);
        for (int i = 0; i < profund; i++) {
            int tamPal = (int) rand(6.0, 2.0);
            sb.append(geraPalavra(tamPal))
                .append('/');
        }
        // termina com um arquivo html
        int tamPal = (int) rand(6.0, 2.0);
        sb.append(geraPalavra(tamPal))
            .append(".html");
    }

    protected void geraPopularidade(StringBuilder sb) {
        int pop = -1;
        while (pop<0)
            pop = (int) rand(mediaPopularidade, varianciaPopularidade);
        sb.append(' ')
            .append(pop);
    }
}
