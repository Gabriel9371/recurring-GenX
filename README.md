# Sales Manager (Recurring Genx)

Aplicação pessoal de gestão comercial e financeira.

## Estrutura

```
.
├── backend/        # Spring Boot 4 (Java 21, Maven)
├── frontend/       # React + TypeScript (Vite)
├── scripts/        # Backup e restauração do banco
├── compose.yaml    # PostgreSQL
├── .env.example    # Modelo de variáveis de ambiente
└── README.md
```

## Pré-requisitos

- Java 21
- Node.js 20.19+ (ou 22+) e npm
- Docker e Docker Compose

O Maven não precisa estar instalado: use o Maven Wrapper (`./mvnw`).

## 1. Variáveis de ambiente

```bash
cp .env.example .env
# edite o .env e defina uma senha forte em POSTGRES_PASSWORD
```

O `.env` é lido pelo Docker Compose e também pelo backend
(via `spring.config.import`). Variáveis de ambiente do sistema têm precedência.

| Variável            | Uso                                 |
|---------------------|-------------------------------------|
| `POSTGRES_DB`       | Nome do banco                       |
| `POSTGRES_USER`     | Usuário do banco                    |
| `POSTGRES_PASSWORD` | Senha do banco                      |
| `DB_HOST`           | Host do banco usado pelo backend    |
| `DB_PORT`           | Porta do banco (host e backend)     |

## 2. Banco de dados (PostgreSQL)

```bash
docker compose up -d
docker compose ps          # aguarde o status "healthy"
```

Parar: `docker compose down` (os dados permanecem no volume `postgres_data`).
Apagar os dados: `docker compose down -v`.

### Backup

```bash
scripts/backup.sh                                  # salva em backups/ (fora do git)
scripts/restaurar.sh backups/ARQUIVO.dump          # volta para um backup
```

O backup pode rodar com o sistema aberto. Para restaurar, pare o backend antes: a
restauração **substitui todos os dados atuais** (pede confirmação e salva uma cópia deles
primeiro). Guarde cópias da pasta `backups/` fora deste computador; elas contêm dados de clientes.

## 3. Backend

```bash
cd backend
./mvnw spring-boot:run
```

Sobe em http://localhost:8080, escutando apenas em `127.0.0.1`. O esquema do banco é
gerenciado pelo Flyway (`src/main/resources/db/migration`); o Hibernate apenas valida
(`ddl-auto=validate`).

### API REST

- Base: `http://localhost:8080/api/v1` (clientes, categorias, produtos, regras-comissao, negociacoes,
  vendas, comissoes, parcelas-comissao, recebimentos, estornos, contratos, renovacoes).
- Documentação interativa (Swagger UI): http://localhost:8080/swagger-ui.html
- Especificação OpenAPI: http://localhost:8080/v3/api-docs
- Erros em Problem Details (`application/problem+json`), com `codigo` e, em validações, `erros`.
- Listagens paginadas com `pagina` (a partir de 0) e `tamanho` (1 a 100).
- CORS liberado para o frontend em `http://localhost:5173` (`CORS_ORIGENS_PERMITIDAS`).

> **Atenção:** a API ainda **não tem autenticação nem autorização**. Ela escuta só na
> máquina local por padrão (`SERVER_ADDRESS=127.0.0.1`). Não a exponha em rede ou na
> internet antes de definir o modelo de usuários e acesso.

Outros comandos:

```bash
./mvnw compile     # compila
./mvnw test        # testes (requer o Docker; usa um PostgreSQL descartável via Testcontainers)
./mvnw package     # gera o jar em target/
```

## 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

Sobe em http://localhost:5173.

Build de produção: `npm run build`.
