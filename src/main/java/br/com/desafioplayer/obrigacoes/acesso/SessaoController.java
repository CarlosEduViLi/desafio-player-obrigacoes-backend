package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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

    SessaoController(ContaService contas) {
        this.contas = contas;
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
        return new Sessao(autenticacao.getName(), perfil);
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void solicitarCadastro(@Valid @RequestBody Cadastro cadastro) {
        contas.solicitarCadastro(cadastro.login(), cadastro.senha(), cadastro.perfil(), cadastro.empresaInformada());
    }

    record Sessao(String login, PerfilAcesso perfil) {
    }

    record Cadastro(
            @NotBlank(message = "Informe o login.")
            @Pattern(regexp = ContaService.FORMATO_LOGIN, message = "Use de 3 a 100 letras, números, pontos, hífens ou sublinhados.")
            String login,
            @NotNull(message = "Informe a senha.")
            @Size(max = 72, message = "A senha deve ter até 72 caracteres.")
            String senha,
            @NotNull(message = "Informe o perfil solicitado.")
            PerfilAcesso perfil,
            @Size(max = 160, message = "A empresa informada deve ter até 160 caracteres.")
            String empresaInformada) {
    }
}
