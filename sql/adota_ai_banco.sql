DROP DATABASE IF EXISTS adota_ai;
CREATE DATABASE adota_ai
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE adota_ai;

-- VACINA  (classe Vacina: nome, fabricante, lote)
-- Uma vacina (um lote) pode ser aplicada em vários animais.
CREATE TABLE vacina (
    codigo      INT          NOT NULL AUTO_INCREMENT,
    nome        VARCHAR(60)  NOT NULL,
    fabricante  VARCHAR(60)  NOT NULL,
    lote        VARCHAR(30)  NOT NULL,
    PRIMARY KEY (codigo),
    UNIQUE KEY uq_vacina (nome, fabricante, lote)
);

-- ---------------------------------------------------------------------
-- ANIMAL  
-- ---------------------------------------------------------------------
CREATE TABLE animal (
    codigo        INT           NOT NULL AUTO_INCREMENT,
    nome          VARCHAR(60)   NOT NULL,
    especie       ENUM('Cachorro','Gato') NOT NULL,
    idade         INT           NOT NULL,               
    sexo          ENUM('Fêmea','Macho') NOT NULL,
    foto_url      VARCHAR(255)  NULL,
    descricao     VARCHAR(500)  NULL,
    adestrado     BOOLEAN       NULL,                   
    temperamento  VARCHAR(40)   NULL,                   
    data_cadastro TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo),
    CONSTRAINT ck_animal_idade CHECK (idade >= 0),
    CONSTRAINT ck_animal_tipo CHECK (
        (especie = 'Cachorro' AND adestrado IS NOT NULL AND temperamento IS NULL)
     OR (especie = 'Gato'     AND temperamento IS NOT NULL AND adestrado IS NULL)
    )
);

-- ---------------------------------------------------------------------
-- CARTEIRA_VACINA  (ArrayList<Vacina> carteiraVacinas do Animal)
-- ---------------------------------------------------------------------
CREATE TABLE carteira_vacina (
    animal_codigo   INT  NOT NULL,
    vacina_codigo   INT  NOT NULL,
    data_aplicacao  DATE NULL,
    PRIMARY KEY (animal_codigo, vacina_codigo),
    CONSTRAINT fk_cv_animal FOREIGN KEY (animal_codigo)
        REFERENCES animal (codigo) ON DELETE CASCADE,   
    CONSTRAINT fk_cv_vacina FOREIGN KEY (vacina_codigo)
        REFERENCES vacina (codigo) ON DELETE RESTRICT   
);

-- ---------------------------------------------------------------------
-- ADOTANTE  (classe Adotante)
-- O codigo do banco é o atributo codigo do Adotante.java.
-- ---------------------------------------------------------------------
CREATE TABLE adotante (
    codigo     INT            NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(100)   NOT NULL,
    idade      INT            NOT NULL,
    cpf        CHAR(11)       NOT NULL,                
    renda      DECIMAL(10,2)  NOT NULL,
    endereco   VARCHAR(200)   NOT NULL,
    email      VARCHAR(120)   NOT NULL,
    telefone   VARCHAR(15)    NOT NULL,
    PRIMARY KEY (codigo),
    UNIQUE KEY uq_adotante_cpf   (cpf),
    UNIQUE KEY uq_adotante_email (email),
    CONSTRAINT ck_adotante_idade CHECK (idade >= 18),  
    CONSTRAINT ck_adotante_renda CHECK (renda >= 0),
    CONSTRAINT ck_adotante_cpf   CHECK (cpf REGEXP '^[0-9]{11}$')
);

