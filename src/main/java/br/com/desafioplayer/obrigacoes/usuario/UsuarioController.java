package br.com.desafioplayer.obrigacoes.usuario;

import br.com.desafioplayer.obrigacoes.acesso.AcessoEmpresas;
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
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servico;
    private final AcessoEmpresas acessos;

    UsuarioController(UsuarioService servico, AcessoEmpresas acessos) {
        this.servico = servico;
        this.acessos = acessos;
    }

    @GetMapping
    public List<UsuarioResposta> listar(Authentication autenticacao) {
        acessos.exigirVinculoParaConsultarResponsaveis(autenticacao);
        return servico.listar();
    }

    @GetMapping("/{id}")
    public UsuarioResposta consultar(@PathVariable long id, Authentication autenticacao) {
        acessos.exigirVinculoParaConsultarResponsaveis(autenticacao);
        return servico.consultar(id);
    }

    @PostMapping
    public ResponseEntity<UsuarioResposta> cadastrar(@Valid @RequestBody Cadastro dados) {
        UsuarioResposta usuario = servico.cadastrar(dados.nome(), dados.situacao());
        URI endereco = URI.create("/api/usuarios/" + usuario.id());
        return ResponseEntity.created(endereco).body(usuario);
    }

    @PutMapping("/{id}")
    public UsuarioResposta editar(@PathVariable long id, @Valid @RequestBody Edicao dados) {
        return servico.editar(id, dados.nome(), dados.situacao());
    }

    record Cadastro(
            @NotBlank(message = "Informe o nome do usuário.")
            @Size(max = 150, message = "O nome do usuário deve ter até 150 caracteres.")
            String nome,
            SituacaoCadastro situacao) {
    }

    record Edicao(
            @NotBlank(message = "Informe o nome do usuário.")
            @Size(max = 150, message = "O nome do usuário deve ter até 150 caracteres.")
            String nome,
            @NotNull(message = "Informe a situação do usuário.")
            SituacaoCadastro situacao) {
    }
}
