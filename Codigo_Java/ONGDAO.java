import java.sql.Connection;
import java.sql.SQLException;

// Monta um objeto ONG completo com o que está salvo no banco.
// Assim o Servidor usa as mesmas regras do Main antes de gravar qualquer mudança.
public class ONGDAO {

    public static ONG carregar(Connection conexao) throws SQLException {
        ONG ong = new ONG();
        for (Animal animal : AnimalDAO.listar(conexao)) {
            ong.adicionarAnimal(animal);
        }
        for (Adotante adotante : AdotanteDAO.listar(conexao)) {
            ong.adicionarAdotante(adotante);
        }
        for (Adocao adocao : AdocaoDAO.listar(conexao, ong)) {
            ong.getHistorico().adicionarRegistro(adocao);
            if (adocao.getSituacao().equals("Concluída")) {
                adocao.getAnimal().setAdotado(true);
            }
        }
        return ong;
    }
}
