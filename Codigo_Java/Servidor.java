import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// Servidor do Adota Aí: liga o site (HTML/JS) às classes Java e ao banco MySQL.
public class Servidor {

    private static final int PORTA = 8080;
    private static Path pastaSite;

    // Sessões abertas da Área da ONG (o token fica num cookie do navegador).
    private static final Set<String> sessoes = new HashSet<String>();
    private static final SecureRandom aleatorio = new SecureRandom();

    public static void main(String[] args) throws IOException {
        String pasta = "Codigo_Web";
        if (args.length > 0) {
            pasta = args[0];
        }
        pastaSite = Paths.get(pasta).toAbsolutePath().normalize();
        if (!Files.isDirectory(pastaSite)) {
            System.out.println("Pasta do site não encontrada: " + pastaSite);
            System.out.println("Rode o servidor a partir da pasta principal do projeto.");
            return;
        }

        HttpServer servidor = HttpServer.create(new InetSocketAddress(PORTA), 0);
        servidor.createContext("/api/", Servidor::tratarApi);
        servidor.createContext("/", Servidor::tratarArquivo);
        servidor.setExecutor(null); 
        servidor.start();

        System.out.println("Adota Aí rodando!  Abra no navegador: http://localhost:" + PORTA);
        System.out.println("Área da ONG: http://localhost:" + PORTA + "/login.html  (usuário: ong / senha: adotaai123)");
        System.out.println("Para parar o servidor, aperte Ctrl + C.");
    }

    // =====================================================================
    // API (JSON)
    // =====================================================================

