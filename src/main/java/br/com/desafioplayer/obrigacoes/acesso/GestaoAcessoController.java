package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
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
@RequestMapping("/api/acessos")
class GestaoAcessoController {

    private final ContaService contas;
    private final ConviteService convites;

    GestaoAcessoController(ContaService contas, ConviteService convites) {
        this.contas = contas;
        this.convites = convites;
    }

    @GetMapping("/contas")
    List<ContaService.ContaResposta> listar() {
        return contas.listarContas();
    }

    @PostMapping("/contas")
    @ResponseStatus(HttpStatus.CREATED)
    ContaService.ContaResposta criar(@Valid @RequestBody Cadastro dados) {
        return contas.criarConta(dados.login(), dados.senha(), dados.perfil());
    }

    @PutMapping("/contas/{id}/situacao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void mudarSituacao(@PathVariable long id, @Valid @RequestBody Situacao dados) {
        contas.alterarSituacao(id, dados.ativa());
    }

    @PutMapping("/contas/{id}/empresas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void mudarEmpresas(@PathVariable long id, @Valid @RequestBody AcessoController.Empresas dados) {
        contas.alterarVinculos(id, dados.empresaIds());
    }

    @PostMapping("/convites")
    @ResponseStatus(HttpStatus.CREATED)
    ConviteService.ConviteGerado gerar(@Valid @RequestBody NovoConvite dados) {
        return convites.gerar(dados.empresaId(), dados.perfil());
    }

    @PutMapping("/contas/{id}/responsavel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void vincularResponsavel(@PathVariable long id, @Valid @RequestBody Responsavel dados) {
        contas.vincularResponsavel(id, dados.responsavelId());
    }

    record Responsavel(@Positive(message = "Selecione um responsável válido.") Long responsavelId) {
    }

    record Cadastro(@NotBlank(message = "Informe o login.")
            @Pattern(regexp = ContaService.FORMATO_LOGIN, message = "Use de 3 a 100 caracteres, sem espaços ou acentos. Você pode usar letras, números e os símbolos . _ -.")
            String login,
            @NotNull(message = "Informe a senha.")
            @Size(max = 72, message = "Esta senha é muito longa. Escolha uma senha mais curta.")
            String senha,
            @NotNull(message = "Escolha o perfil da conta.") PerfilAcesso perfil) {
    }

    record Situacao(@NotNull(message = "Informe se a conta deve ficar ativa ou inativa.") Boolean ativa) {
    }

    record NovoConvite(@NotNull(message = "Escolha a empresa.")
            @Positive(message = "Selecione uma empresa válida.") Long empresaId,
            @NotNull(message = "Escolha o perfil do convite.") PerfilAcesso perfil) {
    }
}
