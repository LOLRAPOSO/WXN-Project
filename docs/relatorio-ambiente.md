# Relatório de ambiente — Grupo 13

Atualizado na Semana 16. A versão anterior citava Node.js, React, PostgreSQL e Vercel, que **não são usados** no projeto. Abaixo está o ambiente real.

## Tecnologias

| Camada | Tecnologia | Versão | Por quê |
|---|---|---|---|
| Linguagem | Java | 17 (compila para 17; roda do 17 ao 21+) | Exigência da disciplina (POO) |
| Framework | Spring Boot (`spring-boot-starter-webmvc`) | 4.1.1 | API REST e servidor web que também serve as telas |
| Persistência | Spring Data JPA + banco H2 em memória | o que vem com o Spring Boot | Nada para instalar; os repositórios são interfaces e o banco pode ser trocado depois |
| Build | Maven, pelo Maven Wrapper (`mvnw` / `mvnw.cmd`) | Maven 3.9.9 | Ninguém do grupo precisa instalar o Maven |
| Testes | JUnit 5 (`spring-boot-starter-test`) | o que vem com o Spring Boot | Critérios de aceite das histórias |
| Telas | HTML, CSS e JavaScript puro, em `src/main/resources/static` | — | Servidas pelo próprio Spring; sem etapa de build no front-end |
| Publicação | Docker (imagem `eclipse-temurin:21`) no Render (`render.yaml`) | — | Deploy automático a cada push no `main` |
| Versionamento | Git e GitHub, um pull request por parte, revisado por outro integrante | — | — |

## Por que Java, se a WXN usa Node.js?

A disciplina exige Java. Para a WXN isso não é um problema: o back-end expõe uma **API REST** (`/api/chat` e `/api/casos`) que qualquer front-end, inclusive um em React, ou um ERP pode consumir.

## O que cada integrante precisa ter instalado

- JDK 17 ou mais novo (recomendado: 21, o mesmo do Docker)
- Git
- Uma IDE com suporte a Maven (IntelliJ IDEA, VS Code com o Extension Pack for Java, ou Eclipse)

O passo a passo para rodar está no `README.md`.

## Configuração

Tudo fica em `src/main/resources/application.properties`. Não há segredos no repositório.

| Propriedade | Valor | Observação |
|---|---|---|
| `server.port` | `${PORT:8080}` | 8080 localmente; o Render define `PORT` |
| `spring.datasource.url` | `jdbc:h2:mem:wxn` | banco em memória, apagado ao encerrar |
| `spring.jpa.hibernate.ddl-auto` | `create-drop` | as tabelas são criadas a partir das entidades |

## Próximos passos de ambiente

- Trocar o H2 por um banco persistente (por exemplo, PostgreSQL) quando os dados precisarem sobreviver a um reinício. Como o acesso passa pelos repositórios, os serviços não mudam.
- As variáveis `LLM_*` do `render.yaml` são para a integração com IA planejada no `contextoIA.md`; ainda não são usadas pelo código.
