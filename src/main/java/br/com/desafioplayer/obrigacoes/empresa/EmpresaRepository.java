package br.com.desafioplayer.obrigacoes.empresa;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    List<Empresa> findAllByIdIn(List<Long> ids, Sort sort);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select e from Empresa e where e.id = :id")
    Optional<Empresa> buscarParaAtribuicao(@Param("id") long id);
}
