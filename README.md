# Gerenciamento de Obrigações — Backend

API REST do desafio técnico do Grupo Player, em Java 21 e Spring Boot, com Maven Wrapper, MySQL e Flyway. As migrations em `src/main/resources/db/migration/` são executadas na inicialização. O Hibernate valida o esquema, e o Docker Compose aguarda o MySQL responder antes de iniciar a API.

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

O administrador gerencia empresas, responsáveis e contas de funcionários e gestores. O funcionário com vínculo consulta os responsáveis da equipe e cadastra, consulta, edita e muda o status de obrigações nas empresas autorizadas. O gestor consulta os dados da empresa liberada. O cadastro de um responsável pode existir independentemente de uma conta de acesso.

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

Uma consulta sem sessão retorna `401`. A tentativa de um funcionário entrar em uma rota administrativa retorna `403`. A consulta ou a alteração de uma obrigação de outra empresa retorna `404`, inclusive pela URL direta. Enviar `empresaIds: []` revoga todas as liberações do funcionário, inclusive para sessões abertas. Para encerrar a própria sessão, use `Invoke-Api Post '/sessao/sair'`.

## Cadastro e convites

Na tela de login do Flutter, **Criar conta** oferece os perfis Funcionário e Gestor de empresa. A conta pode entrar assim que é criada e recebe os vínculos por convite ou pelo painel **Contas e acessos**. A configuração inicial do backend continua responsável pela conta de administrador.

- `POST /api/sessao/cadastro` cria a conta com `login`, `senha` e `perfil` (`FUNCIONARIO` ou `GESTOR_EMPRESA`).
- `POST /api/acessos/convites` é uma operação administrativa. Recebe `empresaId` e `perfil` e devolve o código para uso único em até 48 horas. A empresa precisa estar ativa.
- `POST /api/sessao/convite` recebe `codigo` e vincula a empresa do convite à conta autenticada de perfil compatível.
- Em `/api/acessos/contas`, o administrador lista ou cria contas. O recurso `/{id}/situacao` recebe por PUT o campo `ativa` e invalida sessões anteriores quando a situação muda. O recurso `/{id}/empresas` recebe por PUT a lista `empresaIds`, inclusive vazia para revogar todos os vínculos. Gestores podem ter uma empresa.
- As operações de escrita exigem CSRF. O backend verifica os vínculos em cada consulta e operação da empresa, mesmo durante uma sessão aberta.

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

Use `GET /api/usuarios` para listar, `GET /api/usuarios/{id}` para consultar, `POST /api/usuarios` para cadastrar e `PUT /api/usuarios/{id}` para editar. O cadastro recebe `nome` e usa `INATIVO` quando a situação é omitida. Para editar, envie `nome` e `situacao`. Registros inativos continuam disponíveis nas duas consultas.

```powershell
$usuario = Invoke-Api Post '/usuarios' @{ nome = 'Responsável de exemplo'; situacao = 'ATIVO' }
$usuarioRota = "/usuarios/$($usuario.id)"

Invoke-Api Put $usuarioRota @{ nome = 'Responsável de exemplo'; situacao = 'INATIVO' }
Invoke-Api Get $usuarioRota
```

## Testar obrigações

| Método | Rota | Comportamento |
| --- | --- | --- |
| `GET` | `/api/obrigacoes` | Lista as obrigações e os IDs da empresa e do responsável. |
| `GET` | `/api/obrigacoes/{id}` | Consulta uma obrigação pelo ID. |
| `POST` | `/api/obrigacoes` | Cadastra com status `PENDENTE`. Requer empresa e responsável ativos. |
| `PUT` | `/api/obrigacoes/{id}` | Edita título, descrição e vínculos. Valida os vínculos que forem trocados. |
| `PATCH` | `/api/obrigacoes/{id}/status` | Recebe o novo status e avança uma etapa no fluxo permitido. |

Envie `titulo`, `empresaId` e `responsavelId` no cadastro e na edição. O campo `descricao` é opcional. O exemplo abaixo cria uma empresa, um responsável e uma obrigação para demonstração.

```powershell
$empresa = Invoke-Api Post '/empresas' @{ nome = 'Empresa de demonstração'; situacao = 'ATIVO' }
$responsavel = Invoke-Api Post '/usuarios' @{ nome = 'Responsável de demonstração'; situacao = 'ATIVO' }
$obrigacao = Invoke-Api Post '/obrigacoes' @{
    titulo = 'Entregar relatório mensal'
    empresaId = $empresa.id
    responsavelId = $responsavel.id
}
$statusRota = "/obrigacoes/$($obrigacao.id)/status"

Invoke-Api Patch $statusRota @{ status = 'EM_ANDAMENTO' }
Invoke-Api Patch $statusRota @{ status = 'CONCLUIDA' }
```

O fluxo permitido é `PENDENTE → EM_ANDAMENTO → CONCLUIDA`. Uma transição fora dessa ordem ou uma tentativa de usar um cadastro inativo em um novo vínculo retorna HTTP `409`. A inativação de uma empresa ou de um usuário mantém os vínculos existentes. As chaves estrangeiras protegem esses vínculos contra exclusões no banco.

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

As três operações verificam a permissão sobre a empresa da obrigação. Uma tentativa de baixar um arquivo pela rota de outra obrigação retorna `404`. Arquivos vazios retornam `400` e envios acima do limite retornam `413`. Os limites padrão são 10 MB por arquivo e 11 MB por requisição, ajustáveis em `ANEXOS_TAMANHO_MAXIMO` e `ANEXOS_REQUISICAO_MAXIMA` no `.env`.

O MySQL armazena nome original, tipo informado, tamanho e data de envio. O arquivo fica no volume com uma chave gerada pela API, e o download envia o conteúdo como anexo.

## Desenvolvimento

- `src/main/java/` contém a aplicação Spring Boot.
- `src/main/java/br/com/desafioplayer/obrigacoes/acesso/` configura sessão, senhas e autorização por empresa.
- `src/main/resources/db/migration/` contém as migrations versionadas.
- `src/test/java/` contém os testes de migrations e das APIs de empresas, usuários, obrigações e anexos. Execute os testes contra um MySQL de teste separado dos dados de demonstração. Configure `DB_URL`, `DB_USER` e `DB_PASSWORD` para esse banco.
- `compose.yaml` orquestra a API e o banco.
- `.github/workflows/ci.yml` executa `./mvnw -B verify` em Java 21 com um MySQL exclusivo para a execução do pipeline.

O andamento do desafio está no [Trello](https://trello.com/b/PpxMh07G/gerenciamento-de-obrigacoes-desafio-tecnico).
