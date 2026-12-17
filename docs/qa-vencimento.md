# QA de vencimento das obrigações

Base estável: `f4a6a24`. Implementação desenvolvida na branch `feat/vencimento-obrigacoes`, em conjunto com a branch de mesmo nome do frontend.

## Ambiente e preservação de dados

A conferência local de 17/12/2026 utiliza o projeto Compose `player-qa`, com volumes próprios de MySQL e anexos. Um override local substitui o nome fixo do contêiner da API por `player-qa-api` e publica API/frontend nas portas 18080/18081. O Compose original não foi alterado. O `.env` de QA e os arquivos temporários ficam em `target/qa/`, ignorado pelo Git.

Foram cadastrados pela API do produto apenas dados fictícios: Farmácia Vida Nova, Drogaria Central, Distribuidora FarmaSul e pessoas de demonstração. O administrador liberou ao gestor somente a primeira empresa e associou a conta do responsável ao cadastro correspondente. As credenciais ficam exclusivamente no `.env` local de QA e não integram este relatório.

Antes da mudança, foi validado o fluxo de Pendente até Concluída, o isolamento entre empresas/pessoas e o upload/download de dois documentos pequenos, com SHA-256 idêntico ao original. A interface do gestor e do responsável foi conferida no navegador e registrada em capturas locais.

## Contrato validado

| Operação | Regra |
| --- | --- |
| POST | Exige `dataVencimento`, aceita data passada, atual ou futura e inicia Pendente. |
| PUT | Data válida substitui o vencimento. Campo ausente ou nulo preserva o valor anterior. |
| Legado | V10 mantém `NULL`; a edição pode preservar a ausência ou informar uma data conhecida. |
| GET e resposta de status | Devolvem data ISO de calendário ou `null`. |
| PATCH de status | Mantém apenas o contrato de status, sem modificar o prazo. |
| Concluída | O status é definitivo; a edição dos demais dados, inclusive prazo, continua permitida. |

O formato aceito é `yyyy-MM-dd`, com anos de 1000 a 9999, correspondentes ao intervalo adotado para o MySQL DATE. Datas inexistentes, espaços, hora/fuso, formatos alternativos e coerções de número/array são recusados. O desserializador é específico do campo e não muda a configuração JSON das outras rotas.

## Evidências e casos executados

| Caso | Resultado |
| --- | --- |
| MIG-01 — banco vazio | A suíte iniciou a aplicação sobre schema exclusivo no MySQL 8.4, aplicou V1–V10 e validou o esquema com Hibernate. |
| MIG-02 — atualização V9 → V10 | API atualizada sobre o banco descartável com obrigação concluída e dois anexos. IDs, empresa, responsável, título, status e conteúdo dos arquivos foram preservados. O prazo anterior permaneceu nulo. |
| API-01 — data ausente/nula, inválida ou coerção | HTTP 400 sem criação de registro. Cobertura de dia inexistente, ano não bissexto, mês inválido, formato alternativo, hora, espaços, string vazia, número, array, objeto e booleano. |
| API-02 — prazo passado, atual, futuro e dia bissexto | Criação em Pendente; data idêntica no POST, GET, lista e respostas das transições de status. |
| API-03 — edição e omissão/nulidade | Nova data persistida; PUT sem campo ou com `null` mantém o vencimento salvo. |
| API-04 — registro legado | Registro criado diretamente sem prazo no banco de testes; consulta, edição sem prazo e inclusão posterior de data aprovadas. |
| REG-01 — transições | Saltos, retrocessos e reabertura são rejeitados. O prazo não é alterado pela mudança de status. |
| REG-02 — inativos e histórico | Testes existentes de bloqueio de novas atribuições e preservação de referências inativas mantidos. |
| ACL-01 — perfis e escopo | Gestor fora da empresa recebe 404; responsável fora da atribuição recebe 404 e na mudança de status recebe 403. |
| ANX-01 — arquivos | Dois downloads da obrigação antiga permaneceram idênticos após a atualização V9 → V10. |

`./mvnw -B verify` passou com **59 testes**, sem falhas ou erros, em um schema de testes separado do banco da demonstração. A suíte inclui os testes anteriores de acesso e anexos, com seus fixtures atualizados para declarar o prazo.

As evidências do ensaio local ficam em `target/qa/`: logs, respostas sem credenciais, capturas e comparação de arquivos. São artefatos locais, sem inclusão de senhas ou tokens no Git.

## Como repetir

1. Prepare uma instalação descartável com as variáveis do `.env.example`, nomes de contêiner/portas sem colisão e volumes próprios.
2. Para ensaiar a atualização, inicie primeiro o par estável de backend/frontend, cadastre a obrigação e envie os arquivos pelo produto.
3. Atualize a API para esta branch usando o mesmo banco e volume de anexos. Aguarde saúde `UP` e confira V10 no `flyway_schema_history`.
4. Compare os dados da obrigação e o SHA-256 dos downloads com o estado anterior; o prazo deve permanecer nulo até ser informado explicitamente.
5. Execute os testes com `DB_URL`, `DB_USER` e `DB_PASSWORD` apontando para outro schema de testes. No Windows com Java 21, use `.\mvnw.cmd -B verify`.
6. Confira o pipeline do commit exato da branch no PR. O workflow usa MySQL próprio em cada execução.

Não há reversão automática de DDL. A versão estável anterior é uma referência de código; retornar a ela não desfaz V10. O frontend desta entrega deve acompanhar o backend porque a criação passou a exigir vencimento.
