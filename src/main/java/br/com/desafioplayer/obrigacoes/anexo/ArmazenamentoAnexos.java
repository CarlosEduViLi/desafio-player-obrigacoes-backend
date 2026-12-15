package br.com.desafioplayer.obrigacoes.anexo;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
class ArmazenamentoAnexos {

    private static final Logger LOG = LoggerFactory.getLogger(ArmazenamentoAnexos.class);

    private final Path diretorio;

    ArmazenamentoAnexos(@Value("${app.anexos.diretorio}") String diretorio) {
        this.diretorio = Path.of(diretorio).toAbsolutePath().normalize();
    }

    void gravar(String chave, MultipartFile arquivo) {
        Path destino = caminho(chave);
        Path temporario = null;
        try {
            Files.createDirectories(diretorio);
            temporario = Files.createTempFile(diretorio, "envio-", ".tmp");
            try (InputStream conteudo = arquivo.getInputStream()) {
                Files.copy(conteudo, temporario, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(temporario, destino);
        } catch (IOException erro) {
            throw new UncheckedIOException("Falha ao gravar o anexo.", erro);
        } finally {
            if (temporario != null) {
                excluir(temporario);
            }
        }
    }

    Resource carregar(String chave) {
        Path origem = caminho(chave);
        if (!Files.isRegularFile(origem, LinkOption.NOFOLLOW_LINKS)) {
            throw new UncheckedIOException("O arquivo do anexo está indisponível.", new NoSuchFileException(origem.toString()));
        }
        return new FileSystemResource(origem);
    }

    void desfazerGravacao(String chave) {
        excluir(caminho(chave));
    }

    private Path caminho(String chave) {
        return diretorio.resolve(UUID.fromString(chave).toString());
    }

    private void excluir(Path caminho) {
        try {
            Files.deleteIfExists(caminho);
        } catch (IOException erro) {
            LOG.warn("Falha ao remover arquivo de anexo durante a limpeza.", erro);
        }
    }
}
