package br.com.lecturesync.api.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TranscricaoResponse(
        UUID id,
        String tituloAula,
        String disciplina,
        String status,
        UUID guiaEstudoId,
        OffsetDateTime criadoEm
) {}