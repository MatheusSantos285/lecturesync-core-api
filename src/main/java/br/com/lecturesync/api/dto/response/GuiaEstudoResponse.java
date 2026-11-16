package br.com.lecturesync.api.dto.response;

import br.com.lecturesync.api.domain.enums.DificuldadeFlashcard;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record GuiaEstudoResponse(
        UUID id,
        UUID transcricaoId,
        String tituloAula,
        String disciplina,
        String resumoExecutivo,
        List<TopicoDto> topicosPrincipais,
        List<FlashcardDto> flashcards,
        List<String> actionItems,
        Map<String, Object> metadadosIa,
        OffsetDateTime geradoEm
) {
    public record TopicoDto(
            UUID id,
            Short ordem,
            String titulo,
            String explicacao,
            Integer timestampReferencia
    ) {}

    public record FlashcardDto(
            UUID id,
            String frente,
            String verso,
            DificuldadeFlashcard dificuldade,
            String dica
    ) {}
}