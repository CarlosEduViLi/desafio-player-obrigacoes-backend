# Gerenciamento de Obrigações — Backend

API REST em Java 21 e Spring Boot, com Maven Wrapper, MySQL e Flyway. As migrations em `src/main/resources/db/migration/` são executadas na inicialização. O Hibernate valida o esquema, e o Docker Compose aguarda o MySQL responder antes de iniciar a API.

## Executar localmente

Com o Docker em execução, rode os comandos abaixo no PowerShell a partir da pasta do backend.

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose logs -f api
```

Quando a API iniciar, consulte a [rota de saúde](http://localhost:8080/actuator/health). A resposta esperada é HTTP 200 com `status` igual a `UP`. Se a porta 8080 estiver ocupada, ajuste `API_PORT` no `.env` e abra a nova porta.

O `.env.example` contém valores para desenvolvimento. O volume `mysql_data` guarda os dados entre execuções. Para parar os serviços, use `docker compose down`.

## Desenvolvimento

- `src/main/java/` contém a aplicação Spring Boot.
- `src/main/resources/db/migration/` contém as migrations versionadas.
- `src/test/java/` contém os testes. O teste atual usa um banco MySQL configurado pelas variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD`.
- `compose.yaml` orquestra a API e o banco.
- `.github/workflows/ci.yml` executa `./mvnw -B verify` em Java 21 com um MySQL exclusivo para a execução do pipeline.

O andamento do desafio está no [Trello](https://trello.com/b/PpxMh07G/gerenciamento-de-obrigacoes-desafio-tecnico).
