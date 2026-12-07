# Chatbot de Atendimento WXN — Grupo 13

Chatbot web de atendimento ao cliente da WXN, feito em Java com Spring Boot.

Nesta entrega (Semana 16) o sistema tem **duas histórias funcionando de ponta a ponta, no mesmo ambiente**:

1. **Triagem (Épico 1).** O cliente abre o chat, recebe um protocolo e escolhe no menu: *Suporte técnico*, *Financeiro* ou *Falar com atendente*. Ele também pode digitar **atendente** a qualquer momento. A conversa fica gravada no banco.
2. **Escalonamento (Épico 3).** Quando o cliente pede uma pessoa, o caso entra na fila do setor e o cliente recebe a posição (“Você é o 2º da fila”). O atendente abre a tela **Casos escalados** e vê a fila, o resumo do caso, *o que o bot já tentou* e a conversa completa. Depois clica em **Assumir caso**, e o cliente é avisado no chat.

O desenho das telas está no `Nia.pdf` (p. 2, p. 5 e p. 12).

---

## Como rodar do zero

### 1. Pré-requisitos

| Ferramenta | Versão | Como conferir |
|---|---|---|
| JDK (Java) | 17 ou mais novo (recomendado: 21) | `java -version` |
| Git | qualquer versão recente | `git --version` |

**Não precisa instalar o Maven nem um banco de dados.** O projeto usa o Maven Wrapper (`mvnw`), que baixa o Maven sozinho na primeira vez, e o banco H2 em memória.

