package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessaoAtivaFilter extends OncePerRequestFilter {

    private final ContaService contas;

    SessaoAtivaFilter(ContaService contas) {
        this.contas = contas;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof ContaPrincipal conta
                && !contas.sessaoAtiva(conta)) {
            new SecurityContextLogoutHandler().logout(pedido, resposta, autenticacao);
        }
        cadeia.doFilter(pedido, resposta);
    }
}
