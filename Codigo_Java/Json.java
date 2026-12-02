import java.util.List;

// Transforma os objetos do sistema em texto JSON, que é o formato que o JavaScript do site entende.
// Feito à mão para o projeto não precisar de biblioteas externas.
public class Json {

    // Texto entre aspas, com os caracteres especiais escapados.
    public static String texto(String valor) {
        if (valor == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char c : valor.toCharArray()) {
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    public static String erro(String mensagem) {
        return "{\"erro\":" + texto(mensagem) + "}";
    }

    public static String ok(String mensagem) {
        return "{\"ok\":true,\"mensagem\":" + texto(mensagem) + "}";
    }

    // Junta uma lista de objetos JSON em um array ].
    public static String lista(List<String> itens) {
        return "[" + String.join(",", itens) + "]";
    }

    public static String vacina(Vacina vacina) {
        return "{\"nome\":" + texto(vacina.getNome())
            + ",\"fabricante\":" + texto(vacina.getFabricante())
            + ",\"lote\":" + texto(vacina.getLote())
            + ",\"dataAplicacao\":" + texto(vacina.getDataAplicacao()) + "}";
    }

    // O animal vai com a disponibilidade calculada pela ONG e com a carteira de vacinas.
    public static String animal(Animal animal, ONG ong) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"codigo\":").append(animal.getCodigo());
        sb.append(",\"nome\":").append(texto(animal.getNome()));
        sb.append(",\"especie\":").append(texto(animal.getEspecie()));
        sb.append(",\"idade\":").append(animal.getIdade());
        sb.append(",\"sexo\":").append(texto(animal.getSexo()));
        sb.append(",\"fotoUrl\":").append(texto(animal.getFotoUrl()));
        sb.append(",\"descricao\":").append(texto(animal.getDescricao()));
        sb.append(",\"adotado\":").append(animal.getAdotado());
        sb.append(",\"disponibilidade\":").append(texto(ong.disponibilidade(animal)));
        if (animal instanceof Cachorro) {
            sb.append(",\"adestrado\":").append(((Cachorro) animal).getAdestracao());
        }
        if (animal instanceof Gato) {
            sb.append(",\"temperamento\":").append(texto(((Gato) animal).getTemperamento()));
        }
        sb.append(",\"vacinas\":[");
        for (int i = 0; i < animal.getCarteiraVacinas().size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vacina(animal.getCarteiraVacinas().get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    public static String adotante(Adotante adotante) {
        return "{\"codigo\":" + adotante.getCodigo()
            + ",\"nome\":" + texto(adotante.getNome())
            + ",\"idade\":" + adotante.getIdade()
            + ",\"cpf\":" + texto(adotante.getCpf())
            + ",\"renda\":" + adotante.getRenda()
            + ",\"endereco\":" + texto(adotante.getEndereco())
            + ",\"email\":" + texto(adotante.getEmail())
            + ",\"telefone\":" + texto(adotante.getTelefone()) + "}";
    }

    public static String adocao(Adocao adocao, ONG ong) {
        return "{\"codigo\":" + adocao.getCodigo()
            + ",\"data\":" + texto(adocao.getData())
            + ",\"situacao\":" + texto(adocao.getSituacao())
            + ",\"animal\":" + animal(adocao.getAnimal(), ong)
            + ",\"adotante\":" + adotante(adocao.getAdotante()) + "}";
    }
}
