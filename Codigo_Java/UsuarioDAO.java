import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDAO {

    public static boolean autenticar(Connection conexao, String login, String senha) throws SQLException {
        String sql = "SELECT 1 FROM usuario_ong WHERE login = ? AND senha_hash = SHA2(?, 256)";
        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, login);
            comando.setString(2, senha);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next();
            }
        }
    }
}
