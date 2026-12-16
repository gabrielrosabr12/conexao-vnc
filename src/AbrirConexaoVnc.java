import javax.swing.JOptionPane;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class AbrirConexaoVnc {

    // Modelo embutido dentro do .jar
    private static final String RECURSO_INTERNO = "/conexao.vnc";
    private static final Path PASTA_SALVAS = Path.of("conexoes_salvas");

    public static void main(String[] args) {
        String[] opcoes = {"Escritório", "Filial", "Rede salva"};

        // Popup para o usuario selecionar a tela que vai usar
        int escolha = JOptionPane.showOptionDialog(
                null,
                "Selecione o local da conexão:",
                "Tipo de Conexão",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                opcoes,
                opcoes[0]
        );

        // Se o usuario escolher a segunda opção, abre o popup para escolher rede salva
        if (escolha == 2) {
            abrirRedeSalva();
            return;
        }

        // Se a escolha nao for escritorio nem filial, sai do programa.
        if (escolha != 0 && escolha != 1) {
            return;
        }

        // Defino a string do novo host
        String novoHost;

        // Se a escolha for escritorio, vai pedir so o numero da maquina
        if (escolha == 0) {
            String ipMaquina = pedirValor("Digite o IP da máquina (ex.: 111):");
            if (ipMaquina == null) return;
            novoHost = "172.20.153." + ipMaquina.trim();
        } else { // Caso contrario vai pedir o numero da filial quanto o numero da maquina
            String numFilial = pedirValor("Digite o número da filial (ex.: 12):");
            if (numFilial == null) return;
            String ipMaquina = pedirValor("Digite o IP da máquina (ex.: 3):");
            if (ipMaquina == null) return;
            novoHost = "172.21." + numFilial.trim() + "." + ipMaquina.trim();
        }

        // Gera uma variavel nula que vai ser um arquivo temporario
        Path arquivoTemp = null;

        try {
            // Lista de strings que vai receber os parametros que existem no modelo conexao.vnc
            List<String> linhasModelo = lerModeloInterno(RECURSO_INTERNO);

            // Aqui ele atualiza essas linhas para o host desejado
            List<String> linhasAtualizadas = atualizarHost(linhasModelo, novoHost);

            // Cria um arquivo temporario colocando o prefixo e o sufixo
            arquivoTemp = Files.createTempFile("conexao_vnc_", ".vnc");

            // Escreve no arquivo temporario todas as linhas com a codificacao UTF-8
            Files.write(arquivoTemp, linhasAtualizadas, StandardCharsets.UTF_8);

            abrirArquivoVnc(arquivoTemp.toFile());

            String[] botoesAposConexao = {"Salvar com apelido", "Não salvar"};
            int acao = JOptionPane.showOptionDialog(
                    null,
                    "Conexão aberta para " + novoHost + ".\nQuando terminar, escolha o que fazer:",
                    "Sessão VNC",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null,
                    botoesAposConexao,
                    botoesAposConexao[0]
            );

            if (acao == 0) {
                salvarComApelido(arquivoTemp, novoHost);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    null,
                    "Erro ao gerar ou abrir o arquivo .vnc:\n" + e.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
            );
        } finally {
            if (arquivoTemp != null) {
                try {
                    Files.deleteIfExists(arquivoTemp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static void abrirRedeSalva() {
        // Verifica se não existe um diretorio chamado conexoes_salvas
        if (!Files.isDirectory(PASTA_SALVAS)) {
            JOptionPane.showMessageDialog(
                    null,
                    "Nenhuma rede salva encontrada ainda.\nA pasta será criada quando você salvar uma conexão.",
                    "Redes Salvas",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Se existir ele vai armazenar em uma lista de endereços
        List<Path> arquivosVnc = new ArrayList<>();

        // Vai tentar salvar uma stream de endereços listados em conexoes_salvas
        try (Stream<Path> stream = Files.list(PASTA_SALVAS)) {
            // Nessa stream vai filtrar por arquivos que contenham o final com ".vnc"
            stream.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".vnc"))
                    // Vai Ordenar de forma decrescente pelo nome
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()))
                    // No final vai adicionar na variavel
                    .forEach(arquivosVnc::add);
        } catch (IOException e) {

            // Se der erro aparece a mensagem de erro na tela
            JOptionPane.showMessageDialog(
                    null,
                    "Erro ao listar conexões salvas:\n" + e.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
            );

            // Após a mensagem sai do escopo do metodo
            return;
        }

        // Se a lista de arquivos for em branco,
        // vai aparecer uma mensagem falando que nao tem nenhum arquivo salvo
        if (arquivosVnc.isEmpty()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Não há nenhum arquivo .vnc salvo em:\n" + PASTA_SALVAS.toAbsolutePath(),
                    "Redes Salvas",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Agora vai criar um array de strings que vai ser o nome de cada apelido dos arquivos salvos
        // O tamanho desse array vai ser com base na quantidade de arquivos listados dentro da pasta
        String[] rotulos = new String[arquivosVnc.size()];

        // Loop percorrendo pelos arquivos e alterando os nomes salvos
        for (int i = 0; i < arquivosVnc.size(); i++) {
            rotulos[i] = formatarApelidoExibicao(arquivosVnc.get(i).getFileName().toString());
        }

        // Aparece o dialogo para selecionar um dos apelidos
        Object selecionado = JOptionPane.showInputDialog(
                null,
                "Escolha uma rede salva:",
                "Abrir Rede Salva",
                JOptionPane.QUESTION_MESSAGE,
                null,
                rotulos,
                rotulos[0]
        );

        if (selecionado == null) {
            return;
        }

        // Percorre pelos rotulos para descobrir qual foi selecionado pelo usuario com base no apelido
        for (int i = 0; i < rotulos.length; i++) {
            if (rotulos[i].equals(selecionado)) {
                try {
                    abrirArquivoVnc(arquivosVnc.get(i).toFile());
                } catch (IOException e) {
                    JOptionPane.showMessageDialog(
                            null,
                            "Erro ao abrir conexão salva:\n" + e.getMessage(),
                            "Erro",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
                return;
            }
        }
    }

    // Funcao para alterar os nomes salvos, basicamente remove o suffixo e retira os underlines
    private static String formatarApelidoExibicao(String nomeArquivo) {
        String semExtensao = nomeArquivo.substring(0, nomeArquivo.length() - 4);
        return semExtensao.replace('_', ' ');
    }

    private static void abrirArquivoVnc(File arquivo) throws IOException {
        // Se for um arquivo desktop e for executavel vai abrir ele
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            throw new IOException("Abertura automática de arquivos .vnc não é suportada neste ambiente.");
        }
        Desktop.getDesktop().open(arquivo);
    }


    private static List<String> lerModeloInterno(String caminhoRecurso) throws IOException {
        // Procura o arquivo dentro do jar gerado
        try (InputStream in = AbrirConexaoVnc.class.getResourceAsStream(caminhoRecurso)) {
            if (in == null) {
                throw new IOException("Recurso não encontrado dentro do .jar: " + caminhoRecurso);
            }

            String conteudo = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            List<String> linhas = new ArrayList<>();
            for (String linha : conteudo.split("\\R", -1)) {
                linhas.add(linha);
            }
            return linhas;
        }
    }

    private static List<String> atualizarHost(List<String> linhas, String novoHost) throws IOException {
        // Funcao para percorrer a lista de strings e alterar o host
        List<String> atualizadas = new ArrayList<>(linhas.size());
        boolean encontrouHost = false;

        // Se for a linha que tem host ele salva ela ja modificada, caso contrario ele so salva normalmente
        for (String linha : linhas) {
            if (linha.trim().startsWith("host=")) {
                atualizadas.add("host=" + novoHost);
                encontrouHost = true;
            } else {
                atualizadas.add(linha);
            }
        }

        if (!encontrouHost) {
            throw new IOException("Linha 'host=' não encontrada no modelo.");
        }
        return atualizadas;
    }

    private static void salvarComApelido(Path arquivoTemp, String host) throws IOException {
        while (true) {
            String apelido = JOptionPane.showInputDialog(
                    null,
                    "Digite um apelido para o IP " + host + ":",
                    "Apelido da Conexão",
                    JOptionPane.QUESTION_MESSAGE
            );

            if (apelido == null) {
                return;
            }

            String nomeLimpo = sanitizarNomeArquivo(apelido.trim());
            if (nomeLimpo.isEmpty()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Digite um apelido válido com letras ou números.",
                        "Aviso",
                        JOptionPane.WARNING_MESSAGE
                );
                continue;
            }

            Files.createDirectories(PASTA_SALVAS);
            Path destino = PASTA_SALVAS.resolve(nomeLimpo + ".vnc");
            Files.copy(arquivoTemp, destino, StandardCopyOption.REPLACE_EXISTING);

            JOptionPane.showMessageDialog(
                    null,
                    "Conexão salva em:\n" + destino.toAbsolutePath(),
                    "Salvo",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
    }

    private static String sanitizarNomeArquivo(String entrada) {
        return entrada
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
    }

    private static String pedirValor(String mensagem) {
        while (true) {
            String entrada = JOptionPane.showInputDialog(
                    null,
                    mensagem,
                    "Dados da Conexão",
                    JOptionPane.QUESTION_MESSAGE
            );
            if (entrada == null) {
                return null;
            }

            String limpo = entrada.trim();
            if (!limpo.isEmpty()) {
                return limpo;
            }

            JOptionPane.showMessageDialog(
                    null,
                    "O campo não pode ficar vazio.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }
}