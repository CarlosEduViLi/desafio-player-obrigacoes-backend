package br.com.desafioplayer.obrigacoes.usuario;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaEdicao(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAtribuicao(@Param("id") long id);
}
