// =====================================================================
// Adota Aí - Área da ONG
// Tudo é lido e gravado pelo servidor Java (que aplica as regras da classe ONG
// e salva no MySQL). Usa as funções api(), esc(), textoIdade() e formatarData()
// do script.js.
// =====================================================================
(function () {
    let animais = [];
    let adotantes = [];
    let adocoes = [];
    let mensagens = [];

    const $ = id => document.getElementById(id);

    function mostrarAviso(id, texto, erro = false) {
        const aviso = $(id);
        aviso.textContent = texto;
        aviso.style.color = erro ? "#a33f2d" : "";
    }

    function valor(v) {
        return v !== undefined && v !== null && String(v).trim() !== "" ? String(v) : "Não informado";
    }

    function dinheiro(v) {
        return Number(v).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
    }

    function cpfFormatado(cpf) {
        return String(cpf).replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, "$1.$2.$3-$4");
    }

    function classeSituacao(situacao) {
        if (situacao === "Concluída") return "concluida";
        if (situacao === "Cancelada") return "cancelada";
        return "em-andamento";
    }

    // ---------------------------------------------------------------
    // Carregamento
    // ---------------------------------------------------------------
    async function carregar() {
        try {
            [animais, adotantes, adocoes, mensagens] = await Promise.all([
                api("animais"), api("adotantes"), api("adocoes"), api("mensagens")
            ]);
            desenhar();
        } catch (erro) {
            if (/login/i.test(erro.message)) {
                location.href = "login.html";
                return;
            }
            document.querySelector(".ong-content").insertAdjacentHTML("afterbegin",
                `<p class="notice">⚠️ ${esc(erro.message)}</p>`);
        }
    }

    // ---------------------------------------------------------------
    // Navegação entre painéis e logout
    // ---------------------------------------------------------------
    function mostrarPainel(nome) {
        document.querySelectorAll(".ong-tab").forEach(b => b.classList.toggle("active", b.dataset.panel === nome));
        document.querySelectorAll(".ong-panel").forEach(p => p.classList.toggle("active", p.id === "panel-" + nome));
    }
    document.querySelectorAll(".ong-tab").forEach(b => b.addEventListener("click", () => mostrarPainel(b.dataset.panel)));
    document.querySelectorAll("[data-go]").forEach(b => b.addEventListener("click", () => mostrarPainel(b.dataset.go)));

    $("logout").addEventListener("click", async () => {
        await api("logout", "POST").catch(() => {});
        location.href = "index.html";
    });

    // ---------------------------------------------------------------
    // Animais
    // ---------------------------------------------------------------
    const formAnimal = $("animal-form");

    // Cachorro mostra "Adestrado?"; Gato mostra "Temperamento".
    function ajustarCamposEspecie() {
        const especie = $("animal-species").value;
        $("field-trained").hidden = especie === "Gato";
        $("field-temper").hidden = especie !== "Gato";
    }
    $("animal-species").addEventListener("change", ajustarCamposEspecie);

    // ----- Foto: arquivo do computador ou link -----
    let fotoArquivo = ""; // imagem escolhida, já reduzida, em formato data URL

    function mostrarPrevia(src) {
        $("photo-preview").hidden = !src;
        $("photo-preview-img").src = src || "";
    }

    // Reduz a foto para no máximo 900 px (fica leve e carrega rápido no site).
    function reduzirImagem(arquivo) {
        return new Promise((resolve, reject) => {
            const leitor = new FileReader();
            leitor.onerror = () => reject(new Error("Não foi possível ler o arquivo."));
            leitor.onload = () => {
                const img = new Image();
                img.onerror = () => reject(new Error("O arquivo escolhido não é uma imagem válida."));
                img.onload = () => {
                    const escala = Math.min(1, 900 / Math.max(img.width, img.height));
                    const canvas = document.createElement("canvas");
                    canvas.width = Math.round(img.width * escala);
                    canvas.height = Math.round(img.height * escala);
                    canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
                    resolve(canvas.toDataURL("image/jpeg", 0.85));
                };
                img.src = leitor.result;
            };
            leitor.readAsDataURL(arquivo);
        });
    }

    $("animal-photo-file").addEventListener("change", async evento => {
        const arquivo = evento.target.files[0];
        if (!arquivo) return;
        try {
            fotoArquivo = await reduzirImagem(arquivo);
            $("animal-photo").value = "";
            mostrarPrevia(fotoArquivo);
        } catch (erro) {
            fotoArquivo = "";
            evento.target.value = "";
            mostrarAviso("animal-feedback", erro.message, true);
        }
    });

    $("animal-photo").addEventListener("input", () => {
        fotoArquivo = "";
        $("animal-photo-file").value = "";
        mostrarPrevia($("animal-photo").value.trim());
    });

    $("photo-remove").addEventListener("click", () => {
        fotoArquivo = "";
        $("animal-photo-file").value = "";
        $("animal-photo").value = "";
        mostrarPrevia("");
    });

    function limparFormAnimal() {
        formAnimal.reset();
        fotoArquivo = "";
        mostrarPrevia("");
        $("animal-id").value = "";
        $("animal-form-title").textContent = "Cadastrar novo animal";
        $("animal-submit").textContent = "Cadastrar animal";
        $("animal-cancel").hidden = true;
        ajustarCamposEspecie();
    }
    $("animal-cancel").addEventListener("click", limparFormAnimal);

    formAnimal.addEventListener("submit", async evento => {
        evento.preventDefault();
        const id = $("animal-id").value;
        const especie = $("animal-species").value;
        const dados = {
            nome: $("animal-name").value.trim(),
            especie,
            idade: $("animal-age").value,
            sexo: $("animal-sex").value,
            fotoUrl: $("animal-photo").value.trim(),
            fotoArquivo,
            descricao: $("animal-description").value.trim(),
            adestrado: especie === "Cachorro" ? $("animal-trained").value : "",
            temperamento: especie === "Gato" ? $("animal-temper").value.trim() : ""
        };
        try {
            if (id) {
                await api("animais/" + id, "PUT", dados);
                mostrarAviso("animal-feedback", "Cadastro atualizado no banco de dados.");
            } else {
                await api("animais", "POST", dados);
                mostrarAviso("animal-feedback", "Animal cadastrado no banco de dados.");
            }
            limparFormAnimal();
            await carregar();
        } catch (erro) {
            mostrarAviso("animal-feedback", erro.message, true);
        }
    });

    $("animal-list").addEventListener("click", async evento => {
        const botao = evento.target.closest("button[data-action]");
        if (botao) {
            const animal = animais.find(a => a.codigo === Number(botao.dataset.id));
            if (!animal) return;
            if (botao.dataset.action === "remove") {
                if (!confirm(`Remover ${animal.nome} do cadastro?`)) return;
                try {
                    await api("animais/" + animal.codigo, "DELETE");
                    await carregar();
                } catch (erro) {
                    alert(erro.message);
                }
            } else {
                $("animal-id").value = animal.codigo;
                $("animal-name").value = animal.nome;
                $("animal-species").value = animal.especie;
                $("animal-age").value = animal.idade;
                $("animal-sex").value = animal.sexo;
                $("animal-photo").value = animal.fotoUrl || "";
                $("animal-photo-file").value = "";
                fotoArquivo = "";
                mostrarPrevia(animal.fotoUrl);
                $("animal-description").value = animal.descricao || "";
                $("animal-trained").value = animal.especie === "Cachorro" ? String(animal.adestrado) : "";
                $("animal-temper").value = animal.temperamento || "";
                ajustarCamposEspecie();
                $("animal-form-title").textContent = "Editar animal";
                $("animal-submit").textContent = "Salvar alterações";
                $("animal-cancel").hidden = false;
                mostrarPainel("animais");
                window.scrollTo({ top: 0, behavior: "smooth" });
            }
            return;
        }
        const cartao = evento.target.closest("[data-detail-type]");
        if (cartao) abrirFicha("animal", Number(cartao.dataset.id));
    });

    // ---------------------------------------------------------------
    // Adotantes
    // ---------------------------------------------------------------
    const formAdotante = $("adopter-form");

    function limparFormAdotante() {
        formAdotante.reset();
        $("adopter-id").value = "";
        $("adopter-form-title").textContent = "Cadastrar novo adotante";
        $("adopter-submit").textContent = "Cadastrar adotante";
        $("adopter-cancel").hidden = true;
    }
    $("adopter-cancel").addEventListener("click", limparFormAdotante);

    formAdotante.addEventListener("submit", async evento => {
        evento.preventDefault();
        const id = $("adopter-id").value;
        const dados = {
            nome: $("adopter-name").value.trim(),
            idade: $("adopter-age").value,
            cpf: $("adopter-cpf").value,
            email: $("adopter-email").value.trim(),
            telefone: $("adopter-phone").value.trim(),
            renda: $("adopter-income").value,
            endereco: $("adopter-address").value.trim()
        };
        try {
            if (id) {
                await api("adotantes/" + id, "PUT", dados);
                mostrarAviso("adopter-feedback", "Cadastro de adotante atualizado.");
            } else {
                await api("adotantes", "POST", dados);
                mostrarAviso("adopter-feedback", "Adotante cadastrado no banco de dados.");
            }
            limparFormAdotante();
            await carregar();
        } catch (erro) {
            mostrarAviso("adopter-feedback", erro.message, true);
        }
    });

    $("adopter-list").addEventListener("click", async evento => {
        const botao = evento.target.closest("button[data-adopter-action]");
        if (botao) {
            const adotante = adotantes.find(a => a.codigo === Number(botao.dataset.id));
            if (!adotante) return;
            if (botao.dataset.adopterAction === "remove") {
                if (!confirm(`Remover ${adotante.nome} do cadastro?`)) return;
                try {
                    await api("adotantes/" + adotante.codigo, "DELETE");
                    await carregar();
                } catch (erro) {
                    alert(erro.message);
                }
            } else {
                $("adopter-id").value = adotante.codigo;
                $("adopter-name").value = adotante.nome;
                $("adopter-age").value = adotante.idade;
                $("adopter-cpf").value = cpfFormatado(adotante.cpf);
                $("adopter-email").value = adotante.email;
                $("adopter-phone").value = adotante.telefone;
                $("adopter-income").value = adotante.renda;
                $("adopter-address").value = adotante.endereco;
                $("adopter-form-title").textContent = "Editar adotante";
                $("adopter-submit").textContent = "Salvar alterações";
                $("adopter-cancel").hidden = false;
                mostrarPainel("adotantes");
                window.scrollTo({ top: 0, behavior: "smooth" });
            }
            return;
        }
        const cartao = evento.target.closest("[data-detail-type]");
        if (cartao) abrirFicha("adotante", Number(cartao.dataset.id));
    });

    // ---------------------------------------------------------------
    // Adoções
    // ---------------------------------------------------------------
    $("new-adoption-form").addEventListener("submit", async evento => {
        evento.preventDefault();
        const adotante = adotantes.find(a => a.cpf === $("new-adoption-adopter").value);
        if (!adotante) return;
        try {
            // Manda os dados do adotante já cadastrado; o servidor usa o CPF para achá-lo.
            const resposta = await api("adocoes", "POST", {
                animal: $("new-adoption-animal").value,
                cpf: adotante.cpf, nome: adotante.nome, idade: adotante.idade, email: adotante.email,
                telefone: adotante.telefone, renda: adotante.renda, endereco: adotante.endereco
            });
            mostrarAviso("new-adoption-feedback", resposta.mensagem);
            await carregar();
        } catch (erro) {
            mostrarAviso("new-adoption-feedback", erro.message, true);
        }
    });

    $("adoption-list").addEventListener("click", async evento => {
        const botao = evento.target.closest("button[data-adoption-action]");
        if (botao) {
            const acao = botao.dataset.adoptionAction; // "aprovar" ou "cancelar"
            const texto = acao === "aprovar" ? "Aprovar esta adoção?" : "Recusar/cancelar esta solicitação?";
            if (!confirm(texto)) return;
            try {
                await api(`adocoes/${botao.dataset.id}/${acao}`, "POST");
                await carregar();
            } catch (erro) {
                alert(erro.message);
            }
            return;
        }
        const cartao = evento.target.closest("[data-detail-type]");
        if (cartao) abrirFicha("adocao", Number(cartao.dataset.id));
    });

    // ---------------------------------------------------------------
    // Ficha completa (modal)
    // ---------------------------------------------------------------
    const modalFicha = $("record-modal");
    function fecharFicha() { modalFicha.classList.remove("open"); }
    $("close-record-modal").addEventListener("click", fecharFicha);
    modalFicha.addEventListener("click", e => { if (e.target === modalFicha) fecharFicha(); });
    document.addEventListener("keydown", e => { if (e.key === "Escape") fecharFicha(); });

    function item(rotulo, v, largo = false) {
        return `<div class="detail-item${largo ? " wide" : ""}"><span class="detail-label">${esc(rotulo)}</span><span class="detail-value">${esc(valor(v))}</span></div>`;
    }

    function secao(titulo, itens) {
        return `<section class="detail-section"><h3>${esc(titulo)}</h3><div class="detail-grid">${itens.join("")}</div></section>`;
    }

    function itensAnimal(a) {
        const lista = [
            item("Código", a.codigo),
            item("Nome", a.nome),
            item("Espécie", a.especie),
            item("Idade", textoIdade(a.idade)),
            item("Sexo", a.sexo),
            item("Disponibilidade", a.disponibilidade)
        ];
        if (a.especie === "Cachorro") lista.push(item("Adestrado", a.adestrado ? "Sim" : "Não"));
        if (a.especie === "Gato") lista.push(item("Temperamento", a.temperamento));
        lista.push(item("Descrição", a.descricao, true));
        return lista;
    }

    function itensAdotante(p) {
        return [
            item("Código", p.codigo),
            item("Nome completo", p.nome),
            item("Idade", p.idade + " anos"),
            item("CPF", cpfFormatado(p.cpf)),
            item("E-mail", p.email),
            item("Telefone", p.telefone),
            item("Renda mensal", dinheiro(p.renda)),
            item("Endereço completo", p.endereco, true)
        ];
    }

    function abrirFicha(tipo, id) {
        let titulo = "";
        let html = "";
        if (tipo === "animal") {
            const a = animais.find(x => x.codigo === id);
            if (!a) return;
            titulo = "Ficha do animal: " + a.nome;
            const foto = a.fotoUrl ? `<img class="detail-photo" src="${esc(a.fotoUrl)}" alt="Foto de ${esc(a.nome)}">` : "";
            const vacinas = a.vacinas.length
                ? a.vacinas.map(v => item(v.nome, `${v.fabricante} · lote ${v.lote}${v.dataAplicacao ? " · " + formatarData(v.dataAplicacao) : ""}`))
                : [item("Vacinas", "Nenhuma vacina registrada")];
            html = foto + secao("Informações do animal", itensAnimal(a)) + secao("Carteira de vacinação", vacinas) + `
                <form class="vacina-form" id="vacina-form">
                    <input name="nome" required maxlength="60" placeholder="Vacina (ex.: V10)">
                    <input name="fabricante" required maxlength="60" placeholder="Fabricante">
                    <input name="lote" required maxlength="30" placeholder="Lote">
                    <input name="dataAplicacao" type="date" title="Data de aplicação">
                    <button class="btn orange" type="submit">Adicionar vacina</button>
                    <span class="feedback-admin" id="vacina-feedback"></span>
                </form>`;
        } else if (tipo === "adotante") {
            const p = adotantes.find(x => x.codigo === id);
            if (!p) return;
            const pedidos = adocoes.filter(d => d.adotante.codigo === id);
            titulo = "Ficha do adotante: " + p.nome;
            html = secao("Informações do adotante", itensAdotante(p)) + secao("Solicitações", [
                item("Quantidade", pedidos.length),
                item("Animais", pedidos.map(d => `${d.animal.nome} (${d.situacao})`).join(", "), true)
            ]);
        } else {
            const d = adocoes.find(x => x.codigo === id);
            if (!d) return;
            titulo = "Adoção #" + d.codigo;
            html = secao("Informações da adoção", [
                item("Código", d.codigo),
                item("Data da solicitação", formatarData(d.data)),
                item("Situação", d.situacao)
            ]) + secao("Animal", itensAnimal(d.animal)) + secao("Adotante", itensAdotante(d.adotante));
        }
        $("record-modal-title").textContent = titulo;
        $("record-modal-content").innerHTML = html;
        modalFicha.classList.add("open");

        const formVacina = $("vacina-form");
        if (formVacina) {
            formVacina.addEventListener("submit", async evento => {
                evento.preventDefault();
                try {
                    await api(`animais/${id}/vacinas`, "POST", new FormData(formVacina));
                    await carregar();
                    abrirFicha("animal", id); // reabre com a vacina nova
                } catch (erro) {
                    mostrarAviso("vacina-feedback", erro.message, true);
                }
            });
        }
    }

    // ---------------------------------------------------------------
    // Desenho das listas
    // ---------------------------------------------------------------
    function desenhar() {
        $("stat-animals").textContent = animais.length;
        $("stat-adopters").textContent = adotantes.length;
        $("stat-pending").textContent = adocoes.filter(d => d.situacao === "Em andamento").length;
        $("stat-approved").textContent = adocoes.filter(d => d.situacao === "Concluída").length;

        $("animal-list").innerHTML = animais.length ? animais.map(a => `
            <article class="admin-row clickable" data-detail-type="animal" data-id="${a.codigo}" tabindex="0">
                <div><h3>${esc(a.nome)} · ${esc(a.especie)}</h3>
                <p>${textoIdade(a.idade)} · ${esc(a.sexo)} · ${esc(a.disponibilidade)} · 💉 ${a.vacinas.length}</p>
                <span class="detail-hint">Clique para ver a ficha e a carteira de vacinação</span></div>
                <div class="row-actions">
                    <button class="small-btn edit-btn" data-action="edit" data-id="${a.codigo}" type="button">Editar</button>
                    <button class="small-btn remove-btn" data-action="remove" data-id="${a.codigo}" type="button">Remover</button>
                </div>
            </article>`).join("") : '<div class="empty-state">Nenhum animal cadastrado ainda.</div>';

        $("adopter-list").innerHTML = adotantes.length ? adotantes.map(p => `
            <article class="admin-row clickable" data-detail-type="adotante" data-id="${p.codigo}" tabindex="0">
                <div><h3>${esc(p.nome)}</h3>
                <p>${esc(p.email)} · ${esc(p.telefone)} · CPF ${cpfFormatado(p.cpf)}</p>
                <span class="detail-hint">Clique para ver todas as informações</span></div>
                <div class="row-actions">
                    <button class="small-btn edit-btn" data-adopter-action="edit" data-id="${p.codigo}" type="button">Editar</button>
                    <button class="small-btn remove-btn" data-adopter-action="remove" data-id="${p.codigo}" type="button">Remover</button>
                </div>
            </article>`).join("") : '<div class="empty-state">Nenhum adotante cadastrado ainda.</div>';

        // Mais recentes primeiro; os botões só aparecem para pedidos em andamento.
        $("adoption-list").innerHTML = adocoes.length ? [...adocoes].reverse().map(d => `
            <article class="admin-row clickable" data-detail-type="adocao" data-id="${d.codigo}" tabindex="0">
                <div><h3>#${d.codigo} · ${esc(d.adotante.nome)} → ${esc(d.animal.nome)}</h3>
                <p>${formatarData(d.data)} · ${esc(d.adotante.email)}</p>
                <span class="status ${classeSituacao(d.situacao)}">${esc(d.situacao)}</span>
                <span class="detail-hint">Clique para ver os dados completos</span></div>
                ${d.situacao === "Em andamento" ? `
                <div class="row-actions">
                    <button class="small-btn accept-btn" data-adoption-action="aprovar" data-id="${d.codigo}" type="button">Aprovar</button>
                    <button class="small-btn deny-btn" data-adoption-action="cancelar" data-id="${d.codigo}" type="button">Recusar</button>
                </div>` : ""}
            </article>`).join("") : '<div class="empty-state">Nenhuma solicitação de adoção ainda.</div>';

        $("message-list").innerHTML = mensagens.length ? mensagens.map(m => `
            <article class="admin-row">
                <div><h3>${esc(m.nome)} · ${esc(m.email)}</h3>
                <p>${esc(m.data)}</p>
                <p class="mensagem-texto">${esc(m.texto)}</p></div>
            </article>`).join("") : '<div class="empty-state">Nenhuma mensagem recebida.</div>';

        // Opções do formulário "Registrar adoção"
        $("new-adoption-adopter").innerHTML = '<option value="">Selecione</option>' + adotantes.map(p =>
            `<option value="${esc(p.cpf)}">${esc(p.nome)} (CPF ${cpfFormatado(p.cpf)})</option>`).join("");
        const disponiveis = animais.filter(a => a.disponibilidade === "Disponível");
        $("new-adoption-animal").innerHTML = '<option value="">Selecione</option>' + disponiveis.map(a =>
            `<option value="${a.codigo}">${esc(a.nome)} (${esc(a.especie)})</option>`).join("");
    }

    // Abre as fichas também pelo teclado (Enter).
    document.querySelectorAll(".admin-list").forEach(lista => lista.addEventListener("keydown", e => {
        const cartao = e.target.closest("[data-detail-type]");
        if (e.key === "Enter" && cartao && e.target === cartao) {
            abrirFicha(cartao.dataset.detailType, Number(cartao.dataset.id));
        }
    }));

    ajustarCamposEspecie();
    carregar();
})();
