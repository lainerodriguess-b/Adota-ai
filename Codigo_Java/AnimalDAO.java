import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;

// Converte as linhas do banco em objetos Cachorro e Gato e o contrário.
public class AnimalDAO {

    // Lê todos os animais, já com a carteira de vacinas de cada um.
    public static ArrayList<Animal> listar(Connection conexao) throws SQLException {
        HashMap<Integer, ArrayList<Vacina>> carteiras = listarCarteiras(conexao);
        ArrayList<Animal> animais = new ArrayList<Animal>();

        String sql = "SELECT codigo, nome, especie, idade, sexo, foto_url, descricao, adestrado, temperamento "
                   + "FROM animal ORDER BY codigo";
        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet linha = comando.executeQuery()) {
            while (linha.next()) {
                int codigo = linha.getInt("codigo");
                ArrayList<Vacina> vacinas = carteiras.getOrDefault(codigo, new ArrayList<Vacina>());

                Animal animal;
                if (linha.getString("especie").equals("Cachorro")) {
                    animal = new Cachorro(codigo, linha.getString("nome"), "Cachorro", linha.getInt("idade"),
                        linha.getString("sexo"), vacinas, linha.getBoolean("adestrado"));
                } else {
                    animal = new Gato(codigo, linha.getString("nome"), "Gato", linha.getInt("idade"),
                        linha.getString("sexo"), vacinas, linha.getString("temperamento"));
                }
                animal.setFotoUrl(linha.getString("foto_url"));
                animal.setDescricao(linha.getString("descricao"));
                animais.add(animal);
            }
        }
        return animais;
    }

    // Lê todas as carteiras de vacina de uma vez, separadas pelo código do animal.
    private static HashMap<Integer, ArrayList<Vacina>> listarCarteiras(Connection conexao) throws SQLException {
        HashMap<Integer, ArrayList<Vacina>> carteiras = new HashMap<Integer, ArrayList<Vacina>>();
        String sql = "SELECT cv.animal_codigo, v.nome, v.fabricante, v.lote, cv.data_aplicacao "
                   + "FROM carteira_vacina cv JOIN vacina v ON v.codigo = cv.vacina_codigo "
                   + "ORDER BY cv.data_aplicacao, v.nome";
        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet linha = comando.executeQuery()) {
            while (linha.next()) {
                Vacina vacina = new Vacina(linha.getString("nome"), linha.getString("fabricante"), linha.getString("lote"));
                vacina.setDataAplicacao(linha.getString("data_aplicacao"));
                carteiras.computeIfAbsent(linha.getInt("animal_codigo"), k -> new ArrayList<Vacina>()).add(vacina);
            }
        }
        return carteiras;
    }

    // Salva um animal novo e coloca no objeto o código gerado pelo banco.
    public static void inserir(Connection conexao, Animal animal) throws SQLException {
        String sql = "INSERT INTO animal (nome, especie, idade, sexo, foto_url, descricao, adestrado, temperamento) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(comando, animal);
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    animal.setCodigo(chave.getInt(1));
                }
            }
        }
    }

    // Atualiza os dados de um animal que já existe
    public static void atualizar(Connection conexao, Animal animal) throws SQLException {
        String sql = "UPDATE animal SET nome = ?, especie = ?, idade = ?, sexo = ?, foto_url = ?, descricao = ?, "
                   + "adestrado = ?, temperamento = ? WHERE codigo = ?";
        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, animal);
            comando.setInt(9, animal.getCodigo());
            comando.executeUpdate();
        }
    }

    public static void remover(Connection conexao, int codigo) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement("DELETE FROM animal WHERE codigo = ?")) {
            comando.setInt(1, codigo);
            comando.executeUpdate();
        }
    }

    // Coloca uma vacina na carteira do animal. Se a vacina (nome + fabricante + lote)
    // ainda não existe na tabela vacina, ela é criada antes.
    public static void adicionarVacina(Connection conexao, int codigoAnimal, Vacina vacina) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(
                "INSERT IGNORE INTO vacina (nome, fabricante, lote) VALUES (?, ?, ?)")) {
            comando.setString(1, vacina.getNome());
            comando.setString(2, vacina.getFabricante());
            comando.setString(3, vacina.getLote());
            comando.executeUpdate();
        }

        int codigoVacina;
        try (PreparedStatement comando = conexao.prepareStatement(
                "SELECT codigo FROM vacina WHERE nome = ? AND fabricante = ? AND lote = ?")) {
            comando.setString(1, vacina.getNome());
            comando.setString(2, vacina.getFabricante());
            comando.setString(3, vacina.getLote());
            try (ResultSet linha = comando.executeQuery()) {
                linha.next();
                codigoVacina = linha.getInt("codigo");
            }
        }

        try (PreparedStatement comando = conexao.prepareStatement(
                "INSERT INTO carteira_vacina (animal_codigo, vacina_codigo, data_aplicacao) VALUES (?, ?, ?)")) {
            comando.setInt(1, codigoAnimal);
            comando.setInt(2, codigoVacina);
            if (vacina.getDataAplicacao() == null) {
                comando.setNull(3, Types.DATE);
            } else {
                comando.setDate(3, java.sql.Date.valueOf(vacina.getDataAplicacao()));
            }
            comando.executeUpdate();
        }
    }

    // Preenche os 8 primeiros "?" do INSERT/UPDATE. Cachorro grava adestrado; Gato grava temperamento.
    private static void preencher(PreparedStatement comando, Animal animal) throws SQLException {
        comando.setString(1, animal.getNome());
        comando.setString(2, animal.getEspecie());
        comando.setInt(3, animal.getIdade());
        comando.setString(4, animal.getSexo());
        comando.setString(5, animal.getFotoUrl());
        comando.setString(6, animal.getDescricao());
        if (animal instanceof Cachorro) {
            comando.setBoolean(7, ((Cachorro) animal).getAdestracao());
            comando.setNull(8, Types.VARCHAR);
        } else {
            comando.setNull(7, Types.BOOLEAN);
            comando.setString(8, ((Gato) animal).getTemperamento());
        }
    }
}
