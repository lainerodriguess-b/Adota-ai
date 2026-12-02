import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

// Única classe que escreve SQL para a tabela adotante.
public class AdotanteDAO {

    public static ArrayList<Adotante> listar(Connection conexao) throws SQLException {
        ArrayList<Adotante> adotantes = new ArrayList<Adotante>();
        String sql = "SELECT codigo, nome, idade, cpf, renda, endereco, email, telefone FROM adotante ORDER BY nome";
        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet linha = comando.executeQuery()) {
            while (linha.next()) {
                Adotante adotante = new Adotante(linha.getString("nome"), linha.getInt("idade"),
                    linha.getString("cpf"), linha.getDouble("renda"), linha.getString("endereco"),
                    linha.getString("email"), linha.getString("telefone"));
                adotante.setCodigo(linha.getInt("codigo"));
                adotantes.add(adotante);
            }
        }
        return adotantes;
    }

    // Salva um adotante novo e coloca no objeto o código gerado pelo banco.
    public static void inserir(Connection conexao, Adotante adotante) throws SQLException {
        String sql = "INSERT INTO adotante (nome, idade, cpf, renda, endereco, email, telefone) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(comando, adotante);
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    adotante.setCodigo(chave.getInt(1));
                }
            }
        }
    }

    public static void atualizar(Connection conexao, Adotante adotante) throws SQLException {
        String sql = "UPDATE adotante SET nome = ?, idade = ?, cpf = ?, renda = ?, endereco = ?, email = ?, "
                   + "telefone = ? WHERE codigo = ?";
        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, adotante);
            comando.setInt(8, adotante.getCodigo());
            comando.executeUpdate();
        }
    }

    public static void remover(Connection conexao, int codigo) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement("DELETE FROM adotante WHERE codigo = ?")) {
            comando.setInt(1, codigo);
            comando.executeUpdate();
        }
    }

    private static void preencher(PreparedStatement comando, Adotante adotante) throws SQLException {
        comando.setString(1, adotante.getNome());
        comando.setInt(2, adotante.getIdade());
        comando.setString(3, adotante.getCpf());
        comando.setDouble(4, adotante.getRenda());
        comando.setString(5, adotante.getEndereco());
        comando.setString(6, adotante.getEmail());
        comando.setString(7, adotante.getTelefone());
    }
}
