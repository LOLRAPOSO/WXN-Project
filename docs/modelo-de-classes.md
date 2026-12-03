# Modelo de classes — Grupo 13 — Semana 16

Escopo: as duas histórias da Semana 16, **a triagem (Épico 1) encadeada ao escalonamento (Épico 3)**.
O diagrama (`diagrama-de-classes.mmd`, com o desenho em `.png` e `.svg`) mostra **o que está no código**, e não uma proposta: cada classe do diagrama tem um arquivo `.java` com o mesmo nome, e cada classe do código está no diagrama. Ficam de fora só as classes de infraestrutura, que não são do domínio: `ChatbotApplication`, `ChatbotConfig` e `PaginasConfig` (configuração do Spring), `CasoDtos` (o formato do JSON), `TratadorDeErros` e `NaoEncontradoException`.

---

## 1. As classes, por camada

| Camada | Classes | Papel |
|---|---|---|
| Apresentação (`web`) | `ChatController`, `CasoController` | Recebem e devolvem JSON, sem nenhuma regra de negócio |
| Negócio (`servico`) | `ServicoConversa`, `Chatbot`, `MotorTriagem`, `ServicoEscalonamento`, `FilaDeAtendimento`, `GeradorProtocolo` | Decidem o que o bot responde, criam o protocolo, montam a fila |
| Domínio (`modelo`, `conhecimento`) | `Conversa`, `Mensagem`, `Cliente`, `CasoEscalado`, `Atendente`, `OpcaoMenu` | As entidades, com atributos privados e métodos que decidem |
| Acesso a dados (`repositorio`) | `ConversaRepository`, `CasoEscaladoRepository`, `AtendenteRepository` | Interfaces do Spring Data JPA; o banco é o H2 |

**O Ticket é o `CasoEscalado`.** É o nome que o próprio wireframe usa na fila (“Casos escalados”, p. 12).

---

## 2. Como cada ponto do acompanhamento ficou resolvido

| Ponto do acompanhamento | Onde está no código |
|---|---|
| Classes de entidade em código: Cliente, Atendente, Conversa, Mensagem, Chatbot e Ticket | `modelo/` e `servico/Chatbot.java`; o Ticket é o `CasoEscalado` |
| Acesso a dados e regras da fila | `repositorio/` e `ServicoEscalonamento` (fila por ordem de chegada, posição, assumir) |
| Protocolo no topo do chat | `GeradorProtocolo` (data + sequência de 5 dígitos, como `2026101600042` na p. 2), criado em `ServicoConversa.iniciar()` |
| A palavra “atendente” leva ao escalonamento | `Chatbot.pedeUmaPessoa()`; aceita “atendente” ou “humano”, com ou sem maiúsculas |
| Nomes das opções do wireframe | `MotorTriagem.menuPadrao()`: Suporte técnico, Financeiro, Falar com atendente |
| A escolha cria o caso na fila, com o setor | `Chatbot.encaminhar()` → `FilaDeAtendimento.encaminhar(conversa, setor)` |
| “Você é o 3º da fila” e o aviso do resumo (p. 5) | a posição sai da própria fila (`ServicoEscalonamento.posicaoDe`) |
| `assumir(atendente)` recusa um caso já assumido | `CasoEscalado.assumir()` lança `CasoJaAssumidoException`; a tela mostra a mensagem (HTTP 409) |
| “O que o bot já tentou” | `Conversa.passosDaTriagem`, preenchido pelo `Chatbot` a cada passo |
| “Ver conversa completa” | `Conversa.mensagens`, com cliente, bot e avisos do sistema |
| “Cliente não identificado” no resumo | `Cliente.descricao()`; toda conversa começa com `Cliente.anonimo()` |
| `telefone` e `CPF` como texto | `Cliente.cpf` e `Cliente.telefone` são `String`; o CPF guarda só os dígitos e mantém o zero da frente |
| `BancoDeDados` não é entidade | saiu; o acesso ao banco virou os três repositórios |
| `getSenha()` público | saiu. Sem login nesta semana, o `Atendente` não tem senha; quando tiver, será um hash conferido por um método, sem getter |
| Sem as classes do modo administrador | `Usuário`, `administrador do site` e `Relatorios` saíram (ver a seção 4) |
| O lembrete “SEARCH RESULT” | saiu do diagrama |

