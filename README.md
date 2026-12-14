# Sistema de Gerenciamento de Obrigações — Backend

API do desafio técnico da Grupo Player para gerenciar obrigações de empresas clientes de um escritório de contabilidade.

## Execução local

Com o Docker em execução, use os comandos abaixo na raiz do repositório.

```shell
docker compose up --build -d
docker compose logs -f backend
```

Quando o log indicar que a aplicação iniciou, abra [o endpoint de saúde](http://localhost:8080/actuator/health). O estado esperado é `UP`.

O Compose inicia o MySQL, espera o banco aceitar conexões e inicia o Spring Boot. O Flyway aplica as migrations durante a inicialização. O volume `mysql-data` mantém os dados entre execuções.

## Tecnologias e configuração

- Java 21, Spring Boot 4.2 e Maven.
- Spring Data JPA, MySQL 8.4 e Flyway.
- Docker e Docker Compose.

As senhas padrão do Compose são para uso local. Para personalizá-las na primeira inicialização, defina `DB_PASSWORD` e `DB_ROOT_PASSWORD` em um arquivo `.env` na raiz. Defina `APP_PORT` no mesmo arquivo para alterar a porta da API.

## Estrutura e decisões

- `src/main/java` contém a aplicação Spring Boot.
- `src/main/resources/db/migration` contém as migrations SQL. O Hibernate valida o esquema e o Flyway controla suas alterações.
- `compose.yml` configura a API e o MySQL. O banco fica na rede interna do Compose e a API fica acessível pela interface local.

## Próxima entrega

Implementar o cadastro, a consulta, a edição e a inativação de empresas na API REST.
