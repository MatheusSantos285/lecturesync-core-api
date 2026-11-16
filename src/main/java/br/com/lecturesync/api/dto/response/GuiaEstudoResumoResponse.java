package br.com.lecturesync.api.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record GuiaEstudoResumoResponse(
        UUID id,
        UUID transcricaoId,
        String tituloAula,
        String disciplina,
        String resumoCurto,
        int totalFlashcards,
        int totalQuestoesQuiz,
        OffsetDateTime geradoEm
) {}