    private static void tratarApi(HttpExchange troca) throws IOException {
        int status = 200;
        String resposta;
        try {
            String metodo = troca.getRequestMethod();
            String[] partes = troca.getRequestURI().getPath().substring("/api/".length()).split("/");
            Map<String, String> dados = lerDados(troca);
            resposta = rotear(troca, metodo, partes, dados);
        } catch (AcessoNegado e) {
            status = 401;
            resposta = Json.erro(e.getMessage());
        } catch (NaoEncontrado e) {
            status = 404;
            resposta = Json.erro(e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            status = 400;
            resposta = Json.erro(e.getMessage());
        } catch (SQLIntegrityConstraintViolationException e) {
            status = 409;
            resposta = Json.erro(traduzirErroDoBanco(e));
        } catch (SQLException e) {
            status = 500;
            System.out.println("Erro no banco: " + e.getMessage());
            resposta = Json.erro("Erro no banco de dados. Confira se o MySQL está ligado e o script foi executado. ("
                + e.getMessage() + ")");
        } catch (Exception e) {
            status = 500;
            e.printStackTrace();
            resposta = Json.erro("Erro inesperado no servidor: " + e.getMessage());
        }
        enviar(troca, status, "application/json; charset=utf-8", resposta.getBytes(StandardCharsets.UTF_8));
    }

    private static String rotear(HttpExchange troca, String metodo, String[] p, Map<String, String> dados)
            throws Exception {
        String recurso = p[0];

        // ---------- Login ----------
        if (recurso.equals("login") && metodo.equals("POST")) {
            return login(troca, dados);
        }
        if (recurso.equals("logout") && metodo.equals("POST")) {
            synchronized (sessoes) {
                sessoes.remove(tokenDaSessao(troca));
            }
            troca.getResponseHeaders().add("Set-Cookie", "sessao=; Path=/; Max-Age=0");
            return Json.ok("Você saiu da Área da ONG.");
        }
        if (recurso.equals("sessao") && metodo.equals("GET")) {
            exigirLogin(troca);
            return Json.ok("Sessão ativa.");
        }

        try (Connection conexao = Conexao.abrir()) {
            ONG ong = ONGDAO.carregar(conexao);

            // ---------- Animais ----------
            if (recurso.equals("animais")) {
                if (p.length == 1 && metodo.equals("GET")) {
                    ArrayList<String> itens = new ArrayList<String>();
                    for (Animal animal : ong.getAnimaisDisponiveis()) {
                        itens.add(Json.animal(animal, ong));
                    }
                    return Json.lista(itens);
                }
                if (p.length == 2 && metodo.equals("GET")) {
                    return Json.animal(buscarAnimal(ong, p[1]), ong);
                }

                exigirLogin(troca); // daqui para baixo, só a ONG
                if (p.length == 1 && metodo.equals("POST")) {
                    Animal animal = criarAnimal(dados, 0);
                    ong.adicionarAnimal(animal);
                    AnimalDAO.inserir(conexao, animal);
                    return Json.animal(animal, ong);
                }
                if (p.length == 2 && metodo.equals("PUT")) {
                    Animal antigo = buscarAnimal(ong, p[1]);
                    Animal novo = criarAnimal(dados, antigo.getCodigo());
                    AnimalDAO.atualizar(conexao, novo);
                    return Json.ok("Animal " + novo.getNome() + " atualizado.");
                }
                if (p.length == 2 && metodo.equals("DELETE")) {
                    Animal animal = buscarAnimal(ong, p[1]);
                    ong.removerAnimal(animal.getCodigo());
                    AnimalDAO.remover(conexao, animal.getCodigo());
                    return Json.ok("Animal " + animal.getNome() + " removido.");
                }
                if (p.length == 3 && p[2].equals("vacinas") && metodo.equals("POST")) {
                    Animal animal = buscarAnimal(ong, p[1]);
                    Vacina vacina = new Vacina(dados.get("nome"), dados.get("fabricante"), dados.get("lote"));
                    vacina.setDataAplicacao(dados.get("dataAplicacao"));
                    animal.adicionarVacina(vacina);
                    AnimalDAO.adicionarVacina(conexao, animal.getCodigo(), vacina);
                    return Json.ok("Vacina adicionada à carteira de " + animal.getNome() + ".");
                }
            }

            // ---------- Adotantes só a ONG ----------
            if (recurso.equals("adotantes")) {
                exigirLogin(troca);
                if (p.length == 1 && metodo.equals("GET")) {
                    ArrayList<String> itens = new ArrayList<String>();
                    for (Adotante adotante : ong.getAdotantes()) {
                        itens.add(Json.adotante(adotante));
                    }
                    return Json.lista(itens);
                }
                if (p.length == 1 && metodo.equals("POST")) {
                    Adotante adotante = criarAdotante(dados);
                    ong.adicionarAdotante(adotante); // regra: CPF não pode repetir
                    AdotanteDAO.inserir(conexao, adotante);
                    return Json.adotante(adotante);
                }
                if (p.length == 2 && metodo.equals("PUT")) {
                    Adotante antigo = buscarAdotante(ong, p[1]);
                    Adotante novo = criarAdotante(dados);
                    novo.setCodigo(antigo.getCodigo());
                    AdotanteDAO.atualizar(conexao, novo);
                    return Json.ok("Adotante " + novo.getNome() + " atualizado.");
                }
                if (p.length == 2 && metodo.equals("DELETE")) {
                    Adotante adotante = buscarAdotante(ong, p[1]);
                    ong.removerAdotante(adotante.getCpf()); // regra: não remove quem tem histórico
                    AdotanteDAO.remover(conexao, adotante.getCodigo());
                    return Json.ok("Adotante " + adotante.getNome() + " removido.");
                }
            }

            // ---------- Adoções ----------
            if (recurso.equals("adocoes")) {
                if (p.length == 1 && metodo.equals("POST")) {
                    return solicitarAdocao(conexao, ong, dados); 
                }
                if (p.length == 2 && p[1].equals("consulta") && metodo.equals("POST")) {
                    return consultarPedidos(ong, dados);        
                }

                exigirLogin(troca);
                if (p.length == 1 && metodo.equals("GET")) {
                    ArrayList<String> itens = new ArrayList<String>();
                    for (Adocao adocao : ong.getHistorico().getRegistrosAdocao()) {
                        itens.add(Json.adocao(adocao, ong));
                    }
                    return Json.lista(itens);
                }
                if (p.length == 3 && metodo.equals("POST")) {
                    int codigo = numero(p[1], "código da adoção");
                    if (p[2].equals("aprovar")) {
                        ong.permitirAdocao(codigo);
                    } else if (p[2].equals("cancelar")) {
                        ong.cancelarAdocao(codigo);
                    } else {
                        throw new NaoEncontrado("Ação desconhecida: " + p[2]);
                    }
                    Adocao adocao = ong.getAdocaoPorCodigo(codigo);
                    AdocaoDAO.atualizarSituacao(conexao, adocao);
                    return Json.adocao(adocao, ong);
                }
            }

            // ---------- Contato ----------
            if (recurso.equals("contato") && metodo.equals("POST")) {
                String nome = obrigatorio(dados, "nome", "nome");
                String email = obrigatorio(dados, "email", "e-mail");
                String texto = obrigatorio(dados, "mensagem", "mensagem");
                if (!email.contains("@")) {
                    throw new IllegalArgumentException("E-mail inválido.");
                }
                MensagemDAO.inserir(conexao, nome, email, texto);
                return Json.ok("Mensagem enviada! Responderemos em breve.");
            }
            if (recurso.equals("mensagens") && metodo.equals("GET")) {
                exigirLogin(troca);
                ArrayList<String> itens = new ArrayList<String>();
                for (String[] m : MensagemDAO.listar(conexao)) {
                    itens.add("{\"codigo\":" + m[0] + ",\"nome\":" + Json.texto(m[1]) + ",\"email\":"
                        + Json.texto(m[2]) + ",\"texto\":" + Json.texto(m[3]) + ",\"data\":" + Json.texto(m[4]) + "}");
                }
                return Json.lista(itens);
            }
        }

        throw new NaoEncontrado("Rota não encontrada: " + metodo + " /api/" + String.join("/", p));
    }

    // Formulário "Quero adotar" (e o da ONG): usa o adotante pelo CPF ou cadastra um novo,
    // e passa pelas regras da ONG antes de gravar qualquer coisa no banco.
    private static String solicitarAdocao(Connection conexao, ONG ong, Map<String, String> dados)
            throws SQLException {
        int codigoAnimal = numero(dados.get("animal"), "animal");
        String cpf = limparCpf(dados.get("cpf"));

        Adotante adotante;
        boolean adotanteNovo = !ong.existeAdotante(cpf);
        if (adotanteNovo) {
            adotante = criarAdotante(dados);
            ong.adicionarAdotante(adotante);
        } else {
            adotante = ong.getAdotantePorCpf(cpf);
        }

        // Critérios de adoção (ONG.registrarAdocao). Se falhar, nada foi salvo ainda.
        Adocao adocao = ong.registrarAdocao(codigoAnimal, cpf, LocalDate.now().toString());

        if (adotanteNovo) {
            AdotanteDAO.inserir(conexao, adotante);
        }
        AdocaoDAO.inserir(conexao, adocao);
        return "{\"ok\":true,\"mensagem\":" + Json.texto("Solicitação enviada! A ONG vai analisar o pedido de "
            + adotante.getNome() + " para adotar " + adocao.getAnimal().getNome() + ".")
            + ",\"adocao\":" + Json.adocao(adocao, ong) + "}";
    }

    // O interessado acompanha os próprios pedidos informando o CPF.
    // Só devolve o necessário: código, data, situação e nome/espécie do animal.
    private static String consultarPedidos(ONG ong, Map<String, String> dados) {
        String cpf = limparCpf(dados.get("cpf"));
        if (cpf.length() != 11) {
            throw new IllegalArgumentException("Digite os 11 números do CPF.");
        }
        ArrayList<String> itens = new ArrayList<String>();
        for (Adocao adocao : ong.getHistorico().getRegistrosAdocao()) {
            if (adocao.getAdotante().getCpf().equals(cpf)) {
                itens.add("{\"codigo\":" + adocao.getCodigo()
                    + ",\"data\":" + Json.texto(adocao.getData())
                    + ",\"situacao\":" + Json.texto(adocao.getSituacao())
                    + ",\"animal\":" + Json.texto(adocao.getAnimal().getNome())
                    + ",\"especie\":" + Json.texto(adocao.getAnimal().getEspecie()) + "}");
            }
        }
        return Json.lista(itens);
    }

    private static String login(HttpExchange troca, Map<String, String> dados) throws SQLException {
        String usuario = dados.getOrDefault("usuario", "");
        String senha = dados.getOrDefault("senha", "");
        boolean valido;
        try (Connection conexao = Conexao.abrir()) {
            valido = UsuarioDAO.autenticar(conexao, usuario, senha);
        }
        if (!valido) {
            throw new AcessoNegado("Usuário ou senha incorretos.");
        }
        byte[] bytes = new byte[24];
        aleatorio.nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (byte b : bytes) {
            token.append(String.format("%02x", b));
        }
        synchronized (sessoes) {
            sessoes.add(token.toString());
        }
        troca.getResponseHeaders().add("Set-Cookie", "sessao=" + token + "; Path=/; HttpOnly; SameSite=Lax");
        return Json.ok("Bem-vindo(a) à Área da ONG!");
    }

    // =====================================================================
    // Montagem dos objetos a partir do formulário
    // =====================================================================

    // Cria um Cachorro ou um Gato com os dados do formulário da ONG.
    private static Animal criarAnimal(Map<String, String> dados, int codigo) {
        String especie = obrigatorio(dados, "especie", "espécie");
        String nome = obrigatorio(dados, "nome", "nome");
        int idade = numero(dados.get("idade"), "idade");
        String sexo = obrigatorio(dados, "sexo", "sexo");

        Animal animal;
        if (especie.equals("Cachorro")) {
            String adestrado = dados.getOrDefault("adestrado", "");
            if (adestrado.isEmpty()) {
                // Sobrecarga: construtor sem adestração (padrão: não adestrado).
                animal = new Cachorro(codigo, nome, especie, idade, sexo, new ArrayList<Vacina>());
            } else {
                animal = new Cachorro(codigo, nome, especie, idade, sexo, new ArrayList<Vacina>(),
                    adestrado.equals("true"));
            }
        } else if (especie.equals("Gato")) {
            String temperamento = dados.getOrDefault("temperamento", "").trim();
            if (temperamento.isEmpty()) {
                // Sobrecarga: construtor sem temperamento ("Não informado").
                animal = new Gato(codigo, nome, especie, idade, sexo, new ArrayList<Vacina>());
            } else {
                animal = new Gato(codigo, nome, especie, idade, sexo, new ArrayList<Vacina>(), temperamento);
            }
        } else {
            throw new IllegalArgumentException("A espécie deve ser Cachorro ou Gato.");
        }
        String fotoArquivo = dados.getOrDefault("fotoArquivo", "");
        if (!fotoArquivo.isEmpty()) {
            animal.setFotoUrl(salvarFoto(fotoArquivo)); // foto enviada do computador
        } else {
            animal.setFotoUrl(dados.get("fotoUrl"));    // link da internet (ou foto que já existia)
        }
        animal.setDescricao(dados.get("descricao"));
        return animal;
    }

    // Recebe a imagem em texto (data URL: "data:image/jpeg;base64,....."), grava na pasta
    // Codigo_Web/fotos e devolve o caminho que vai para o banco, por exemplo "fotos/a1b2c3.jpg".
    private static String salvarFoto(String dataUrl) {
        int virgula = dataUrl.indexOf(',');
        if (!dataUrl.startsWith("data:image/") || virgula < 0) {
            throw new IllegalArgumentException("O arquivo enviado não é uma imagem.");
        }
        String cabecalho = dataUrl.substring(0, virgula);
        String extensao;
        if (cabecalho.startsWith("data:image/jpeg")) {
            extensao = ".jpg";
        } else if (cabecalho.startsWith("data:image/png")) {
            extensao = ".png";
        } else if (cabecalho.startsWith("data:image/webp")) {
            extensao = ".webp";
        } else {
            throw new IllegalArgumentException("Use uma imagem JPG, PNG ou WEBP.");
        }

        byte[] imagem;
        try {
            imagem = Base64.getDecoder().decode(dataUrl.substring(virgula + 1));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Não foi possível ler a imagem enviada.");
        }
        if (imagem.length > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("A imagem pode ter no máximo 5 MB.");
        }

        byte[] sorteio = new byte[8];
        aleatorio.nextBytes(sorteio);
        StringBuilder nome = new StringBuilder();
        for (byte b : sorteio) {
            nome.append(String.format("%02x", b));
        }
        String caminho = "fotos/" + nome + extensao;
        try {
            Files.createDirectories(pastaSite.resolve("fotos"));
            Files.write(pastaSite.resolve(caminho), imagem);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível salvar a foto: " + e.getMessage());
        }
        return caminho;
    }

    private static Adotante criarAdotante(Map<String, String> dados) {
        String rendaTexto = obrigatorio(dados, "renda", "renda")
            .replace("R$", "").replace(" ", "");
        // Aceita "2500.50", "2500,50" e "2.500,50".
        if (rendaTexto.contains(",")) {
            rendaTexto = rendaTexto.replace(".", "").replace(",", ".");
        }
        double renda;
        try {
            renda = Double.parseDouble(rendaTexto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Renda inválida. Use só números, por exemplo 2500,00.");
        }
        return new Adotante(
            obrigatorio(dados, "nome", "nome"),
            numero(dados.get("idade"), "idade"),
            limparCpf(dados.get("cpf")),
            renda,
            obrigatorio(dados, "endereco", "endereço"),
            obrigatorio(dados, "email", "e-mail"),
            obrigatorio(dados, "telefone", "telefone"));
    }

    private static Animal buscarAnimal(ONG ong, String codigo) {
        try {
            return ong.getAnimalPorCodigo(numero(codigo, "código do animal"));
        } catch (IllegalArgumentException e) {
            throw new NaoEncontrado(e.getMessage());
        }
    }

    private static Adotante buscarAdotante(ONG ong, String codigo) {
        try {
            return ong.getAdotantePorCodigo(numero(codigo, "código do adotante"));
        } catch (IllegalArgumentException e) {
            throw new NaoEncontrado(e.getMessage());
        }
    }

    // Tira pontos, traços e espaços: "123.456.789-00" vira "12345678900".
    private static String limparCpf(String cpf) {
        if (cpf == null) {
            return "";
        }
        return cpf.replaceAll("[^0-9]", "");
    }

    private static String obrigatorio(Map<String, String> dados, String campo, String nome) {
        String valor = dados.get(campo);
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("Preencha o campo " + nome + ".");
        }
        return valor.trim();
    }

    private static int numero(String valor, String nome) {
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("Valor inválido para " + nome + ".");
        }
    }

