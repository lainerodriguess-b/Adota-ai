import java.util.ArrayList;

// Classe que organiza os animais, os adotantes e o histórico de adoções.
// Todas as regras de adoção passam por aqui (no console pelo Main e no site pelo Servidor).
public class ONG {

    // CRITÉRIO DE ADOÇÃO: quantas solicitações em andamento um adotante pode ter ao mesmo tempo.
    public static final int MAX_ADOCOES_EM_ANDAMENTO = 1;

    private ArrayList<Animal> animaisDisponiveis;
    private ArrayList<Adotante> adotantes;
    private Historico historico;

    public ONG() {
        this.animaisDisponiveis = new ArrayList<Animal>();
        this.adotantes = new ArrayList<Adotante>();
        this.historico = new Historico();
    }

    // Todos os animais cadastrados (inclusive os já adotados).
    public ArrayList<Animal> getAnimaisDisponiveis() {
        return animaisDisponiveis;
    }
    public ArrayList<Adotante> getAdotantes() {
        return adotantes;
    }
    public Historico getHistorico() {
        return historico;
    }

    // Só os animais que podem ser adotados agora:
    // não foram adotados e não têm adoção em andamento.
    public ArrayList<Animal> listarAnimaisDisponiveis() {
        ArrayList<Animal> disponiveis = new ArrayList<Animal>();
        for (Animal animal : animaisDisponiveis) {
            if (!animal.getAdotado() && !historico.temAdocaoEmAndamento(animal)) {
                disponiveis.add(animal);
            }
        }
        return disponiveis;
    }

    // Texto mostrado no site: "Disponível", "Em processo de adoção" ou "Adotado".
    public String disponibilidade(Animal animal) {
        if (animal.getAdotado()) {
            return "Adotado";
        }
        if (historico.temAdocaoEmAndamento(animal)) {
            return "Em processo de adoção";
        }
        return "Disponível";
    }

    public void adicionarAnimal(Animal animal) {
        if (animal == null) {
            throw new IllegalArgumentException("O animal não pode ser nulo.");
        }
        animaisDisponiveis.add(animal);
    }

    // Remove um animal. Animais que já aparecem no histórico não podem sumir.
    public void removerAnimal(int codigo) {
        Animal animal = getAnimalPorCodigo(codigo);
        if (historico.temRegistroDoAnimal(animal)) {
            throw new IllegalStateException("O animal " + animal.getNome()
                + " tem registros de adoção e não pode ser removido.");
        }
        animaisDisponiveis.remove(animal);
    }

    public void adicionarAdotante(Adotante adotante) {
        if (adotante == null) {
            throw new IllegalArgumentException("O adotante não pode ser nulo.");
        }
        for (Adotante existente : adotantes) {
            if (existente.getCpf().equals(adotante.getCpf())) {
                throw new IllegalArgumentException("Já existe um adotante com o CPF " + adotante.getCpf() + ".");
            }
        }
        adotantes.add(adotante);
    }

    // Remove um adotante. Quem já tem solicitações registradas não pode ser removido.
    public void removerAdotante(String cpf) {
        Adotante adotante = getAdotantePorCpf(cpf);
        if (historico.temRegistroDoAdotante(adotante)) {
            throw new IllegalStateException("O adotante " + adotante.getNome()
                + " tem solicitações de adoção registradas e não pode ser removido.");
        }
        adotantes.remove(adotante);
    }

    public Animal getAnimalPorCodigo(int codigo) {
        for (Animal animal : animaisDisponiveis) {
            if (animal.getCodigo() == codigo) {
                return animal;
            }
        }
        throw new IllegalArgumentException("Animal com o código " + codigo + " não encontrado.");
    }

    public Adotante getAdotantePorCpf(String cpf) {
        for (Adotante adotante : adotantes) {
            if (adotante.getCpf().equals(cpf)) {
                return adotante;
            }
        }
        throw new IllegalArgumentException("Adotante com o CPF " + cpf + " não encontrado.");
    }

    public Adotante getAdotantePorCodigo(int codigo) {
        for (Adotante adotante : adotantes) {
            if (adotante.getCodigo() == codigo) {
                return adotante;
            }
        }
        throw new IllegalArgumentException("Adotante com o código " + codigo + " não encontrado.");
    }

    // Retorna true se já existe adotante com esse CPF.
    public boolean existeAdotante(String cpf) {
        for (Adotante adotante : adotantes) {
            if (adotante.getCpf().equals(cpf)) {
                return true;
            }
        }
        return false;
    }

    public Adocao getAdocaoPorCodigo(int codigo) {
        return historico.buscarAdocao(codigo);
    }

    // Registra uma nova solicitação de adoção ("Em andamento") e devolve o registro criado.
    //
    // CRITÉRIOS DE ADOÇÃO (os mesmos do banco e do site):
    //  1. O adotante precisa ser maior de idade (validado no Adotante.setIdade).
    //  2. O CPF precisa ter 11 dígitos (validado no Adotante.setCpf).
    //  3. O animal não pode já ter sido adotado.
    //  4. O animal não pode ter outra adoção em andamento.
    //  5. O adotante pode ter no máximo MAX_ADOCOES_EM_ANDAMENTO solicitação em andamento.
    public Adocao registrarAdocao(int codigoAnimal, String cpfAdotante, String data) {
        Animal animal = getAnimalPorCodigo(codigoAnimal);
        Adotante adotante = getAdotantePorCpf(cpfAdotante);

        if (animal.getAdotado()) {
            throw new IllegalStateException("O animal " + animal.getNome() + " já foi adotado.");
        }
        if (historico.temAdocaoEmAndamento(animal)) {
            throw new IllegalStateException("O animal " + animal.getNome() + " já tem uma adoção em andamento.");
        }
        if (historico.quantAdocoesEmAndamento(adotante) >= MAX_ADOCOES_EM_ANDAMENTO) {
            throw new IllegalStateException(adotante.getNome()
                + " já tem uma solicitação em andamento. Aguarde a resposta da ONG antes de pedir outra.");
        }

        Adocao adocao = new Adocao(historico.proximoCodigo(), animal, adotante, data, "Em andamento");
        historico.adicionarRegistro(adocao);
        return adocao;
    }

    public void permitirAdocao(int codigo){
        historico.permitirAdocao(codigo);
    }
    public void cancelarAdocao(int codigo){
        historico.cancelarAdocao(codigo);
    }

}
