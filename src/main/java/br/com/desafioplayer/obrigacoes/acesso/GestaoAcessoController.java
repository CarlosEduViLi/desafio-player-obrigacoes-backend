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

    record Cadastro(@NotBlank @Pattern(regexp = ContaService.FORMATO_LOGIN) String login,
            @NotNull @Size(max = 72) String senha, @NotNull PerfilAcesso perfil) {
    }

    record Situacao(@NotNull Boolean ativa) {
    }

    record NovoConvite(@NotNull @Positive Long empresaId, @NotNull PerfilAcesso perfil) {
    }
}
