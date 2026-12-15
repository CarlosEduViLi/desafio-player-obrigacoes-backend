package br.com.desafioplayer.obrigacoes.acesso;

import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConviteService {

    static final String FORMATO_CODIGO = "[A-Za-z0-9_-]{43}";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private final ConviteRepository convites;
    private final ContaRepository contas;

    ConviteService(ConviteRepository convites, ContaRepository contas) {
        this.convites = convites;
        this.contas = contas;
    }

    @Transactional
    public ConviteGerado gerar(long empresaId, PerfilAcesso perfil) {
        perfil.validarPerfilDeCadastro();
        verificarEmpresaAtiva(empresaId);
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiraEm = Instant.now().plus(48, ChronoUnit.HOURS);
        convites.criar(hash(codigo), empresaId, perfil, expiraEm);
        return new ConviteGerado(codigo, expiraEm);
    }

    @Transactional
    public void resgatar(String login, String codigo) {
        var conta = contas.bloquearConta(login)
                .filter(ContaRepository.Conta::ativa)
                .orElseThrow(() -> new AccessDeniedException("Conta indisponível para resgatar convites."));
        String hash = hash(codigo);
        var convite = convites.bloquearDisponivel(hash)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Convite inválido, vencido ou já utilizado."));
        if (conta.perfil() != convite.perfil()) {
            throw new AccessDeniedException("Convite incompatível com o perfil.");
        }
        verificarEmpresaAtiva(convite.empresaId());
        var empresas = contas.listarEmpresas(conta.id());
        if (!empresas.contains(convite.empresaId())) {
            if (conta.perfil() == PerfilAcesso.GESTOR_EMPRESA && !empresas.isEmpty()) {
                throw new ConflitoDeNegocioException("A conta de gestor já tem uma empresa vinculada.");
            }
            contas.vincularEmpresa(conta.id(), convite.empresaId());
        }
        convites.marcarUso(hash, conta.id());
    }

    private void verificarEmpresaAtiva(long empresaId) {
        if (!contas.todasAsEmpresasEstaoAtivas(Set.of(empresaId))) {
            throw new ConflitoDeNegocioException("Selecione uma empresa ativa.");
        }
    }

    private static String hash(String codigo) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível.", erro);
        }
    }

    record ConviteGerado(String codigo, Instant expiraEm) {
    }
}
