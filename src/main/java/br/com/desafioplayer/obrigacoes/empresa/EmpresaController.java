package br.com.desafioplayer.obrigacoes.empresa;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas")
public class EmpresaController {

    private final EmpresaService servico;

    EmpresaController(EmpresaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<EmpresaResposta> listar(Authentication autenticacao) {
        return servico.listar(autenticacao);
    }

    @GetMapping("/{id}")
    public EmpresaResposta consultar(@PathVariable long id, Authentication autenticacao) {
        return servico.consultar(id, autenticacao);
    }

    @PostMapping
    public ResponseEntity<EmpresaResposta> cadastrar(@Valid @RequestBody Cadastro dados) {
        EmpresaResposta empresa = servico.cadastrar(dados.nome(), dados.situacao());
        URI endereco = URI.create("/api/empresas/" + empresa.id());
        return ResponseEntity.created(endereco).body(empresa);
    }

    @PutMapping("/{id}")
    public EmpresaResposta editar(@PathVariable long id, @Valid @RequestBody Edicao dados, Authentication autenticacao) {
        servico.consultar(id, autenticacao);
        return servico.editar(id, dados.nome(), dados.situacao());
    }

    record Cadastro(
            @NotBlank(message = "Informe o nome da empresa.")
            @Size(max = 150, message = "O nome da empresa deve ter até 150 caracteres.")
            String nome,
            SituacaoCadastro situacao) {
    }

    record Edicao(
            @NotBlank(message = "Informe o nome da empresa.")
            @Size(max = 150, message = "O nome da empresa deve ter até 150 caracteres.")
            String nome,
            @NotNull(message = "Informe a situação da empresa.")
            SituacaoCadastro situacao) {
    }
}
