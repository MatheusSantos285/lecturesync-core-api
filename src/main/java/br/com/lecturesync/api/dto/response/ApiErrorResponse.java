package br.com.lecturesync.api.dto.response;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Map;

public record ApiErrorResponse(
        URI type,
        String title,
        int status,
        String detail,
        URI instance,
        OffsetDateTime timestamp,
        Map<String, String> fields
) {}