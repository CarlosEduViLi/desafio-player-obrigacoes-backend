package br.com.desafioplayer.obrigacoes.anexo;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/obrigacoes/{obrigacaoId}/anexos")
class AnexoController {

    private final AnexoService servico;

    AnexoController(AnexoService servico) {
        this.servico = servico;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<AnexoResposta> enviar(
            @PathVariable long obrigacaoId, @RequestParam("arquivo") MultipartFile arquivo, Authentication autenticacao) {
        AnexoResposta anexo = servico.enviar(obrigacaoId, arquivo, autenticacao);
        URI endereco = URI.create("/api/obrigacoes/%d/anexos/%d".formatted(obrigacaoId, anexo.id()));
        return ResponseEntity.created(endereco).body(anexo);
    }

    @GetMapping
    List<AnexoResposta> listar(@PathVariable long obrigacaoId, Authentication autenticacao) {
        return servico.listar(obrigacaoId, autenticacao);
    }

    @GetMapping("/{anexoId}")
    ResponseEntity<Resource> baixar(@PathVariable long obrigacaoId, @PathVariable long anexoId, Authentication autenticacao) {
        AnexoService.DownloadAnexo arquivo = servico.baixar(obrigacaoId, anexoId, autenticacao);
        ContentDisposition disposicao = ContentDisposition.attachment()
                .filename(arquivo.nomeOriginal(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(arquivo.tamanhoBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(arquivo.recurso());
    }
}
