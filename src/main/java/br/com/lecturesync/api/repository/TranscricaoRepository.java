package br.com.lecturesync.api.repository;

import br.com.lecturesync.api.domain.entity.Transcricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TranscricaoRepository extends JpaRepository<Transcricao, UUID> {

    /**
     * Busca a transcrição garantindo que pertença ao usuário autenticado (Prevenção de IDOR).
     */
    Optional<Transcricao> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}