package br.com.lecturesync.api.repository;

import br.com.lecturesync.api.domain.entity.GuiaEstudo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GuiaEstudoRepository extends JpaRepository<GuiaEstudo, UUID> {

    /**
     * Listagem paginada por estudante com filtro opcional por título/disciplina,
     * aproveitando o índice composto idx_study_guides_user_created.
     */
    @Query("""
        SELECT g FROM GuiaEstudo g
        WHERE g.usuario.id = :usuarioId
          AND (:termo IS NULL OR LOWER(g.title) LIKE LOWER(CONCAT('%', :termo, '%')))
        ORDER BY g.createdAt DESC
    """)
    Page<GuiaEstudo> findAllByUsuarioIdWithFilter(
            @Param("usuarioId") UUID usuarioId,
            @Param("termo") String termo,
            Pageable pageable
    );

    /**
     * Busca o guia detalhado pertença ao usuário logado.
     * Carrega a transcrição associada em uma única query.
     */
    @EntityGraph(attributePaths = {"transcricao"})
    Optional<GuiaEstudo> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    Optional<GuiaEstudo> findFirstByTranscricaoIdOrderByCreatedAtDesc(UUID transcricaoId);
}