    private static String traduzirErroDoBanco(SQLException e) {
        String mensagem = e.getMessage();
        if (mensagem.contains("uq_adotante_cpf")) {
            return "Já existe um adotante com esse CPF.";
        }
        if (mensagem.contains("uq_adotante_email")) {
            return "Já existe um adotante com esse e-mail.";
        }
        if (mensagem.contains("carteira_vacina") || mensagem.contains("PRIMARY")) {
            return "Essa vacina já está na carteira do animal.";
        }
        if (mensagem.contains("uq_adocao_animal_ativo")) {
            return "Esse animal já tem uma adoção em andamento ou concluída.";
        }
        if (mensagem.contains("foreign key")) {
            return "Esse registro está ligado a outros e não pode ser alterado/removido.";
        }
        return "O banco recusou a operação: " + mensagem;
    }

    // =====================================================================
    // Sessão da ONG
    // =====================================================================

    private static String tokenDaSessao(HttpExchange troca) {
        String cookies = troca.getRequestHeaders().getFirst("Cookie");
        if (cookies == null) {
            return "";
        }
        for (String cookie : cookies.split(";")) {
            String[] par = cookie.trim().split("=", 2);
            if (par.length == 2 && par[0].equals("sessao")) {
                return par[1];
            }
        }
        return "";
    }

