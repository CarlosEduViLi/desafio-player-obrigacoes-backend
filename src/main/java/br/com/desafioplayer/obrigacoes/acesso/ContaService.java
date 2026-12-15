package br.com.desafioplayer.obrigacoes.acesso;

import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ContaService implements UserDetailsService, ApplicationRunner {

    static final String FORMATO_LOGIN = "[a-zA-Z0-9._-]{3,100}";
    private static final Pattern LOGIN_VALIDO = Pattern.compile(FORMATO_LOGIN);

    private final ContaRepository contas;
    private final SolicitacaoAcessoRepository solicitacoes;
    private final PasswordEncoder senhas;
    private final String adminLogin;
    private final String adminSenha;

    ContaService(
            ContaRepository contas,
            SolicitacaoAcessoRepository solicitacoes,
            PasswordEncoder senhas,
            @Value("${APP_ADMIN_LOGIN:}") String adminLogin,
            @Value("${APP_ADMIN_SENHA:}") String adminSenha) {
        this.contas = contas;
        this.solicitacoes = solicitacoes;
        this.senhas = senhas;
        this.adminLogin = adminLogin;
        this.adminSenha = adminSenha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminLogin.isBlank() && adminSenha.isBlank()) {
            return;
        }
        String login = normalizar(adminLogin);
        if (!LOGIN_VALIDO.matcher(login).matches()) {
            throw new IllegalStateException("Configure um APP_ADMIN_LOGIN válido para criar o administrador.");
        }
        if (contas.buscarCredencial(login).isEmpty()) {
            contas.criarAdministradorSeAusente(login, codificarSenha(adminSenha));
        }
        if (contas.buscarCredencial(login).orElseThrow().perfil() != PerfilAcesso.ADMINISTRADOR) {
            throw new IllegalStateException("APP_ADMIN_LOGIN já pertence a outra conta.");
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        ContaRepository.Credencial conta = contas.buscarCredencial(normalizar(username))
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
        return User.withUsername(conta.login())
                .password(conta.senhaHash())
                .roles(conta.perfil().name())
                .build();
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResposta> listarFuncionarios() {
        return contas.listarFuncionarios().stream().map(this::resposta).toList();
    }

    @Transactional
    public FuncionarioResposta criarFuncionario(String login, String senha, Set<Long> empresas) {
        validarEmpresas(empresas);
        String loginNormalizado = normalizar(login);
        String senhaHash = codificarSenha(senha);
        long id;
        try {
            id = contas.criarConta(loginNormalizado, senhaHash, PerfilAcesso.FUNCIONARIO);
        } catch (DuplicateKeyException erro) {
            throw new ConflitoDeNegocioException("O login informado já está em uso.");
        }
        contas.substituirEmpresas(id, empresas);
        return resposta(new ContaRepository.Funcionario(id, loginNormalizado));
    }

    @Transactional
    public FuncionarioResposta alterarEmpresas(long id, Set<Long> empresas) {
        ContaRepository.Funcionario funcionario = contas.bloquearFuncionario(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta de funcionário %d não encontrada.".formatted(id)));
        validarEmpresas(empresas);
        contas.substituirEmpresas(id, empresas);
        return resposta(funcionario);
    }

    public void solicitarCadastro(String login, String senha, PerfilAcesso perfil, String empresaInformada) {
        if (perfil == PerfilAcesso.ADMINISTRADOR) {
            throw new DadosInvalidosException("Selecione Funcionário ou Gestor de empresa.");
        }
        String empresa = empresaInformada == null ? "" : empresaInformada.strip();
        if (perfil == PerfilAcesso.GESTOR_EMPRESA && empresa.isBlank()) {
            throw new DadosInvalidosException("Informe a empresa que você representa.");
        }
        String loginNormalizado = normalizar(login);
        String senhaHash = codificarSenha(senha);
        if (contas.buscarCredencial(loginNormalizado).isEmpty()) {
            solicitacoes.criarSeAusente(loginNormalizado, senhaHash, perfil, empresa);
        }
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoAcessoRepository.SolicitacaoResposta> listarSolicitacoes() {
        return solicitacoes.listar();
    }

    @Transactional
    public void aprovarSolicitacao(long id, Set<Long> empresas) {
        ContaRepository.Credencial solicitacao = solicitacoes.bloquear(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de acesso não encontrada."));
        if (solicitacao.perfil() == PerfilAcesso.GESTOR_EMPRESA && empresas.size() != 1) {
            throw new DadosInvalidosException("Selecione uma única empresa para o gestor.");
        }
        if (!contas.todasAsEmpresasEstaoAtivas(empresas)) {
            throw new ConflitoDeNegocioException("Selecione apenas empresas ativas.");
        }
        long contaId;
        try {
            contaId = contas.criarConta(solicitacao.login(), solicitacao.senhaHash(), solicitacao.perfil());
        } catch (DuplicateKeyException erro) {
            throw new ConflitoDeNegocioException("O login informado já está em uso.");
        }
        contas.substituirEmpresas(contaId, empresas);
        solicitacoes.remover(id);
    }

    public void recusarSolicitacao(long id) {
        if (!solicitacoes.remover(id)) {
            throw new RecursoNaoEncontradoException("Solicitação de acesso não encontrada.");
        }
    }

    private void validarEmpresas(Set<Long> empresas) {
        if (!contas.existemTodasAsEmpresas(empresas)) {
            throw new RecursoNaoEncontradoException("Uma das empresas informadas não foi encontrada.");
        }
    }

    private String codificarSenha(String senha) {
        if (senha.codePointCount(0, senha.length()) < 12 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DadosInvalidosException("A senha deve ter pelo menos 12 caracteres e até 72 bytes em UTF-8.");
        }
        return senhas.encode(senha);
    }

    private FuncionarioResposta resposta(ContaRepository.Funcionario funcionario) {
        return new FuncionarioResposta(funcionario.id(), funcionario.login(), contas.listarEmpresas(funcionario.id()));
    }

    private String normalizar(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }

    record FuncionarioResposta(long id, String login, List<Long> empresaIds) {
    }
}
