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
     * Listagem paginada padrão sem filtro, aproveitando o índice composto idx_study_guides_user_created.
     */
    Page<GuiaEstudo> findAllByUsuarioIdOrderByCreatedAtDesc(UUID usuarioId, Pageable pageable);

    /**
     * Busca paginada case-insensitive (ILIKE) tanto no título quanto na chave 'disciplina' do JSONB ai_metadata.
     */
    @Query(
            value = """
                SELECT * FROM study_guides
                WHERE user_id = :usuarioId
                  AND (
                      title ILIKE CONCAT('%', :termo, '%')
                      OR ai_metadata->>'disciplina' ILIKE CONCAT('%', :termo, '%')
                  )
                ORDER BY created_at DESC
                """,
            countQuery = """
                SELECT COUNT(*) FROM study_guides
                WHERE user_id = :usuarioId
                  AND (
                      title ILIKE CONCAT('%', :termo, '%')
                      OR ai_metadata->>'disciplina' ILIKE CONCAT('%', :termo, '%')
                  )
                """,
            nativeQuery = true
    )
    Page<GuiaEstudo> findAllByUsuarioIdAndTermo(
            @Param("usuarioId") UUID usuarioId,
            @Param("termo") String termo,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"transcricao"})
    Optional<GuiaEstudo> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    Optional<GuiaEstudo> findFirstByTranscricaoIdOrderByCreatedAtDesc(UUID transcricaoId);
}