-- ---------------------------------------------------------------------
-- ADOCAO 
-- Regra do ONG.registrarAdocao() feita pelo próprio banco:
--   um animal só pode ter UMA adoção "Em andamento" ou "Concluída".
--   A coluna animal_ativo só tem valor nesses dois casos, e é UNIQUE.
--   Adoções "Cancelada" ficam NULL e podem se repetir à vontade.
-- ---------------------------------------------------------------------
CREATE TABLE adocao (
    codigo           INT   NOT NULL AUTO_INCREMENT,
    animal_codigo    INT   NOT NULL,
    adotante_codigo  INT   NOT NULL,
    data             DATE  NOT NULL,
    situacao         ENUM('Em andamento','Concluída','Cancelada')
                           NOT NULL DEFAULT 'Em andamento',
    animal_ativo     INT GENERATED ALWAYS AS (
                         CASE WHEN situacao IN ('Em andamento','Concluída')
                              THEN animal_codigo END
                     ) STORED,
    PRIMARY KEY (codigo),
    UNIQUE KEY uq_adocao_animal_ativo (animal_ativo),
    CONSTRAINT fk_adocao_animal FOREIGN KEY (animal_codigo)
        REFERENCES animal (codigo) ON DELETE RESTRICT,   -- não some do histórico
    CONSTRAINT fk_adocao_adotante FOREIGN KEY (adotante_codigo)
        REFERENCES adotante (codigo) ON DELETE RESTRICT
);

-- ---------------------------------------------------------------------
-- USUARIO_ONG  (login da Área da ONG)
-- ---------------------------------------------------------------------
CREATE TABLE usuario_ong (
    codigo      INT          NOT NULL AUTO_INCREMENT,
    login       VARCHAR(40)  NOT NULL,
    senha_hash  CHAR(64)     NOT NULL,
    PRIMARY KEY (codigo),
    UNIQUE KEY uq_usuario_login (login)
);

-- ---------------------------------------------------------------------
-- MENSAGEM  (formulário da página contato.html)
-- ---------------------------------------------------------------------
CREATE TABLE mensagem (
    codigo  INT           NOT NULL AUTO_INCREMENT,
    nome    VARCHAR(100)  NOT NULL,
    email   VARCHAR(120)  NOT NULL,
    texto   VARCHAR(1000) NOT NULL,
    data    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo)
);

-- =====================================================================
-- VIEWS (consultas prontas)
-- =====================================================================

-- Animais com "adotado" e a "Disponibilidade" que o site mostra.
CREATE VIEW vw_animais AS
SELECT
    a.codigo, a.nome, a.especie, a.idade, a.sexo, a.foto_url, a.descricao,
    a.adestrado, a.temperamento,
    EXISTS (SELECT 1 FROM adocao d
            WHERE d.animal_codigo = a.codigo AND d.situacao = 'Concluída') AS adotado,
    CASE
        WHEN EXISTS (SELECT 1 FROM adocao d
                     WHERE d.animal_codigo = a.codigo AND d.situacao = 'Concluída')
            THEN 'Adotado'
        WHEN EXISTS (SELECT 1 FROM adocao d
                     WHERE d.animal_codigo = a.codigo AND d.situacao = 'Em andamento')
            THEN 'Em processo de adoção'
        ELSE 'Disponível'
    END AS disponibilidade
FROM animal a;

-- Histórico de adoções (o que a classe Historico guarda).
CREATE VIEW vw_historico AS
SELECT
    d.codigo        AS codigo_adocao,
    d.data,
    d.situacao,
    an.codigo       AS codigo_animal,
    an.nome         AS animal,
    an.especie,
    ad.nome         AS adotante,
    ad.cpf,
    ad.email
FROM adocao d
JOIN animal   an ON an.codigo = d.animal_codigo
JOIN adotante ad ON ad.codigo = d.adotante_codigo;

-- =====================================================================
-- DADOS INICIAIS (animais da ONG, adotantes e adoções de exemplo)
-- =====================================================================
INSERT INTO vacina (nome, fabricante, lote) VALUES
    ('Antirrábica', 'ASTRA', 'L001'),   
    ('V10',         'SAGE',  'L002'),   
    ('V4 Felina',   'SAGE',  'L005');  

