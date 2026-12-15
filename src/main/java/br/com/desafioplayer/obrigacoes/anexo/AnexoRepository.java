package br.com.desafioplayer.obrigacoes.anexo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface AnexoRepository extends JpaRepository<Anexo, Long> {

    List<Anexo> findAllByObrigacaoIdOrderByIdAsc(long obrigacaoId);

    Optional<Anexo> findByIdAndObrigacaoId(long id, long obrigacaoId);
}