    private static boolean estaLogado(HttpExchange troca) {
        synchronized (sessoes) {
            return sessoes.contains(tokenDaSessao(troca));
        }
    }

    private static void exigirLogin(HttpExchange troca) {
        if (!estaLogado(troca)) {
            throw new AcessoNegado("Faça login na Área da ONG para continuar.");
        }
    }

    // =====================================================================
    // Arquivos do site (HTML, CSS, JS)
    // =====================================================================

    private static void tratarArquivo(HttpExchange troca) throws IOException {
        String caminho = URLDecoder.decode(troca.getRequestURI().getPath(), StandardCharsets.UTF_8);
        if (caminho.equals("/")) {
            caminho = "/index.html";
        }

        // A Área da ONG só abre para quem fez login.
        if (caminho.equalsIgnoreCase("/ONG.html") && !estaLogado(troca)) {
            troca.getResponseHeaders().add("Location", "/login.html");
            enviar(troca, 302, "text/plain", new byte[0]);
            return;
        }

        Path arquivo = pastaSite.resolve(caminho.substring(1)).normalize();
        if (!arquivo.startsWith(pastaSite) || !Files.isRegularFile(arquivo)) {
            enviar(troca, 404, "text/plain; charset=utf-8",
                "Página não encontrada.".getBytes(StandardCharsets.UTF_8));
            return;
        }
        enviar(troca, 200, tipoDoArquivo(arquivo.toString()), Files.readAllBytes(arquivo));
    }

