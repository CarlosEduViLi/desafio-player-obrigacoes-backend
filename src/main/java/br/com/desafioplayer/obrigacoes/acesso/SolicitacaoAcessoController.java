package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/acessos/solicitacoes")
class SolicitacaoAcessoController {

    private final ContaService contas;

    SolicitacaoAcessoController(ContaService contas) {
        this.contas = contas;
    }

    @GetMapping
    List<SolicitacaoAcessoRepository.SolicitacaoResposta> listar() {
        return contas.listarSolicitacoes();
    }

    @PutMapping("/{id}/aprovar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void aprovar(@PathVariable long id, @Valid @RequestBody Aprovacao dados) {
        contas.aprovarSolicitacao(id, dados.empresaIds());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recusar(@PathVariable long id) {
        contas.recusarSolicitacao(id);
    }

    record Aprovacao(
            @NotEmpty(message = "Selecione as empresas autorizadas.")
            Set<@NotNull @Positive Long> empresaIds) {
    }
}
