package br.com.desafioplayer.obrigacoes.anexo;

import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoService;
import br.com.desafioplayer.obrigacoes.validacao.ValidacaoTexto;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
class AnexoService {

    private final AnexoRepository repositorio;
    private final ArmazenamentoAnexos armazenamento;
    private final ObrigacaoService obrigacoes;

    AnexoService(AnexoRepository repositorio, ArmazenamentoAnexos armazenamento, ObrigacaoService obrigacoes) {
        this.repositorio = repositorio;
        this.armazenamento = armazenamento;
        this.obrigacoes = obrigacoes;
    }

    @Transactional
    public AnexoResposta enviar(long obrigacaoId, MultipartFile arquivo, Authentication autenticacao) {
        obrigacoes.validarAcessoParaAnexo(obrigacaoId, autenticacao);
        if (arquivo.isEmpty()) {
            throw new DadosInvalidosException("O arquivo está vazio.");
        }

        String nome = validarNome(arquivo.getOriginalFilename());
        String chave = UUID.randomUUID().toString();
        armazenamento.gravar(chave, arquivo);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int resultado) {
                if (resultado == STATUS_ROLLED_BACK) {
                    armazenamento.desfazerGravacao(chave);
                }
            }
        });

        Anexo anexo = new Anexo(obrigacaoId, nome, chave, tipoConteudo(arquivo), arquivo.getSize());
        return AnexoResposta.de(repositorio.save(anexo));
    }

    public List<AnexoResposta> listar(long obrigacaoId, Authentication autenticacao) {
        obrigacoes.consultar(obrigacaoId, autenticacao);
        return repositorio.findAllByObrigacaoIdOrderByIdAsc(obrigacaoId).stream().map(AnexoResposta::de).toList();
    }

    public DownloadAnexo baixar(long obrigacaoId, long anexoId, Authentication autenticacao) {
        obrigacoes.consultar(obrigacaoId, autenticacao);
        Anexo anexo = repositorio.findByIdAndObrigacaoId(anexoId, obrigacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Anexo %d não encontrado.".formatted(anexoId)));
        return new DownloadAnexo(
                anexo.getNomeOriginal(), anexo.getTamanhoBytes(), armazenamento.carregar(anexo.getChaveArmazenamento()));
    }

    private String validarNome(String original) {
        String nome = original == null ? null : StringUtils.getFilename(original.replace('\\', '/'));
        if (!StringUtils.hasText(nome) || nome.length() > 255 || nome.equals(".") || nome.equals("..")
                || nome.chars().anyMatch(Character::isISOControl)) {
            throw new DadosInvalidosException("Informe um nome de arquivo válido com até 255 caracteres.");
        }
        ValidacaoTexto.exigirSemEmojis(nome, "Renomeie o arquivo e remova os emojis antes de enviar.");
        return nome;
    }

    private String tipoConteudo(MultipartFile arquivo) {
        String tipo = arquivo.getContentType();
        return StringUtils.hasText(tipo) && tipo.length() <= 255 ? tipo : MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    record DownloadAnexo(String nomeOriginal, long tamanhoBytes, Resource recurso) {
    }
}
