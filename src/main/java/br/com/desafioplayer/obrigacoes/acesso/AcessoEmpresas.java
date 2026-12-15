package br.com.desafioplayer.obrigacoes.acesso;

import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AcessoEmpresas {

    private final ContaRepository contas;

    AcessoEmpresas(ContaRepository contas) {
        this.contas = contas;
    }

    public boolean administrador(Authentication autenticacao) {
        return autenticacao.getAuthorities().stream()
                .anyMatch(permissao -> "ROLE_ADMINISTRADOR".equals(permissao.getAuthority()));
    }

    public List<Long> listarEmpresas(Authentication autenticacao) {
        return contas.listarEmpresas(autenticacao.getName());
    }

    public void exigirVinculoParaConsultarResponsaveis(Authentication autenticacao) {
        if (!administrador(autenticacao) && listarEmpresas(autenticacao).isEmpty()) {
            throw new AccessDeniedException("Vincule uma empresa para acessar os responsáveis.");
        }
    }

    public boolean podeAcessar(Authentication autenticacao, long empresaId) {
        return administrador(autenticacao) || contas.temAcessoEmpresa(autenticacao.getName(), empresaId);
    }

    public boolean responsavel(Authentication autenticacao) {
        return autenticacao.getAuthorities().stream()
                .anyMatch(permissao -> "ROLE_FUNCIONARIO".equals(permissao.getAuthority()));
    }

    public Long responsavelId(Authentication autenticacao) {
        return contas.buscarResponsavelAtivo(autenticacao.getName()).orElse(null);
    }
}