---

## 3. Decisões que precisamos saber defender

**O canal é web.** O backlog fala em WhatsApp, mas o wireframe desenha um chat web, e a tela que já existia é web. O `Chatbot` não depende do canal: ele recebe texto e devolve texto. Se o WhatsApp entrar depois, ele vira outro controller que chama o mesmo `ServicoConversa`.

**Uma lista de setores só.** `Setor` tem `SUPORTE_TECNICO`, `FINANCEIRO` e `OUTRO`, e o menu e a fila leem do mesmo enum. “Falar com atendente” não é setor, é uma **ação**: abre a pergunta “Qual é o assunto?”, e o assunto escolhido vira o setor do caso. Por isso o antigo `ATENDIMENTO_HUMANO` saiu do enum.

**Chamado e caso escalado são a mesma classe.** Na p. 4 e na p. 12 eles têm os mesmos campos. Enquanto nenhum campo for exclusivo de um deles, é uma classe só: o `CasoEscalado`.

**O cliente não tem login.** Na p. 2, identificar-se é opcional, e na p. 12 o painel funciona com “Nome não informado”. Por isso `Cliente` não herda de um `Usuário` com senha. Quando o modo administrador entrar, a herança faz sentido entre os funcionários que fazem login (`Atendente`, `Gestor`), e não entre o cliente e o funcionário.

**O protocolo é da conversa, não do caso.** Ele aparece na primeira tela (p. 2), antes de qualquer escalonamento. O `CasoEscalado` usa o protocolo da conversa que o originou.

**O tempo de espera é calculado.** `tempoDeEsperaEmMinutos(agora)` conta a partir de `criadoEm` e para quando o caso é assumido. Se fosse um campo no banco, estaria errado um minuto depois de gravado.

**O setor fica em dois lugares, de propósito.** A `Conversa` guarda o setor escolhido; o `CasoEscalado` guarda uma cópia, congelada no momento em que entrou na fila. Assim a fila não muda se a conversa for reclassificada depois.

**O `Chatbot` fala com a fila por uma interface.** `FilaDeAtendimento` é implementada pelo `ServicoEscalonamento`, que usa o banco. Nos testes do `Chatbot` entra uma fila em memória. Isso é inversão de dependência: o negócio depende do contrato, e não do banco.

**Não há `ItemFaq` nem repositório de FAQ.** A triagem desta entrega é só por menu. A tabela de perguntas da branch `clara` (`AcessoDados`) não era usada pelo bot e saiu; volta como `PerguntaFAQ` quando as dúvidas frequentes (p. 3) entrarem.

**Não há prioridade nem “Salvar status”.** O acompanhamento deixou a prioridade por frustração e o próximo passo para depois. Por isso `StatusCaso` tem só `AGUARDANDO` e `EM_ATENDIMENTO`.

---

## 4. O que saiu do diagrama de 16/11, e quando volta

| Saiu | Por quê | Volta quando |
|---|---|---|
| `Usuário` → `cliente` (herança) | O cliente não faz login | Entre os funcionários, com o modo administrador |
| `administrador do site` | Modo administrador (p. 9 a 13) não é desta semana | Quando houver login de funcionário (`Gestor`) |
| `Relatorios` | Painel de métricas (p. 10 e 11) | Épico 4. E aí como consulta sobre `Conversa` e `CasoEscalado`, não como entidade |
| `BancoDeDados` | Não é um conceito do negócio | Não volta: virou os repositórios |
| `avaliarSegurancaPergunta()` | Segurança (p. 7 e 13) é o Épico 5 | Épico 5 (LGPD), como uma classe `Ocorrencia` |
