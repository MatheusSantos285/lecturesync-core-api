# LectureSync - Core API (Backend Principal)

O **LectureSync Core API** é o orquestrador central e *API Gateway* de domínio do ecossistema LectureSync, uma plataforma acadêmica desenvolvida para transformar transcrições brutas de aulas longas em **Guias de Estudo Estruturados** (Resumos, Tópicos-Chave e Flashcards) utilizando Inteligência Artificial.

Este serviço foi construído utilizando **Arquitetura em Camadas (Layered Architecture)**, focado em alta concorrência, segurança *stateless* e imutabilidade de dados. Ele atua em conjunto com um microsserviço assíncrono em Python (AI Worker) dedicado ao processamento de LLMs.

---

## Tecnologias e Arquitetura

O projeto adota o que há de mais moderno no ecossistema Java corporativo:

*   **Java 21:** Utilização extensiva de **Records** para Data Transfer Objects (DTOs), garantindo imutabilidade nativa e redução de *boilerplate*.
*   **Virtual Threads (Project Loom):** Habilitadas nativamente no Spring Boot 4 para impedir o bloqueio de *OS Threads* do Tomcat durante o tempo de espera (I/O síncrono) da resposta do microsserviço de Inteligência Artificial.
*   **Spring Boot 4.0.x:** Framework base para Injeção de Dependências e autoconfiguração.
*   **Spring Security 7 & JWT:** Autenticação *stateless* via `OncePerRequestFilter` utilizando HMAC-SHA256, com controle de versão de token no banco para revogação rápida de sessão.
*   **Spring Data JPA & Hibernate 7:** ORM mapeado para PostgreSQL.
*   **Tratamento de Exceções RFC 7807:** Uso do `ProblemDetail` do Spring Boot 4 para padronizar contratos de erro (400, 401, 403, 404, 422, 502) entre a API e o Frontend.
*   **Spring `RestClient`:** API fluente de HTTP Client do Spring para chamadas autenticadas ao Worker Python.

## Camada de Persistência (PostgreSQL)

O banco de dados foi modelado visando integridade e performance em nuvem:
*   **Chaves Primárias Universais:** Uso do tipo `UUID` com `gen_random_uuid()` para prevenção de IDOR (Insecure Direct Object Reference).
*   **Textos Extensos (TOAST):** Utilização do tipo `TEXT` para o conteúdo bruto das aulas, permitindo que o PostgreSQL gerencie a compressão nativa via mecanismo TOAST.
*   **Controle Temporal Seguro:** Uso de `TIMESTAMPTZ` (Timestamp with Time Zone) em UTC global.
*   **Metadados Flexíveis:** Uso estratégico de colunas `JSONB` para armazenamento de telemetria da IA sem exigir migrações estruturais (*Schema Migrations*).

---

## Variáveis de Ambiente Necessárias

Para rodar o projeto localmente, configure as seguintes variáveis no seu ambiente ou modifique o `application.yml`:

| Variável | Descrição | Valor Padrão |
| :--- | :--- | :--- |
| `DB_URL` | String de conexão do PostgreSQL | `jdbc:postgresql://localhost:5432/lecturesync_db` |
| `DB_USER` | Usuário do banco | `postgres` |
| `DB_PASSWORD` | Senha do banco | `postgres` |
| `JWT_SECRET` | Chave secreta Base64 (Mínimo 256 bits) para o HMAC | *(Gerada para o ambiente)* |
| `AI_WORKER_URL` | URI do microsserviço Python FastAPI | `http://localhost:8000` |
| `AI_INTERNAL_TOKEN`| Segredo compartilhado para autorização entre microsserviços | `secret-token-from-env` |

---

## Mapeamento de Endpoints (Contracts)

A documentação interativa completa (*Swagger UI*) pode ser acessada em `http://localhost:8080/swagger-ui.html` após subir a aplicação.

### 1. Autenticação (Pública)
*   `POST /api/auth/register` - Cadastra um novo estudante.
*   `POST /api/auth/login` - Valida credenciais e emite o Bearer Token (JWT).

### 2. Transcrições (Protegida)
*   `POST /api/transcricoes` - Ingestão de aula e acionamento síncrono do Worker Python.
*   `GET /api/transcricoes/{id}` - Consulta o status de processamento da IA.

### 3. Guias de Estudo (Protegida)
*   `GET /api/guias?page=0&size=10` - Listagem paginada do histórico do estudante.
*   `GET /api/guias/{id}` - Visualização completa do Resumo Executivo, Tópicos-Chave e Deck de Flashcards.

---

##  Como Executar o Projeto

1. Certifique-se de ter o **Java 21** e o **Maven 4.0+** instalados.
2. Inicie uma instância do PostgreSQL e execute o DDL de criação do banco (`lecturesync_db`).
3. Clone o repositório:
   ```bash
   git clone https://github.com/MatheusSantos285/lecturesync-core-api.git
   cd lecturesync-core-api