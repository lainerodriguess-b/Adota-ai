import java.util.ArrayList;

// Guarda todos os registros de adoção da ONG (no banco, é a tabela adocao).
public class Historico {
    private ArrayList<Adocao> registrosAdocao;

    public Historico() {
        this.registrosAdocao = new ArrayList<>();
    }

    public ArrayList<Adocao> getRegistrosAdocao() {
        return registrosAdocao;
    }
    public void setRegistrosAdocao(ArrayList<Adocao> registrosAdocao) {
        this.registrosAdocao = registrosAdocao;
    }

    public int quantAdocoes() {
        return registrosAdocao.size();
    }

    // Próximo código livre (maior código + 1). Assim um código nunca se repete.
    public int proximoCodigo() {
        int maior = 0;
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getCodigo() > maior) {
                maior = adocao.getCodigo();
            }
        }
        return maior + 1;
    }

    // Procura uma adoção pelo código; lança exceção se não existir.
    public Adocao buscarAdocao(int codigoAdocao) {
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getCodigo() == codigoAdocao) {
                return adocao;
            }
        }
        throw new IllegalArgumentException("Adoção com o código " + codigoAdocao + " não encontrada.");
    }

    // Retorna true se o animal já tem uma adoção em andamento.
    // Compara pelo código, porque dois objetos podem representar o mesmo animal.
    public boolean temAdocaoEmAndamento(Animal animal) {
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getAnimal().getCodigo() == animal.getCodigo()
                    && adocao.getSituacao().equals("Em andamento")) {
                return true;
            }
        }
        return false;
    }

    // Quantas solicitações "Em andamento" o adotante tem agora.
    public int quantAdocoesEmAndamento(Adotante adotante) {
        int quantidade = 0;
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getAdotante().getCpf().equals(adotante.getCpf())
                    && adocao.getSituacao().equals("Em andamento")) {
                quantidade++;
            }
        }
        return quantidade;
    }

    // Retorna true se o animal aparece em algum registro (de qualquer situação).
    public boolean temRegistroDoAnimal(Animal animal) {
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getAnimal().getCodigo() == animal.getCodigo()) {
                return true;
            }
        }
        return false;
    }

    // Retorna true se o adotante aparece em algum registro (de qualquer situação).
    public boolean temRegistroDoAdotante(Adotante adotante) {
        for (Adocao adocao : registrosAdocao) {
            if (adocao.getAdotante().getCpf().equals(adotante.getCpf())) {
                return true;
            }
        }
        return false;
    }

    // Conclui a adoção e marca o animal como adotado.
    public void permitirAdocao(int codigoAdocao) {
        Adocao adocao = buscarAdocao(codigoAdocao);
        if (!adocao.getSituacao().equals("Em andamento")) {
            throw new IllegalStateException("Só é possível concluir uma adoção em andamento.");
        }
        adocao.getAnimal().serAdotado();
        adocao.setSituacao("Concluída");
    }

    // Cancela uma adoção que ainda esteja em andamento.
    public void cancelarAdocao(int codigoAdocao) {
        Adocao adocao = buscarAdocao(codigoAdocao);
        if (!adocao.getSituacao().equals("Em andamento")) {
            throw new IllegalStateException("Só é possível cancelar uma adoção em andamento.");
        }
        adocao.setSituacao("Cancelada");
    }

    public void adicionarRegistro(Adocao adocao) {
        if (adocao == null) {
            throw new IllegalArgumentException("O registro de adoção não pode ser nulo.");
        }
        registrosAdocao.add(adocao);
    }
}
