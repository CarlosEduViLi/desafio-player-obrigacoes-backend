# Gerenciamento de Obrigações — Backend

API REST do desafio técnico do Grupo Player, em Java 21 e Spring Boot, com Maven Wrapper, MySQL e Flyway. As migrations em `src/main/resources/db/migration/` são executadas na inicialização. O Hibernate valida o esquema, e o Docker Compose aguarda o MySQL responder antes de iniciar a API.

## Tecnologias e entrega

- Java 21, Spring Boot 4.2, Spring Web MVC, Spring Security e Bean Validation.
- Spring Data JPA e JDBC, MySQL 8.4 e Flyway para evolução do banco.
- Maven Wrapper, JUnit, MockMvc e Spring Security Test.
- Docker, Docker Compose e GitHub Actions.

A interface fica no [repositório Flutter Web](https://github.com/CarlosEduViLi/desafio-player-obrigacoes-frontend). O [README do frontend](https://github.com/CarlosEduViLi/desafio-player-obrigacoes-frontend#executar-com-docker) explica como clonar os dois projetos lado a lado e iniciar a aplicação completa. O planejamento está no [Trello público](https://trello.com/b/PpxMh07G/gerenciamento-de-obrigacoes-desafio-tecnico).

## Executar localmente

Com o Docker em execução, abra o PowerShell na pasta do backend e crie o `.env` caso ele ainda não exista.

```powershell
if (-not (Test-Path -LiteralPath '.env')) {
    Copy-Item -LiteralPath '.env.example' -Destination '.env'
}
```

Na primeira configuração, preencha `MYSQL_PASSWORD` e `MYSQL_ROOT_PASSWORD` no `.env`. O Compose repassa `MYSQL_PASSWORD` para a API e o MySQL. A variável `MYSQL_ROOT_PASSWORD` fica com o MySQL. Configure também `APP_ADMIN_LOGIN` e `APP_ADMIN_SENHA` para criar o administrador inicial. Use uma senha de pelo menos 12 caracteres e até 72 bytes em UTF-8. A inicialização cria a conta quando o login está ausente e mantém a senha da conta quando ela já existe.

```powershell
docker compose up --build -d
docker compose logs -f api
```

Quando a API iniciar, consulte a [rota de saúde](http://localhost:8080/actuator/health). A resposta esperada é HTTP 200 com `status` igual a `UP`. Se a porta 8080 estiver ocupada, ajuste `API_PORT` no `.env` e abra a nova porta.

O `.env` fica fora do Git. O volume `mysql_data` guarda os registros, e `anexos_data` guarda os arquivos. Para parar os serviços preservando os volumes, use `docker compose down`.

## Entrar e liberar empresas

O administrador controla todas as empresas, responsáveis, obrigações e contas. Somente ele cria empresas e altera as empresas liberadas para cada gestor. Gestores podem gerenciar várias empresas autorizadas, editar seus cadastros, criar e editar responsáveis, atribuir e editar obrigações e avançar seus status. O responsável (perfil técnico `FUNCIONARIO`) consulta somente as obrigações atribuídas ao seu cadastro nas empresas liberadas e envia ou baixa arquivos. Ele não cria, edita ou conclui obrigações.

O cadastro de responsável pertence a uma ou mais empresas e pode ter uma conta de acesso associada. Uma conta de responsável sem essa associação não acessa dados das empresas. O gestor só altera cadastros cujas empresas estejam todas dentro do seu escopo; cadastros compartilhados com empresas externas exigem o administrador.

| Operação | Administrador | Gestor de empresa | Responsável |
| --- | --- | --- | --- |
| Criar empresas | Sim | Não | Não |
| Consultar empresas | Todas | Vinculadas à conta | Liberadas para sua conta e cadastro |
| Editar empresas | Todas | Vinculadas à conta | Não |
| Criar e editar responsáveis | Sim | Dentro das empresas autorizadas | Não |
| Consultar obrigações | Todas | Das empresas autorizadas | Somente as atribuídas a ele nas empresas liberadas |
| Criar, editar e avançar status de obrigações | Sim | Das empresas autorizadas | Não |
| Enviar e baixar anexos | Sim | Das obrigações autorizadas | Das suas obrigações autorizadas |
| Gerenciar contas, convites e vínculos de gestores | Sim | Não | Não |

Senhas e nomes de empresas, responsáveis e arquivos anexados rejeitam emojis nas operações de cadastro e edição. Títulos e descrições das obrigações aceitam emojis. A validação é aplicada nos serviços do backend, inclusive para chamadas diretas à API. A identificação usa as [propriedades Unicode disponíveis no Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Character.html#isExtendedPictographic(int)).

As rotas de negócio usam uma sessão. No PowerShell, obtenha o token CSRF, entre com as credenciais do `.env` e atualize o token após a autenticação.

```powershell
$api = 'http://localhost:8080/api'
$csrf = Invoke-RestMethod "$api/sessao/csrf" -SessionVariable sessao
$cabecalhos = @{}
$cabecalhos[$csrf.headerName] = $csrf.token
$login = Read-Host 'Login'
$senha = Read-Host -Prompt 'Senha' -AsSecureString
try {
    Invoke-RestMethod -Uri "$api/sessao/login" -Method Post -WebSession $sessao `
        -Headers $cabecalhos -ContentType 'application/x-www-form-urlencoded' `
        -Body @{ username = $login; password = [System.Net.NetworkCredential]::new('', $senha).Password }
} finally {
    $senha.Dispose()
    Remove-Variable senha
}
$csrf = Invoke-RestMethod "$api/sessao/csrf" -WebSession $sessao
$cabecalhos[$csrf.headerName] = $csrf.token
Invoke-RestMethod "$api/sessao" -WebSession $sessao

function Invoke-Api($metodo, $rota, $dados) {
    $opcoes = @{ Method = $metodo; Uri = "$api$rota"; WebSession = $sessao; Headers = $cabecalhos }
    if ($null -ne $dados) {
        $opcoes.ContentType = 'application/json'
        $opcoes.Body = $dados | ConvertTo-Json -Depth 5
    }
    Invoke-RestMethod @opcoes
}
```

Execute os exemplos abaixo no mesmo terminal para reutilizar a sessão. O administrador usa `GET /api/acessos/funcionarios` para listar contas, `POST /api/acessos/funcionarios` para criar uma conta com `login`, `senha` e `empresaIds`, e `PUT /api/acessos/funcionarios/{id}/empresas` para substituir as empresas liberadas.

```powershell
$empresaId = [long](Read-Host 'ID da empresa a liberar')
$senhaFuncionario = Read-Host -Prompt 'Senha do funcionário' -AsSecureString
try {
    $funcionario = Invoke-Api Post '/acessos/funcionarios' @{
        login = 'funcionario.exemplo'
        senha = [System.Net.NetworkCredential]::new('', $senhaFuncionario).Password
        empresaIds = @($empresaId)
    }
} finally {
    $senhaFuncionario.Dispose()
    Remove-Variable senhaFuncionario
}
```

Depois de criar uma conta de funcionário pelo endpoint legado, associe-a ao cadastro de responsável com `PUT /api/acessos/contas/{id}/responsavel`.

Uma consulta sem sessão retorna `401`. A tentativa de um funcionário entrar em uma rota administrativa retorna `403`. A consulta ou a alteração de uma obrigação de outra empresa retorna `404`, inclusive pela URL direta. Enviar `empresaIds: []` revoga todas as liberações do funcionário, inclusive para sessões abertas. Para encerrar a própria sessão, use `Invoke-Api Post '/sessao/sair'`.

## Cadastro e convites

Na tela de login do Flutter, **Criar conta** oferece os perfis Responsável e Gestor de empresa. A conta pode entrar assim que é criada e recebe os vínculos por convite ou pelo painel **Contas e acessos**. A configuração inicial do backend continua responsável pela conta de administrador.

- `POST /api/sessao/cadastro` cria a conta com `login`, `senha` e `perfil` (`FUNCIONARIO` ou `GESTOR_EMPRESA`).
- `POST /api/acessos/convites` é uma operação administrativa. Recebe `empresaId` e `perfil` e devolve o código para uso único em até 48 horas. A empresa precisa estar ativa.
- `POST /api/sessao/convite` recebe `codigo` e vincula a empresa do convite à conta autenticada de perfil compatível.
- Em `/api/acessos/contas`, o administrador lista ou cria contas. O recurso `/{id}/situacao` recebe por PUT o campo `ativa` e invalida sessões anteriores quando a situação muda. O recurso `/{id}/empresas` recebe por PUT a lista `empresaIds`, inclusive vazia para revogar todos os vínculos. Gestores podem ter várias empresas.
- As operações de escrita exigem CSRF. O backend verifica os vínculos em cada consulta e operação da empresa, mesmo durante uma sessão aberta.

`PUT /api/acessos/contas/{id}/responsavel`, exclusivo do administrador, recebe `responsavelId` para associar uma conta existente ao cadastro correspondente. `null` remove a associação. A operação invalida sessões anteriores e inicia os acessos com as empresas do responsável. Ajustes posteriores em `/{id}/empresas` podem restringir esse acesso. Convites e liberações de empresa sozinhos não identificam o responsável: a associação explícita continua necessária.

A migration V9 cria `usuarios_empresas` e a associação única `contas_acesso.usuario_id`. Os vínculos dos responsáveis existentes são recuperados das obrigações, preservando o histórico. Contas existentes não são associadas automaticamente por nome ou login. O administrador deve confirmar o cadastro correspondente em **Contas e acessos → Vincular responsável**. Ao remover empresas de um responsável, seus acessos correspondentes são removidos; novas empresas ativas liberadas ao responsável também são liberadas à sua conta.

A migration V8 preserva contas e vínculos existentes e converte as solicitações anteriores em contas que já podem entrar, com acesso inicial sem empresa vinculada.

## Testar empresas

| Método | Rota | Comportamento |
| --- | --- | --- |
| `GET` | `/api/empresas` | Lista empresas ativas e inativas. |
| `GET` | `/api/empresas/{id}` | Consulta uma empresa pelo ID. |
| `POST` | `/api/empresas` | Cadastra uma empresa. O padrão é `INATIVO` quando a situação é omitida. |
| `PUT` | `/api/empresas/{id}` | Atualiza o nome e a situação. Envie os dois campos na requisição. |

No PowerShell, você pode cadastrar uma empresa de exemplo, ativá-la e voltar à situação `INATIVO` com o mesmo ID.

```powershell
$empresa = Invoke-Api Post '/empresas' @{ nome = 'Empresa de exemplo' }
$empresaRota = "/empresas/$($empresa.id)"

Invoke-Api Put $empresaRota @{ nome = 'Empresa de exemplo'; situacao = 'ATIVO' }
Invoke-Api Put $empresaRota @{ nome = 'Empresa de exemplo'; situacao = 'INATIVO' }
Invoke-Api Get $empresaRota
```

A criação retorna HTTP `201`. Entradas inválidas retornam `400` e uma consulta por ID inexistente retorna `404`.

## Testar usuários responsáveis

Use `GET /api/usuarios` para listar, `GET /api/usuarios/{id}` para consultar, `POST /api/usuarios` para cadastrar e `PUT /api/usuarios/{id}` para editar. O cadastro recebe `nome`, `situacao` e `empresaIds` (lista de empresas). A situação padrão é `INATIVO`. Para editar, envie `nome`, `situacao` e `empresaIds`. Gestores precisam selecionar ao menos uma empresa autorizada. Informe também `login` e `senha` para criar a conta de responsável na mesma transação, tanto na criação quanto na edição de um cadastro sem acesso. Registros inativos continuam disponíveis nas duas consultas.

```powershell
$empresaResponsavel = Invoke-Api Post '/empresas' @{ nome = 'Empresa do responsável'; situacao = 'ATIVO' }
$usuario = Invoke-Api Post '/usuarios' @{ nome = 'Responsável de exemplo'; situacao = 'ATIVO'; empresaIds = @($empresaResponsavel.id) }
$usuarioRota = "/usuarios/$($usuario.id)"

Invoke-Api Put $usuarioRota @{ nome = 'Responsável de exemplo'; situacao = 'INATIVO' }
Invoke-Api Get $usuarioRota
```

## Testar obrigações

| Método | Rota | Comportamento |
| --- | --- | --- |
| `GET` | `/api/obrigacoes` | Lista as obrigações e os IDs da empresa e do responsável. |
| `GET` | `/api/obrigacoes/{id}` | Consulta uma obrigação pelo ID. |
| `POST` | `/api/obrigacoes` | Cadastra com status `PENDENTE`. Requer empresa e responsável ativos e data de vencimento. |
| `PUT` | `/api/obrigacoes/{id}` | Edita título, descrição, vínculos e vencimento. Valida os vínculos que forem trocados. |
| `PATCH` | `/api/obrigacoes/{id}/status` | Recebe o novo status e avança uma etapa no fluxo permitido. |

Envie `titulo`, `empresaId` e `responsavelId` no cadastro e na edição. O campo `descricao` é opcional. No cadastro, `dataVencimento` é obrigatório. O responsável deve estar ativo e vinculado à empresa escolhida. O exemplo abaixo cria uma empresa, um responsável e uma obrigação para demonstração.

```powershell
$empresa = Invoke-Api Post '/empresas' @{ nome = 'Empresa de demonstração'; situacao = 'ATIVO' }
$responsavel = Invoke-Api Post '/usuarios' @{ nome = 'Responsável de demonstração'; situacao = 'ATIVO'; empresaIds = @($empresa.id) }
$obrigacao = Invoke-Api Post '/obrigacoes' @{
    titulo = 'Entregar relatório mensal'
    empresaId = $empresa.id
    responsavelId = $responsavel.id
    dataVencimento = '2026-12-20'
}
$statusRota = "/obrigacoes/$($obrigacao.id)/status"

Invoke-Api Patch $statusRota @{ status = 'EM_ANDAMENTO' }
Invoke-Api Patch $statusRota @{ status = 'CONCLUIDA' }
```

O fluxo permitido é `PENDENTE → EM_ANDAMENTO → CONCLUIDA`. Uma transição fora dessa ordem ou uma tentativa de usar um cadastro inativo em um novo vínculo retorna HTTP `409`. A inativação de uma empresa ou de um usuário mantém os vínculos existentes. As chaves estrangeiras protegem esses vínculos contra exclusões no banco.

### Data de vencimento e registros anteriores

- `dataVencimento` é uma data de calendário no formato `yyyy-MM-dd`, sem hora ou fuso. São aceitas datas passadas, de hoje e futuras, entre os anos 1000 e 9999, compatíveis com o campo `DATE` do MySQL.
- No POST, campo ausente ou `null` retorna `400` com a mensagem “Informe a data de vencimento.” Formatos diferentes, dias inexistentes, números e arrays também retornam `400`; a leitura estrita é aplicada somente a esse campo.
- No PUT, uma data válida substitui a anterior. Campo ausente ou `null` preserva o vencimento existente. A edição de outros dados de uma obrigação antiga sem prazo continua permitida e pode acrescentar uma data quando ela for conhecida. Esta versão não oferece remoção de vencimento.
- A leitura devolve a data como texto ou `null`. O PATCH de status recebe somente `status` e preserva a data.
- A V10 adiciona `obrigacoes.data_vencimento DATE NULL` sem preencher o histórico. As migrations anteriores permanecem intactas. Código anterior não deve ser tratado como rollback da migration.
- Uma obrigação concluída continua permitindo edição de dados, inclusive da data. Seu status permanece definitivo. “Vencida” é um indicador apresentado pela interface e não constitui um novo status de negócio.

As versões de backend e frontend com vencimento devem ser entregues em conjunto: a criação na API passa a exigir a data. O cliente atualizado mantém leitura compatível com respostas antigas sem a chave de vencimento.

A validação está descrita em [QA de vencimento](docs/qa-vencimento.md), incluindo banco novo, atualização de V9 para V10 com documentos existentes e restrições de acesso.

## Testar anexos

| Método | Rota | Comportamento |
| --- | --- | --- |
| `POST` | `/api/obrigacoes/{id}/anexos` | Envia um arquivo multipart no campo `arquivo` e devolve os metadados com HTTP `201`. |
| `GET` | `/api/obrigacoes/{id}/anexos` | Lista os arquivos vinculados à obrigação. |
| `GET` | `/api/obrigacoes/{id}/anexos/{anexoId}` | Baixa o arquivo com o nome original. |

No PowerShell 7, use a sessão já autenticada e indique um arquivo local que exista. O exemplo usa a obrigação criada na seção anterior.

```powershell
$rotaAnexos = "/obrigacoes/$($obrigacao.id)/anexos"
$arquivo = Get-Item -LiteralPath 'C:\caminho\para\documento.pdf'
$anexo = Invoke-RestMethod "$api$rotaAnexos" -Method Post -WebSession $sessao `
    -Headers $cabecalhos -Form @{ arquivo = $arquivo }
Invoke-Api Get $rotaAnexos

Invoke-WebRequest "$api$rotaAnexos/$($anexo.id)" -WebSession $sessao -OutFile '.\documento-baixado.pdf'
```

As três operações verificam a permissão sobre a empresa da obrigação e, para responsáveis, a atribuição à própria pessoa. Uma tentativa de baixar um arquivo pela rota de outra obrigação retorna `404`. Arquivos vazios retornam `400` e envios acima do limite retornam `413`. Os limites padrão são 10 MB por arquivo e 11 MB por requisição, ajustáveis em `ANEXOS_TAMANHO_MAXIMO` e `ANEXOS_REQUISICAO_MAXIMA` no `.env`.

O MySQL armazena nome original, tipo informado, tamanho e data de envio. O arquivo fica no volume com uma chave gerada pela API, e o download envia o conteúdo como anexo.

## Desenvolvimento

- `src/main/java/` contém a aplicação Spring Boot.
- `src/main/java/br/com/desafioplayer/obrigacoes/acesso/` configura sessão, senhas e autorização por empresa.
- `src/main/resources/db/migration/` contém as migrations versionadas.
- `src/test/java/` contém os testes de migrations e das APIs de empresas, usuários, obrigações e anexos. Execute os testes contra um MySQL de teste separado dos dados de demonstração. Configure `DB_URL`, `DB_USER` e `DB_PASSWORD` para esse banco.
- `compose.yaml` orquestra a API e o banco.
- `.github/workflows/ci.yml` executa `./mvnw -B verify` em Java 21 com um MySQL exclusivo para a execução do pipeline.

Com Java 21 disponível e as variáveis apontando para um banco exclusivo de testes, execute no PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/obrigacoes_test'
$env:DB_USER = Read-Host 'Usuário do banco de testes'
$senhaTeste = Read-Host 'Senha do banco de testes' -AsSecureString
try {
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $senhaTeste).Password
    .\mvnw.cmd -B verify
} finally {
    $senhaTeste.Dispose()
    Remove-Item Env:DB_PASSWORD
}
```

Crie o banco de testes e conceda acesso ao usuário antes do comando. Se o MySQL estiver em contêiner sem porta publicada, execute o Maven na mesma rede Docker e use o nome do serviço como host. O CI já configura seu próprio MySQL para esse fluxo.

Os 59 testes atuais cobrem cadastros, transições de status, inativos, histórico, anexos, sessão, CSRF, revogação de acesso, responsáveis por empresa e permissões de cada perfil. Há cobertura para URLs de outras empresas, obrigações atribuídas a outra pessoa e contas sem responsável associado. Os testes de vencimento incluem ausência e nulidade no cadastro/edição, datas inválidas e coerções, registros legados, persistência e preservação da data nas transições de status.

## Decisões arquiteturais

- Organização por funcionalidade (`empresa`, `usuario`, `obrigacao`, `anexo`, `acesso`, `cadastro`, `erro` e `validacao`). Controllers recebem e validam as requisições; serviços aplicam as regras e transações; repositórios fazem a persistência.
- JPA gerencia os cadastros e obrigações. JDBC atende as consultas e os vínculos de acesso. Flyway é responsável pelas alterações de estrutura; `ddl-auto=validate` detecta divergências ao iniciar.
- Sessão com cookie HTTP-only e proteção CSRF nas gravações. O frontend usa um proxy na mesma origem. Perfis limitam as rotas e os serviços conferem os vínculos atuais em cada operação.
- A conta de login é separada do cadastro do responsável e possui associação única quando o perfil é `FUNCIONARIO`. Isso preserva o cadastro e o histórico sem exigir acesso ao sistema para toda pessoa cadastrada.
- Locks de banco e transações protegem atribuições e mudanças de status. A criação de responsável com login e seus vínculos ocorre na mesma transação.
- Metadados de anexos ficam no MySQL e o conteúdo em volume persistente, com chave gerada pela aplicação. O nome original é utilizado na apresentação e no download; falhas na transação removem o arquivo gravado.

## Melhorias futuras

- Paginação e filtros na API para listas maiores, acompanhados de consultas de acesso mais eficientes.
- Auditoria de mudanças em obrigações e permissões, recuperação de senha e administração das credenciais dos responsáveis.
- Armazenamento de anexos em serviço de objetos e validação do conteúdo dos documentos enviados.
- Testes de navegador automatizados para o fluxo completo entre Flutter e API e automação de implantação em um ambiente de demonstração.
