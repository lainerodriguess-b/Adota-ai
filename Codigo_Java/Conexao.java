import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexao {

    private static final String URL = valor("ADOTA_DB_URL",
        "jdbc:mysql://localhost:3306/adota_ai?useSSL=false&allowPublicKeyRetrieval=true"
        + "&serverTimezone=America/Sao_Paulo&characterEncoding=UTF-8");
    private static final String USUARIO = valor("ADOTA_DB_USER", "root");
    private static final String SENHA = valor("ADOTA_DB_PASS", "root");

    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, SENHA);
    }

    private static String valor(String variavel, String padrao) {
        String valor = System.getenv(variavel);
        if (valor == null) {
            return padrao;
        }
        return valor;
    }
}
