import java.util.ArrayList;

// Classe abstrata que representa um animal genérico.
public abstract class Animal {

    // Atributos comuns a todos os animais.
    private int codigo;
    private String nome;
    private String especie;
    private int idade;
    private String sexo;

    // Lista que armazena as vacinas do animal.
    private ArrayList<Vacina> carteiraVacinas;

    // Indica se o animal já foi adotado.
    private boolean adotado;

    // Informações opcionais usadas pelo site (podem ficar vazias).
    private String fotoUrl;
    private String descricao;

    // Construtor: inicializa os atributos do animal ao criar um objeto.
    public Animal(int codigo,String nome, String especie, int idade, String sexo, ArrayList<Vacina> carteiraVacinas) {
        setCodigo(codigo);
        setNome(nome);
        setEspecie(especie);
        setIdade(idade);
        setSexo(sexo);
        setCarteiraVacinas(carteiraVacinas);
        // Todo animal começa como não adotado.
        setAdotado(false);
    }

    // Retorna o código do animal.
    public int getCodigo() {
        return codigo;
    }

    // Altera o código do animal.
    public void setCodigo(int codigo) {
        if (codigo < 0) {
            throw new IllegalArgumentException("O código do animal não pode ser negativo.");
        }
        this.codigo = codigo;
    }

    // Retorna o nome do animal.
    public String getNome() {
        return nome;
    }

    // Altera o nome do animal.
    public void setNome(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do animal não pode ser nulo ou vazio.");
        }
        this.nome = nome;
    }

    // Retorna a espécie do animal.
    public String getEspecie() {
        return especie;
    }

    // Altera a espécie do animal.
    public void setEspecie(String especie) {
        if (especie == null || especie.trim().isEmpty()) {
            throw new IllegalArgumentException("A espécie do animal não pode ser nula ou vazia.");
        }
        this.especie = especie;
    }

    // Retorna a idade do animal.
    public int getIdade() {
        return idade;
    }

        // Altera a idade do animal.
    public void setIdade(int idade) {
        if (idade < 0) {
            throw new IllegalArgumentException("A idade do animal não pode ser negativa.");
        }
        this.idade = idade;
    }

    // Retorna o sexo do animal.
    public String getSexo() {
        return sexo;
    }

    // Altera o sexo do animal (Macho ou Fêmea), os mesmos valores aceitos pelo banco.
    public void setSexo(String sexo) {
        if (sexo == null || sexo.trim().isEmpty()) {
            throw new IllegalArgumentException("O sexo do animal não pode ser nulo ou vazio.");
        }
        if (!sexo.equals("Macho") && !sexo.equals("Fêmea")) {
            throw new IllegalArgumentException("O sexo do animal deve ser Macho ou Fêmea.");
        }
        this.sexo = sexo;
    }

    // Retorna a lista de vacinas do animal.
    public ArrayList<Vacina> getCarteiraVacinas() {
        return carteiraVacinas;
    }

    // Altera a lista de vacinas do animal (null vira uma carteira vazia).
    public void setCarteiraVacinas(ArrayList<Vacina> carteiraVacinas) {
        if (carteiraVacinas == null) {
            carteiraVacinas = new ArrayList<Vacina>();
        }
        this.carteiraVacinas = carteiraVacinas;
    }

    // Retorna o endereço (URL) da foto do animal.
    public String getFotoUrl() {
        return fotoUrl;
    }

    // Altera a foto do animal. Aceita vazio, um link da internet (http/https)
    // ou uma foto enviada do computador, que fica salva na pasta fotos/ do site.
    public void setFotoUrl(String fotoUrl) {
        if (fotoUrl == null || fotoUrl.trim().isEmpty()) {
            this.fotoUrl = null;
            return;
        }
        if (!fotoUrl.startsWith("http://") && !fotoUrl.startsWith("https://") && !fotoUrl.startsWith("fotos/")) {
            throw new IllegalArgumentException("A foto deve ser um link (http:// ou https://) ou uma imagem enviada.");
        }
        this.fotoUrl = fotoUrl.trim();
    }

    // Retorna a descrição do animal.
    public String getDescricao() {
        return descricao;
    }

    // Altera a descrição do animal (no máximo 500 caracteres, igual ao banco).
    public void setDescricao(String descricao) {
        if (descricao == null || descricao.trim().isEmpty()) {
            this.descricao = null;
            return;
        }
        if (descricao.length() > 500) {
            throw new IllegalArgumentException("A descrição pode ter no máximo 500 caracteres.");
        }
        this.descricao = descricao.trim();
    }

    // Adiciona uma vacina à lista de vacinas do animal.
    public void adicionarVacina(Vacina vacina){
        if (vacina == null) {
            throw new IllegalArgumentException("A vacina não pode ser nula.");
        }
        this.carteiraVacinas.add(vacina);
    }

    // Retorna true se o animal foi adotado e false caso contrário.
    public boolean getAdotado() {
        return adotado;
    }

    // Permite alterar o estado de adoção do animal.
    public void setAdotado(boolean adotado) {
        this.adotado = adotado;
    }

    // Marca o animal como adotado.
    public void serAdotado() {
        if (this.adotado) {
            throw new IllegalStateException("O animal já foi adotado.");
        }
        this.adotado = true;
    }

    // Exibe os dados gerais do animal no console.
    public void exibirFicha() {
        System.out.println("Código: " + codigo);
        System.out.println("Nome: " + nome);
        System.out.println("Espécie: " + especie);
        System.out.println("Idade: " + idade);
        System.out.println("Sexo: " + sexo);
        System.out.println("Carteira de vacinas: ");
        if (carteiraVacinas.isEmpty()) {
            System.out.println("Nenhuma vacina registrada.");
        } else {
            for (Vacina vacina : carteiraVacinas) {
                System.out.println("- " + vacina.getNome());
            }
        }

        // Verifica se o animal foi adotado para exibir Sim ou Não.
        System.out.print("Adotado: ");
        if (this.adotado) {
            System.out.println("Sim");
        } else {
            System.out.println("Não");
        }
    }
}