    private static String tipoDoArquivo(String nome) {
        nome = nome.toLowerCase();
        if (nome.endsWith(".html")) return "text/html; charset=utf-8";
        if (nome.endsWith(".css"))  return "text/css; charset=utf-8";
        if (nome.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (nome.endsWith(".png"))  return "image/png";
        if (nome.endsWith(".jpg") || nome.endsWith(".jpeg")) return "image/jpeg";
        if (nome.endsWith(".webp")) return "image/webp";
        if (nome.endsWith(".svg"))  return "image/svg+xml";
        if (nome.endsWith(".ico"))  return "image/x-icon";
        return "application/octet-stream";
    }

    // =====================================================================
    // Utilitários HTTP
    // =====================================================================

    // Lê os dados enviados pelo formulário (formato nome=valor&nome2=valor2).
    private static Map<String, String> lerDados(HttpExchange troca) throws IOException {
        Map<String, String> dados = new HashMap<String, String>();
        String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (corpo.isEmpty()) {
            return dados;
        }
        for (String par : corpo.split("&")) {
            String[] chaveValor = par.split("=", 2);
            String chave = URLDecoder.decode(chaveValor[0], StandardCharsets.UTF_8);
            String valor = chaveValor.length > 1 ? URLDecoder.decode(chaveValor[1], StandardCharsets.UTF_8) : "";
            dados.put(chave, valor);
        }
        return dados;
    }

    private static void enviar(HttpExchange troca, int status, String tipo, byte[] corpo) throws IOException {
        troca.getResponseHeaders().set("Content-Type", tipo);
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        troca.sendResponseHeaders(status, corpo.length == 0 ? -1 : corpo.length);
        if (corpo.length > 0) {
            try (OutputStream saida = troca.getResponseBody()) {
                saida.write(corpo);
            }
        } else {
            troca.close();
        }
    }

    // Exceções usadas só para escolher o código HTTP da resposta.
    private static class AcessoNegado extends RuntimeException {
        AcessoNegado(String mensagem) { super(mensagem); }
    }

    private static class NaoEncontrado extends RuntimeException {
        NaoEncontrado(String mensagem) { super(mensagem); }
    }
}
