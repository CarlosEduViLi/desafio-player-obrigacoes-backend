package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/acessos/funcionarios")
class AcessoController {

    private final ContaService contas;

    AcessoController(ContaService contas) {
        this.contas = contas;
    }

    @GetMapping
    List<ContaService.FuncionarioResposta> listar() {
        return contas.listarFuncionarios();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ContaService.FuncionarioResposta criar(@Valid @RequestBody Cadastro dados) {
        return contas.criarFuncionario(dados.login(), dados.senha(), dados.empresaIds());
    }

    @PutMapping("/{id}/empresas")
    ContaService.FuncionarioResposta alterarEmpresas(@PathVariable long id, @Valid @RequestBody Empresas dados) {
        return contas.alterarEmpresas(id, dados.empresaIds());
    }

    record Cadastro(
            @NotBlank(message = "Informe o login.")
            @Pattern(regexp = ContaService.FORMATO_LOGIN, message = "Use de 3 a 100 caracteres, sem espaços ou acentos. Você pode usar letras, números e os símbolos . _ -.")
            String login,
            @NotNull(message = "Informe a senha.")
            @Size(min = 12, message = "Use pelo menos 12 caracteres na senha.")
            @Size(max = 72, message = "Esta senha é muito longa. Escolha uma senha mais curta.")
            String senha,
            @NotNull(message = "Informe as empresas autorizadas.")
            Set<@NotNull @Positive Long> empresaIds) {
    }

    record Empresas(@NotNull(message = "Informe as empresas autorizadas.") Set<@NotNull @Positive Long> empresaIds) {
    }
}
