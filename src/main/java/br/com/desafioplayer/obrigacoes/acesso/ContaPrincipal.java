package br.com.desafioplayer.obrigacoes.acesso;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

final class ContaPrincipal extends User {

    private final long id;
    private final long versaoSessao;

    ContaPrincipal(ContaRepository.Credencial conta) {
        super(conta.login(), conta.senhaHash(), conta.ativa(), true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + conta.perfil().name()));
        id = conta.id();
        versaoSessao = conta.versaoSessao();
    }

    long id() {
        return id;
    }

    long versaoSessao() {
        return versaoSessao;
    }
}
