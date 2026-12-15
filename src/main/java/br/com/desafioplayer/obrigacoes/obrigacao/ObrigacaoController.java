package br.com.desafioplayer.obrigacoes.obrigacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/obrigacoes")
public class ObrigacaoController {

    private final ObrigacaoService servico;

    ObrigacaoController(ObrigacaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<ObrigacaoResposta> listar(Authentication autenticacao) {
        return servico.listar(autenticacao);
    }

    @GetMapping("/{id}")
    public ObrigacaoResposta consultar(@PathVariable long id, Authentication autenticacao) {
        return servico.consultar(id, autenticacao);
    }

    @PostMapping
    public ResponseEntity<ObrigacaoResposta> cadastrar(@Valid @RequestBody ObrigacaoDados dados, Authentication autenticacao) {
        ObrigacaoResposta obrigacao = servico.cadastrar(dados, autenticacao);
        URI endereco = URI.create("/api/obrigacoes/" + obrigacao.id());
        return ResponseEntity.created(endereco).body(obrigacao);
    }

    @PutMapping("/{id}")
    public ObrigacaoResposta editar(@PathVariable long id, @Valid @RequestBody ObrigacaoDados dados, Authentication autenticacao) {
        return servico.editar(id, dados, autenticacao);
    }

    @PatchMapping("/{id}/status")
    public ObrigacaoResposta alterarStatus(
            @PathVariable long id, @Valid @RequestBody AlteracaoStatus dados, Authentication autenticacao) {
        return servico.alterarStatus(id, dados.status(), autenticacao);
    }

    record AlteracaoStatus(@NotNull(message = "Informe o status de destino.") StatusObrigacao status) {
    }
}
