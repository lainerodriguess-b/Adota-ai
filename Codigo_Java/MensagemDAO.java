import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

// Mensagens enviadas pela página Contato.
public class MensagemDAO {

    public static void inserir(Connection conexao, String nome, String email, String texto) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(
                "INSERT INTO mensagem (nome, email, texto) VALUES (?, ?, ?)")) {
            comando.setString(1, nome);
            comando.setString(2, email);
            comando.setString(3, texto);
            comando.executeUpdate();
        }
    }

    // Cada mensagem vem como {codigo, nome, email, texto, data}.
    public static ArrayList<String[]> listar(Connection conexao) throws SQLException {
        ArrayList<String[]> mensagens = new ArrayList<String[]>();
        String sql = "SELECT codigo, nome, email, texto, DATE_FORMAT(data, '%d/%m/%Y %H:%i') AS data "
                   + "FROM mensagem ORDER BY codigo DESC";
        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet linha = comando.executeQuery()) {
            while (linha.next()) {
                mensagens.add(new String[] {
                    linha.getString("codigo"), linha.getString("nome"), linha.getString("email"),
                    linha.getString("texto"), linha.getString("data")
                });
            }
        }
        return mensagens;
    }
}
