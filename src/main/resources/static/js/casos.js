/*
 * Tela "Casos escalados" (p. 12 do wireframe).
 * Mostra a fila por ordem de chegada, o resumo do caso selecionado, o que o
 * bot já tentou, a conversa completa e o botão "Assumir caso".
 * Toda a regra fica no backend; o texto do cliente entra sempre como texto
 * (textContent), nunca como HTML.
 */
(function () {
    "use strict";

    const API = "/api";
    const INTERVALO_MS = 10000;
    const CHAVE_ATENDENTE = "wxn.atendente";

    const el = function (id) { return document.getElementById(id); };
    const seletorAtendente = el("atendente");
    const listaFila = el("lista-fila");
    const listaAtendimento = el("lista-atendimento");
    const botaoAssumir = el("btn-assumir");
    const botaoConversa = el("btn-conversa");
    const areaConversa = el("d-conversa");
    const aviso = el("aviso");

    let casoSelecionado = null;   // id do caso aberto no detalhe

    // ---------- API ----------

    async function chamar(caminho, corpo) {
        const opcoes = corpo === undefined
            ? { method: "GET" }
            : { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(corpo) };
        const resposta = await fetch(API + caminho, opcoes);
        const dados = await resposta.json().catch(function () { return null; });
        if (!resposta.ok) {
            const erro = new Error((dados && dados.mensagem) || "Erro " + resposta.status);
            erro.status = resposta.status;
            throw erro;
        }
        return dados;
    }

    // ---------- Atendentes ----------

    async function carregarAtendentes() {
        const atendentes = await chamar("/atendentes");
        let salvo = null;
        try { salvo = localStorage.getItem(CHAVE_ATENDENTE); } catch (e) { /* sem armazenamento */ }

        seletorAtendente.innerHTML = "";
        atendentes.forEach(function (a) {
            const opcao = document.createElement("option");
            opcao.value = a.id;
            opcao.textContent = a.nome;
            if (String(a.id) === salvo) opcao.selected = true;
            seletorAtendente.appendChild(opcao);
        });
    }

    seletorAtendente.addEventListener("change", function () {
        try { localStorage.setItem(CHAVE_ATENDENTE, seletorAtendente.value); } catch (e) { /* ignora */ }
    });

    // ---------- Lista ----------

    async function atualizarLista() {
        try {
            const painel = await chamar("/casos");
            desenharCards(listaFila, painel.fila, "fila");
            desenharCards(listaAtendimento, painel.emAtendimento, "atendimento");
            el("atualizado").textContent = "Atualizado às " + new Date().toLocaleTimeString("pt-BR").slice(0, 5)
                + ". A lista se atualiza sozinha a cada 10 segundos.";

            const todos = painel.fila.concat(painel.emAtendimento);
            if (casoSelecionado === null && painel.fila.length > 0) {
                abrirCaso(painel.fila[0].id);
            } else if (casoSelecionado !== null && todos.some(function (c) { return c.id === casoSelecionado; })) {
                abrirCaso(casoSelecionado, true);
            }
        } catch (erro) {
            el("atualizado").textContent = "Não consegui falar com o servidor. Verifique se a aplicação está rodando.";
            console.error(erro);
        }
    }

    function desenharCards(lista, casos, tipo) {
        lista.innerHTML = "";
        el("contador-" + tipo).textContent = casos.length;
        el("vazio-" + tipo).hidden = casos.length > 0;

        casos.forEach(function (caso) {
            const item = document.createElement("li");
            const card = document.createElement("button");
            card.type = "button";
            card.className = "card" + (caso.id === casoSelecionado ? " card--selecionado" : "");
            card.setAttribute("aria-current", caso.id === casoSelecionado ? "true" : "false");

            const protocolo = document.createElement("span");
            protocolo.className = "card__protocolo";
            protocolo.textContent = caso.protocolo;

            const linha1 = linha(caso.setor, tipo === "fila"
                ? "Espera: " + caso.tempoDeEsperaMinutos + " min"
                : caso.atendente);
            const linha2 = linha("Chegou " + caso.chegouEm, "");

            card.append(protocolo, linha1, linha2);
            card.addEventListener("click", function () { abrirCaso(caso.id); });
            item.appendChild(card);
            lista.appendChild(item);
        });
    }

    function linha(esquerda, direita) {
        const div = document.createElement("span");
        div.className = "card__linha";
        const a = document.createElement("span");
        a.textContent = esquerda;
        const b = document.createElement("span");
        b.textContent = direita || "";
        div.append(a, b);
        return div;
    }

    // ---------- Detalhe ----------

    async function abrirCaso(id, silencioso) {
        const mudouDeCaso = id !== casoSelecionado;
        casoSelecionado = id;
        if (mudouDeCaso) {
            esconderAviso();
            fecharConversa();
        }
        marcarSelecionado();
        try {
            const caso = await chamar("/casos/" + id);
            desenharDetalhe(caso);
        } catch (erro) {
            if (!silencioso) mostrarAviso(erro.message, false);
        }
    }

    function marcarSelecionado() {
        document.querySelectorAll(".card").forEach(function (card) { card.classList.remove("card--selecionado"); });
        // a lista é redesenhada a cada atualização; o destaque volta em desenharCards
        atualizarDestaque();
    }

    function atualizarDestaque() {
        [listaFila, listaAtendimento].forEach(function (lista) {
            lista.querySelectorAll(".card").forEach(function (card) {
                const protocolo = card.querySelector(".card__protocolo").textContent;
                const selecionado = protocolo === el("d-protocolo").textContent && casoSelecionado !== null;
                card.classList.toggle("card--selecionado", selecionado);
            });
        });
    }

    function desenharDetalhe(caso) {
        el("detalhe-vazio").hidden = true;
        el("detalhe-caso").hidden = false;

        el("d-protocolo").textContent = caso.protocolo;
        el("d-cliente").textContent = caso.cliente;
        el("d-setor").textContent = caso.setor;
        el("d-assunto").textContent = caso.assunto;
        el("d-chegou").textContent = caso.chegouEm;
        el("d-espera").textContent = caso.tempoDeEsperaMinutos + " min";
        el("d-atendente").textContent = caso.atendente || "Ninguém ainda";

        const selo = el("d-status");
        selo.textContent = caso.status;
        selo.className = "selo" + (caso.naFila ? "" : " selo--atendimento");

        const tentativas = el("d-tentativas");
        tentativas.innerHTML = "";
        caso.oQueOBotJaTentou.forEach(function (passo) {
            const li = document.createElement("li");
            li.textContent = passo;
            tentativas.appendChild(li);
        });

        botaoAssumir.disabled = !caso.naFila;
        botaoAssumir.textContent = caso.naFila ? "Assumir caso" : "Assumido por " + caso.atendente;

        desenharConversa(caso.conversa);
        atualizarDestaque();
    }

    function desenharConversa(mensagens) {
        areaConversa.innerHTML = "";
        mensagens.forEach(function (m) {
            const balao = document.createElement("div");
            balao.className = "msg msg--" + m.remetente;
            const autor = document.createElement("span");
            autor.className = "msg__autor";
            autor.textContent = m.autor + " · " + m.hora;
            const texto = document.createElement("span");
            texto.textContent = m.texto;
            balao.append(autor, texto);
            areaConversa.appendChild(balao);
        });
    }

    function fecharConversa() {
        areaConversa.hidden = true;
        botaoConversa.setAttribute("aria-expanded", "false");
        botaoConversa.textContent = "Ver conversa completa";
    }

    botaoConversa.addEventListener("click", function () {
        const abrir = areaConversa.hidden;
        areaConversa.hidden = !abrir;
        botaoConversa.setAttribute("aria-expanded", String(abrir));
        botaoConversa.textContent = abrir ? "Esconder conversa" : "Ver conversa completa";
        if (abrir) areaConversa.scrollTop = areaConversa.scrollHeight;
    });

    // ---------- Assumir ----------

    botaoAssumir.addEventListener("click", async function () {
        if (casoSelecionado === null) return;
        if (!seletorAtendente.value) {
            mostrarAviso("Escolha quem você é no topo da tela antes de assumir.", false);
            return;
        }
        botaoAssumir.disabled = true;
        try {
            const caso = await chamar("/casos/" + casoSelecionado + "/assumir",
                { atendenteId: Number(seletorAtendente.value) });
            desenharDetalhe(caso);
            mostrarAviso("Você assumiu o caso " + caso.protocolo + ". O cliente já foi avisado no chat.", true);
        } catch (erro) {
            // 409: outra pessoa assumiu antes
            mostrarAviso(erro.status === 409
                ? erro.message + " Ele saiu da fila; escolha outro caso."
                : erro.message, false);
        }
        atualizarLista();
    });

    function mostrarAviso(texto, ok) {
        aviso.textContent = texto;
        aviso.className = "aviso" + (ok ? " aviso--ok" : "");
        aviso.hidden = false;
    }

    function esconderAviso() {
        aviso.hidden = true;
    }

    // ---------- Início ----------

    carregarAtendentes().catch(console.error).finally(atualizarLista);
    setInterval(atualizarLista, INTERVALO_MS);
})();
