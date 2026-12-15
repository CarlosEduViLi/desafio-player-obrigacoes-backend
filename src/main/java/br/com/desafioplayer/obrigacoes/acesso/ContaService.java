package br.com.desafioplayer.obrigacoes.acesso;

import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.validacao.ValidacaoTexto;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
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
    private final PasswordEncoder senhas;
    private final String adminLogin;
    private final String adminSenha;

    ContaService(ContaRepository contas, PasswordEncoder senhas,
            @Value("${APP_ADMIN_LOGIN:}") String adminLogin,
            @Value("${APP_ADMIN_SENHA:}") String adminSenha) {
        this.contas = contas;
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
        return contas.buscarCredencial(normalizar(username)).map(ContaPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
    }

    boolean sessaoAtiva(ContaPrincipal conta) {
        return contas.sessaoAtiva(conta.id(), conta.versaoSessao());
    }

    public ContaResposta criarConta(String login, String senha, PerfilAcesso perfil) {
        var conta = inserirConta(login, senha, perfil);
        return new ContaResposta(conta.id(), conta.login(), perfil, true, List.of());
    }

    @Transactional(readOnly = true)
    public List<ContaResposta> listarContas() {
        return contas.listarContas().stream()
                .map(conta -> new ContaResposta(conta.id(), conta.login(), conta.perfil(), conta.ativa(),
                        contas.listarEmpresas(conta.id())))
                .toList();
    }

    @Transactional
    public void alterarSituacao(long id, boolean ativa) {
        bloquearConta(id);
        contas.alterarSituacao(id, ativa);
    }

    @Transactional
    public void alterarVinculos(long id, Set<Long> empresas) {
        var conta = bloquearConta(id);
        if (conta.perfil() == PerfilAcesso.GESTOR_EMPRESA && empresas.size() > 1) {
            throw new DadosInvalidosException("Selecione no máximo uma empresa para o gestor.");
        }
        var novos = new HashSet<>(empresas);
        novos.removeAll(contas.listarEmpresas(id));
        if (!contas.todasAsEmpresasEstaoAtivas(novos)) {
            throw new ConflitoDeNegocioException("Selecione apenas empresas ativas para novos vínculos.");
        }
        contas.substituirEmpresas(id, empresas);
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResposta> listarFuncionarios() {
        return contas.listarContas().stream().filter(c -> c.perfil() == PerfilAcesso.FUNCIONARIO)
                .map(this::respostaFuncionario).toList();
    }

    @Transactional
    public FuncionarioResposta criarFuncionario(String login, String senha, Set<Long> empresas) {
        validarEmpresas(empresas);
        var conta = inserirConta(login, senha, PerfilAcesso.FUNCIONARIO);
        contas.substituirEmpresas(conta.id(), empresas);
        return respostaFuncionario(conta);
    }

    @Transactional
    public FuncionarioResposta alterarEmpresas(long id, Set<Long> empresas) {
        var funcionario = contas.bloquearConta(id).filter(c -> c.perfil() == PerfilAcesso.FUNCIONARIO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta de funcionário %d não encontrada.".formatted(id)));
        validarEmpresas(empresas);
        contas.substituirEmpresas(id, empresas);
        return respostaFuncionario(funcionario);
    }

    private ContaRepository.Conta bloquearConta(long id) {
        return contas.bloquearConta(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta %d não encontrada.".formatted(id)));
    }

    private ContaRepository.Conta inserirConta(String login, String senha, PerfilAcesso perfil) {
        perfil.validarPerfilDeCadastro();
        String loginNormalizado = normalizar(login);
        String senhaHash = codificarSenha(senha);
        try {
            long id = contas.criarConta(loginNormalizado, senhaHash, perfil);
            return new ContaRepository.Conta(id, loginNormalizado, perfil, true);
        } catch (DuplicateKeyException erro) {
            throw new ConflitoDeNegocioException("O login informado já está em uso.");
        }
    }

    private void validarEmpresas(Set<Long> empresas) {
        if (!contas.existemTodasAsEmpresas(empresas)) {
            throw new RecursoNaoEncontradoException("Uma das empresas informadas não foi encontrada.");
        }
    }

    private String codificarSenha(String senha) {
        ValidacaoTexto.exigirSemEmojis(senha, "Use uma senha sem emojis.");
        if (senha.codePointCount(0, senha.length()) < 12) {
            throw new DadosInvalidosException("Use pelo menos 12 caracteres na senha.");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DadosInvalidosException("Esta senha é muito longa. Escolha uma senha mais curta.");
        }
        return senhas.encode(senha);
    }

    private FuncionarioResposta respostaFuncionario(ContaRepository.Conta conta) {
        return new FuncionarioResposta(conta.id(), conta.login(), contas.listarEmpresas(conta.id()));
    }

    private String normalizar(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }

    record FuncionarioResposta(long id, String login, List<Long> empresaIds) {
    }

    record ContaResposta(long id, String login, PerfilAcesso perfil, boolean ativa, List<Long> empresaIds) {
    }
}