INSERT INTO animal (nome, especie, idade, sexo, foto_url, descricao, adestrado, temperamento) VALUES
    ('Pitico', 'Gato', 2, 'Macho',
        'fotos/pitico.jpg',
        'Gato preto de pelo longo. Adora um tapinha na bundinha! É calmo e carinhoso, mas às vezes dá umas mordidinhas.',
        NULL, 'Calmo e carinhoso, mas morde'),                                                         
    ('Catatau', 'Cachorro', 8, 'Macho',
        'fotos/catatau.jpg',
        'Salsicha marrom, gordinho e muito dengoso. Se dá super bem com gatos.',
        FALSE, NULL),                                                                                   
    ('Pandora', 'Cachorro', 4, 'Fêmea',
        'https://images.unsplash.com/photo-1612468655278-56aec062f63b?w=600&auto=format&fit=crop',
        'Blue heeler branca com pintinhas pretas. Bem lerdinha e muito carinhosa.',
        FALSE, NULL),                                                                                   
    ('Milton', 'Gato', 6, 'Macho',
        'https://images.unsplash.com/photo-1568309386325-ef86f13ac533?w=600&auto=format&fit=crop',
        'Siamês bem gordinho. Passa o dia dormindo no sol e nunca recusa um petisco.',
        NULL, 'Tranquilo e comilão'),                                                                   
    ('Didi', 'Gato', 1, 'Fêmea',
        'fotos/didi.jpg',
        'Gatinha branca com cinza, com a cauda bem comprida e peluda. Curiosa e cheia de energia.',
        NULL, 'Curiosa e brincalhona'),                                                                 
    ('Luna', 'Cachorro', 8, 'Fêmea',
        'https://images.unsplash.com/photo-1537316607779-c335274f5a6f?w=600&auto=format&fit=crop',
        'Pastora belga que quebrou a pata e não teve recuperação total, mas vive bem e é muito obediente. Procura um lar tranquilo para a melhor idade.',
        TRUE, NULL),                                                                                   
    ('Bigol Deagle', 'Cachorro', 3, 'Macho',
        'https://images.unsplash.com/photo-1724367269355-3fcfa12e99c1?w=600&auto=format&fit=crop',
        'Pequeno porte, sem raça definida, preto com focinho marrom. Sofreu muito na rua e ainda é medroso e arisco, mas está doido para encontrar uma família com paciência para ele.',
        FALSE, NULL),                                                                                  
    ('Ernesto', 'Gato', 2, 'Macho',
        'https://images.unsplash.com/photo-1554408995-3f60b0d14ee5?w=600&auto=format&fit=crop',
        'Laranjinha de pequeno porte, MUITO dengoso e companheiro. Adora um tapinha na bundinha. Já é castrado, mas ainda não tomou as vacinas.',
        NULL, 'Muito dengoso');                                                                         

INSERT INTO carteira_vacina (animal_codigo, vacina_codigo, data_aplicacao) VALUES
    (1, 3, '2026-03-10'), (1, 1, '2026-03-10'),   
    (3, 2, '2026-05-20'), (3, 1, '2026-05-20'),   
    (4, 3, '2026-02-11'), (4, 1, '2026-02-11'),   
    (5, 3, '2026-08-05'),                         
    (6, 2, '2026-04-15'), (6, 1, '2026-04-15'),   
    (7, 2, '2026-09-02');     

INSERT INTO adotante (nome, idade, cpf, renda, endereco, email, telefone) VALUES
    ('Ana Ju',                         18, '12345678900', 2500.00, 'Rua dos sonhos, 100',   'anaju@email.com',    '(64) 99999-9999'),
    ('LAINE',                          20, '98765432100', 3000.00, 'Rua dos sonhos, 50',     'laine@email.com',    '(64) 99999-9999'),
    ('Vinicius Henrique Alves Barros', 23, '45678912300', 2200.00, 'Rua das paineiras', 'vinicius@email.com', '(64) 99999-9999');

-- Adoções já concluídas 
INSERT INTO adocao (animal_codigo, adotante_codigo, data, situacao) VALUES
    (1, (SELECT codigo FROM adotante WHERE cpf = '45678912300'), '2026-11-11', 'Concluída'),   
    (2, (SELECT codigo FROM adotante WHERE cpf = '98765432100'), '2026-11-20', 'Concluída');   

-- Uma solicitação em andamento, para a ONG aprovar ou recusar na demonstração
INSERT INTO adocao (animal_codigo, adotante_codigo, data)
VALUES (3, (SELECT codigo FROM adotante WHERE cpf = '12345678900'), '2026-12-01');  

-- Login da Área da ONG:  usuário "ong"  /  senha "adotaai123"
INSERT INTO usuario_ong (login, senha_hash) VALUES ('ong', SHA2('adotaai123', 256));

INSERT INTO mensagem (nome, email, texto) VALUES
    ('Rebeca', 'Rebeca@email.com', 'Vocês aceitam doação de ração? Gostaria de ajudar.');
