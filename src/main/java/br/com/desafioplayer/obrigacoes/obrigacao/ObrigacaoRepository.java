package br.com.desafioplayer.obrigacoes.obrigacao;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ObrigacaoRepository extends JpaRepository<Obrigacao, Long> {

    List<Obrigacao> findAllByEmpresaIdIn(List<Long> empresaIds, Sort sort);

    List<Obrigacao> findAllByEmpresaIdInAndResponsavelId(List<Long> empresaIds, long responsavelId, Sort sort);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Obrigacao o where o.id = :id")
    Optional<Obrigacao> buscarParaEdicao(@Param("id") long id);
}
