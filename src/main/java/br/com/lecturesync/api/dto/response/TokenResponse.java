package br.com.lecturesync.api.dto.response;

import br.com.lecturesync.api.domain.enums.Role;

import java.util.UUID;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UsuarioResumoDto usuario
) {
    public record UsuarioResumoDto(
            UUID id,
            String nome,
            String email,
            Role role
    ) {}
}