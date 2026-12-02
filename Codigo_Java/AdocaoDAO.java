import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

// Única classe que escreve SQL para a tabela adocao o Historico da ONG.
public class AdocaoDAO {

    // Lê as adoções e liga cada uma aos objetos Animal e Adotante que já estão na ONG.
    public static ArrayList<Adocao> listar(Connection conexao, ONG ong) throws SQLException {
        ArrayList<Adocao> adocoes = new ArrayList<Adocao>();
        String sql = "SELECT codigo, animal_codigo, adotante_codigo, data, situacao FROM adocao ORDER BY codigo";
        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet linha = comando.executeQuery()) {
            while (linha.next()) {
                Animal animal = ong.getAnimalPorCodigo(linha.getInt("animal_codigo"));
                Adotante adotante = ong.getAdotantePorCodigo(linha.getInt("adotante_codigo"));
                adocoes.add(new Adocao(linha.getInt("codigo"), animal, adotante,
                    linha.getString("data"), linha.getString("situacao")));
            }
        }
        return adocoes;
    }

    // Salva uma adoção nova e coloca no objeto o código gerado pelo banco.
    public static void inserir(Connection conexao, Adocao adocao) throws SQLException {
        String sql = "INSERT INTO adocao (animal_codigo, adotante_codigo, data, situacao) VALUES (?, ?, ?, ?)";
        try (PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setInt(1, adocao.getAnimal().getCodigo());
            comando.setInt(2, adocao.getAdotante().getCodigo());
            comando.setDate(3, java.sql.Date.valueOf(adocao.getData()));
            comando.setString(4, adocao.getSituacao());
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    adocao.setCodigo(chave.getInt(1));
                }
            }
        }
    }

    // Grava a nova situação ("Concluída" ou "Cancelada") depois que a ONG decide.
    public static void atualizarSituacao(Connection conexao, Adocao adocao) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(
                "UPDATE adocao SET situacao = ? WHERE codigo = ?")) {
            comando.setString(1, adocao.getSituacao());
            comando.setInt(2, adocao.getCodigo());
            comando.executeUpdate();
        }
    }
}
