// =====================================================================
// Adota Aí - JavaScript das páginas públicas
// Os dados vêm do servidor Java (Servidor.java), que lê o banco MySQL.
// =====================================================================

// Faz um pedido à API e devolve o JSON. Se o servidor responder com erro,
// lança um Error com a mensagem que veio do Java.
async function api(caminho, metodo = "GET", dados = null) {
    const opcoes = { method: metodo, credentials: "same-origin" };
    if (dados) {
        opcoes.body = new URLSearchParams(dados);
    }

    let resposta;
    try {
        resposta = await fetch("/api/" + caminho, opcoes);
    } catch (erro) {
        throw new Error("Não foi possível falar com o servidor. Ele está ligado? Abra o site por http://localhost:8080");
    }

    const corpo = await resposta.json().catch(() => ({}));
    if (!resposta.ok) {
        throw new Error(corpo.erro || "Erro " + resposta.status);
    }
    return corpo;
}

// Evita que um texto digitado vire HTML na página.
function esc(valor) {
    return String(valor ?? "").replace(/[&<>"']/g, c =>
        ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

// 0 -> "Filhote (menos de 1 ano)", 1 -> "1 ano", 3 -> "3 anos"
function textoIdade(idade) {
    if (idade === 0) return "Filhote (menos de 1 ano)";
    if (idade === 1) return "1 ano";
    return idade + " anos";
}

function formatarData(iso) {
    if (!iso) return "";
    const [ano, mes, dia] = String(iso).split("-");
    return dia ? `${dia}/${mes}/${ano}` : iso;
}

function classeDisponibilidade(texto) {
    if (texto === "Disponível") return "disponivel";
    if (texto === "Adotado") return "adotado";
    return "processo";
}

function fotoDoAnimal(animal) {
    if (animal.fotoUrl) {
        return `<img src="${esc(animal.fotoUrl)}" alt="Foto de ${esc(animal.nome)}">`;
    }
    const icone = animal.especie === "Gato" ? "🐱" : "🐶";
    return `<div class="foto-vazia" aria-hidden="true">${icone}</div>`;
}

// Cartão do animal (usado no Início e na página Animais).
function cartaoAnimal(animal) {
    const extra = animal.especie === "Cachorro"
        ? `<p><strong>Adestrado:</strong> ${animal.adestrado ? "Sim" : "Não"}</p>`
        : `<p><strong>Temperamento:</strong> ${esc(animal.temperamento)}</p>`;

    const vacinas = animal.vacinas.length
        ? `<ul class="lista-vacinas">${animal.vacinas.map(v =>
            `<li>💉 ${esc(v.nome)}${v.dataAplicacao ? " — " + formatarData(v.dataAplicacao) : ""}</li>`).join("")}</ul>`
        : `<p class="sem-vacina">Nenhuma vacina registrada ainda.</p>`;

    const botao = animal.disponibilidade === "Disponível"
        ? `<a class="btn dark" href="quero-adotar.html?animal=${animal.codigo}">Quero adotar</a>`
        : `<p class="aviso-indisponivel">${animal.disponibilidade === "Adotado"
            ? "Este amigo já encontrou um lar! ♥"
            : "Já existe um pedido de adoção em análise."}</p>`;

    return `
        <details class="animal-card">
            <summary>
                ${fotoDoAnimal(animal)}
                <div class="animal-info">
                    <span class="tag">${esc(animal.especie)}</span>
                    <span class="selo ${classeDisponibilidade(animal.disponibilidade)}">${esc(animal.disponibilidade)}</span>
                    <h3>${esc(animal.nome)}</h3>
                    <p>📍 Iporá - GO</p>
                    <p>🐾 ${textoIdade(animal.idade)} · ${esc(animal.sexo)}</p>
                    <p class="ver-mais">Ver mais informações ↓</p>
                </div>
            </summary>
            <div class="animal-details">
                <h3>${esc(animal.nome)}</h3>
                ${animal.descricao ? `<p>${esc(animal.descricao)}</p>` : ""}
                <p><strong>Idade:</strong> ${textoIdade(animal.idade)}</p>
                <p><strong>Sexo:</strong> ${esc(animal.sexo)}</p>
                ${extra}
                <p><strong>Carteira de vacinação:</strong></p>
                ${vacinas}
                ${botao}
            </div>
        </details>`;
}

function mostrarErro(elemento, erro) {
    elemento.innerHTML = `<p class="erro-carregar">⚠️ ${esc(erro.message)}</p>`;
}

// ---------------------------------------------------------------------
// Página Inicial: alguns animais disponíveis em destaque
// ---------------------------------------------------------------------
const areaDestaques = document.getElementById("featured-animals");
if (areaDestaques) {
    api("animais")
        .then(animais => {
            const disponiveis = animais.filter(a => a.disponibilidade === "Disponível").slice(0, 4);
            areaDestaques.innerHTML = disponiveis.length
                ? disponiveis.map(cartaoAnimal).join("")
                : "<p>No momento todos os nossos amigos já têm um lar! ♥</p>";
        })
        .catch(erro => mostrarErro(areaDestaques, erro));
}

// ---------------------------------------------------------------------
// Página Animais: lista, filtros e busca
// ---------------------------------------------------------------------
const areaAnimais = document.getElementById("all-animals");
if (areaAnimais) {
    const filtros = document.querySelectorAll(".filter");
    const pesquisa = document.getElementById("animal-search");
    let todos = [];
    let filtroAtual = "Todos";

    // A busca da página inicial chega como ?busca=...
    const buscaInicial = new URLSearchParams(location.search).get("busca");
    if (buscaInicial && pesquisa) {
        pesquisa.value = buscaInicial;
    }

    function atualizarLista() {
        const termo = (pesquisa ? pesquisa.value : "").trim().toLowerCase();
        const lista = todos.filter(animal => {
            if (filtroAtual === "Disponíveis" && animal.disponibilidade !== "Disponível") return false;
            if ((filtroAtual === "Cachorro" || filtroAtual === "Gato") && animal.especie !== filtroAtual) return false;
            return animal.nome.toLowerCase().includes(termo) || animal.especie.toLowerCase().includes(termo);
        });
        areaAnimais.innerHTML = lista.length
            ? lista.map(cartaoAnimal).join("")
            : "<p>Nenhum animal encontrado.</p>";
    }

    filtros.forEach(botao => {
        botao.addEventListener("click", () => {
            filtros.forEach(f => f.classList.remove("active"));
            botao.classList.add("active");
            filtroAtual = botao.dataset.filter;
            atualizarLista();
        });
    });

    if (pesquisa) {
        pesquisa.addEventListener("input", atualizarLista);
    }

    areaAnimais.innerHTML = "<p>Carregando animais...</p>";
    api("animais")
        .then(animais => { todos = animais; atualizarLista(); })
        .catch(erro => mostrarErro(areaAnimais, erro));
}

// ---------------------------------------------------------------------
// Página Quero adotar: escolhe o animal e envia a solicitação
// ---------------------------------------------------------------------
const formAdocao = document.getElementById("form-adocao");
if (formAdocao) {
    const seletor = document.getElementById("animal-desejado");
    const aviso = formAdocao.querySelector(".feedback");
    const escolhido = new URLSearchParams(location.search).get("animal");

    function carregarDisponiveis() {
        return api("animais").then(animais => {
            const disponiveis = animais.filter(a => a.disponibilidade === "Disponível");
            seletor.innerHTML = '<option value="">Selecione um animal</option>' + disponiveis.map(a =>
                `<option value="${a.codigo}">${esc(a.nome)} (${esc(a.especie)}, ${textoIdade(a.idade)})</option>`).join("");
            if (escolhido && disponiveis.some(a => String(a.codigo) === escolhido)) {
                seletor.value = escolhido;
            }
            if (!disponiveis.length) {
                seletor.innerHTML = '<option value="">Nenhum animal disponível no momento</option>';
            }
        });
    }

    carregarDisponiveis().catch(erro => {
        aviso.className = "feedback erro";
        aviso.textContent = erro.message;
    });

    formAdocao.addEventListener("submit", async evento => {
        evento.preventDefault();
        const botao = formAdocao.querySelector("button[type=submit]");
        botao.disabled = true;
        aviso.className = "feedback";
        aviso.textContent = "Enviando...";
        try {
            const resposta = await api("adocoes", "POST", new FormData(formAdocao));
            aviso.className = "feedback sucesso";
            aviso.textContent = resposta.mensagem;
            formAdocao.reset();
            await carregarDisponiveis();
        } catch (erro) {
            aviso.className = "feedback erro";
            aviso.textContent = erro.message;
        } finally {
            botao.disabled = false;
        }
    });
}

// ---------------------------------------------------------------------
// Página Quero adotar: acompanhar os pedidos pelo CPF
// ---------------------------------------------------------------------
const formConsulta = document.getElementById("form-consulta");
if (formConsulta) {
    const resultado = document.getElementById("resultado-consulta");
    const textos = {
        "Em andamento": "⏳ Em análise pela ONG",
        "Concluída": "✅ Aprovada! A ONG vai entrar em contato",
        "Cancelada": "❌ Não aprovada / cancelada"
    };
    formConsulta.addEventListener("submit", async evento => {
        evento.preventDefault();
        try {
            const pedidos = await api("adocoes/consulta", "POST", new FormData(formConsulta));
            resultado.innerHTML = pedidos.length
                ? pedidos.reverse().map(p => `
                    <div class="pedido">
                        <strong>${esc(p.animal)}</strong> (${esc(p.especie)}) · ${formatarData(p.data)}<br>
                        ${textos[p.situacao] || esc(p.situacao)}
                    </div>`).join("")
                : "<p>Nenhum pedido encontrado para esse CPF.</p>";
        } catch (erro) {
            resultado.innerHTML = `<p class="feedback erro">${esc(erro.message)}</p>`;
        }
    });
}

// ---------------------------------------------------------------------
// Página Contato
// ---------------------------------------------------------------------
const formContato = document.getElementById("form-contato");
if (formContato) {
    const aviso = formContato.querySelector(".feedback");
    formContato.addEventListener("submit", async evento => {
        evento.preventDefault();
        try {
            const resposta = await api("contato", "POST", new FormData(formContato));
            aviso.className = "feedback sucesso";
            aviso.textContent = resposta.mensagem;
            formContato.reset();
        } catch (erro) {
            aviso.className = "feedback erro";
            aviso.textContent = erro.message;
        }
    });
}