> Se `java -version` não funcionar, instale o JDK 21 ([Eclipse Temurin](https://adoptium.net)) e confira se a variável `JAVA_HOME` aponta para a pasta onde ele foi instalado.

### 2. Baixar o projeto

```bash
git clone https://github.com/LOLRAPOSO/WXN-Project.git
cd WXN-Project
```

### 3. Rodar

**Linux / macOS**
```bash
chmod +x mvnw        # só na primeira vez
./mvnw spring-boot:run
```

**Windows (Prompt de Comando ou PowerShell)**
```bat
mvnw.cmd spring-boot:run
```

A primeira execução demora alguns minutos, porque baixa o Maven e as dependências. O sistema está no ar quando aparece `Started ChatbotApplication` no terminal.

### 4. Abrir as duas telas

| Tela | Endereço | Quem usa |
|---|---|---|
| Chat do cliente | http://localhost:8080 | o cliente |
| Casos escalados | http://localhost:8080/casos-escalados | o atendente |

### 5. Roteiro para ver as duas histórias juntas

1. Abra o **chat** e confira o protocolo no topo.
2. Digite `atendente` e escolha **2 – Financeiro**. O bot responde com a sua posição na fila.
3. Em outra aba, abra **Casos escalados**. O caso aparece na fila com o protocolo, o setor e o tempo de espera.
4. Clique no caso. Confira o resumo, **O que o bot já tentou** e **Ver conversa completa**.
5. Escolha quem você é no topo (por exemplo, *Ana Souza*) e clique em **Assumir caso**.
6. Volte ao chat: em até 5 segundos aparece “Ana Souza assumiu o seu atendimento”.
7. Para ver a recusa, abra uma segunda aba de Casos escalados como *Bruno Lima* e tente assumir o mesmo caso.

Os atendentes de exemplo (Ana Souza, Bruno Lima e Carla Mendes) são criados quando o sistema sobe. O banco é em memória, então tudo some quando a aplicação é encerrada.

### 6. Rodar os testes

```bash
./mvnw test          # Linux / macOS
mvnw.cmd test        # Windows
```

Os testes conferem os critérios de aceite das duas histórias:

| Arquivo | O que testa |
|---|---|
| `modelo/ClienteTest`, `ConversaTest`, `CasoEscaladoTest` | as regras das entidades (CPF como texto, transições da conversa, assumir recusa caso já assumido, tempo de espera calculado) |
| `servico/ChatbotTest` | a triagem e o pedido de atendente, com uma fila em memória (sem Spring) |
| `servico/MotorTriagemTest`, `GeradorProtocoloTest` | o menu e o formato do protocolo |
| `JornadaCompletaTest` | **as duas histórias juntas**, com o Spring e o banco H2 de verdade |

---

## Como o código está organizado

```
src/main/java/br/com/wxn/chatbot
├── web/           ChatController, CasoController: só recebem e devolvem JSON
├── servico/       camada de negócio: ServicoConversa, Chatbot, MotorTriagem,
│                  ServicoEscalonamento (a fila), GeradorProtocolo
├── modelo/        entidades: Conversa, Mensagem, Cliente, CasoEscalado, Atendente
├── conhecimento/  OpcaoMenu (a árvore do menu de triagem)
├── repositorio/   acesso a dados (Spring Data JPA)
├── enums/         Setor, StatusConversa, StatusCaso, Remetente
├── excecao/       CasoJaAssumidoException, NaoEncontradoException
└── config/        liga as classes no Spring e cria os atendentes de exemplo
src/main/resources
├── application.properties     porta e banco H2
└── static/                    index.html (chat) e casos-escalados.html (fila)
docs/
├── diagrama-de-classes.mmd/.png   o modelo de classes, igual ao código
├── modelo-de-classes.md           as decisões do modelo
└── relatorio-ambiente.md          as tecnologias usadas de fato
```

As camadas seguem uma regra só: **a tela chama o controller, o controller chama o serviço, e o serviço usa as entidades e os repositórios.** O `Chatbot` não conhece o banco: ele recebe a `Conversa` e fala com a fila pela interface `FilaDeAtendimento`, e por isso pode ser testado sem subir o Spring.

### A API

| Método | Endereço | Para quê |
|---|---|---|
| POST | `/api/chat/inicio` | abre uma conversa e devolve o protocolo e o menu |
| POST | `/api/chat/mensagem` | `{"protocolo": "...", "texto": "2"}`: o que o cliente digitou |
| GET | `/api/chat/menu?protocolo=...` | mostra o menu de novo |
| GET | `/api/chat/situacao?protocolo=...` | posição na fila ou quem assumiu |
| GET | `/api/casos` | a fila e os casos em atendimento |
| GET | `/api/casos/{id}` | o resumo, o que o bot já tentou e a conversa |
| POST | `/api/casos/{id}/assumir` | `{"atendenteId": 1}`: responde 409 se outra pessoa já assumiu |
| GET | `/api/atendentes` | os atendentes cadastrados |

---

## Publicar com Docker (Render)

O `Dockerfile` compila o projeto e gera uma imagem pronta. O `render.yaml` publica no Render a cada push no `main`; a porta vem da variável `PORT`.

```bash
docker build -t wxn-chatbot .
docker run -p 8080:8080 wxn-chatbot
```

---

## Problemas comuns

| Problema | Solução |
|---|---|
| `java: command not found` | Instale o JDK 21 e configure o `JAVA_HOME`. |
| `permission denied: ./mvnw` | Rode `chmod +x mvnw`. |
| `Port 8080 was already in use` | Feche o programa que usa a porta ou rode com outra: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`. |
| Erro ao baixar dependências | Confira a internet e rode o comando de novo. |

---

## O que fica para depois

O wireframe desenha mais do que duas histórias. Ficaram fora desta entrega, de propósito: as dúvidas frequentes (p. 3), a consulta de status (p. 4), a avaliação (p. 6), a segurança (p. 7), a versão acessível (p. 8) e o modo administrador com login, métricas e ocorrências (p. 9 a 11 e 13). Na tela Casos escalados também ficaram para depois a busca por protocolo, o “Salvar status” com o próximo passo e a prioridade por frustração detectada.

## Equipe

- Eduardo Boxwell Simões
- Gustavo Rezende de Lima
- Juan Riquelme Xavier de Souza
- Leticia Soares do Nascimento de Camello Barros
- Maria Clara Pontes Ramalho
- Matheus Lima Ramalho
- Renato Augusto Soares da Silva
- Victor Carraly Henrique de Lima Menezes
