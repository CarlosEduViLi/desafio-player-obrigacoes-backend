package br.com.desafioplayer.obrigacoes.acesso;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessao")
class SessaoController {

    private final AcessoEmpresas acessos;

    SessaoController(AcessoEmpresas acessos) {
        this.acessos = acessos;
    }

    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping
    Sessao sessao(Authentication autenticacao) {
        PerfilAcesso perfil = acessos.administrador(autenticacao) ? PerfilAcesso.ADMINISTRADOR : PerfilAcesso.FUNCIONARIO;
        return new Sessao(autenticacao.getName(), perfil);
    }

    record Sessao(String login, PerfilAcesso perfil) {
    }
}
