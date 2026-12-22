# Sales Manager (Recurring Genx)

Aplicação pessoal de gestão comercial e financeira.

## Estrutura

```
.
├── backend/        # Spring Boot 4 (Java 21, Maven)
├── frontend/       # React + TypeScript (Vite)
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

## 3. Backend

```bash
cd backend
./mvnw spring-boot:run
```

Sobe em http://localhost:8080. O esquema do banco é gerenciado pelo Flyway
(`src/main/resources/db/migration`); o Hibernate apenas valida (`ddl-auto=validate`).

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
