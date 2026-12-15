package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessao")
class SessaoController {

    private final ContaService contas;
    private final AcessoEmpresas acessos;
    private final ConviteService convites;

    SessaoController(ContaService contas, AcessoEmpresas acessos, ConviteService convites) {
        this.contas = contas;
        this.acessos = acessos;
        this.convites = convites;
    }

    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping
    Sessao sessao(Authentication autenticacao) {
        PerfilAcesso perfil = autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridade -> autoridade.startsWith("ROLE_"))
                .map(autoridade -> PerfilAcesso.valueOf(autoridade.substring("ROLE_".length())))
                .findFirst()
                .orElseThrow();
        return new Sessao(autenticacao.getName(), perfil, acessos.listarEmpresas(autenticacao));
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    void cadastrar(@Valid @RequestBody Cadastro cadastro) {
        contas.criarConta(cadastro.login(), cadastro.senha(), cadastro.perfil());
    }

    @PostMapping("/convite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resgatarConvite(@Valid @RequestBody Resgate dados, Authentication autenticacao) {
        convites.resgatar(autenticacao.getName(), dados.codigo());
    }

    record Sessao(String login, PerfilAcesso perfil, List<Long> empresaIds) {
    }

    record Cadastro(@NotBlank(message = "Informe o login.")
            @Pattern(regexp = ContaService.FORMATO_LOGIN, message = "Use de 3 a 100 caracteres, sem espaços ou acentos. Você pode usar letras, números e os símbolos . _ -.")
            String login,
            @NotNull(message = "Informe a senha.") @Size(max = 72, message = "Esta senha é muito longa. Escolha uma senha mais curta.")
            String senha,
            @NotNull(message = "Informe o perfil.") PerfilAcesso perfil) {
    }

    record Resgate(@NotBlank(message = "Informe o convite.")
            @Pattern(regexp = ConviteService.FORMATO_CODIGO, message = "Confira o código do convite.")
            String codigo) {
    }
}
