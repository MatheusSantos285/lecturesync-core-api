package br.com.lecturesync.api.security;

import br.com.lecturesync.api.domain.entity.Usuario;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final String ISSUER = "lecturesync-api";

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(SECRET, ISSUER, 3600L);
    }

    @Test
    @DisplayName("Deve gerar um token JWT válido contendo UUID, email, roles e tokenVersion nas claims")
    void deveGerarEValidarTokenComSucesso() {
        UUID userId = UUID.randomUUID();
        Usuario usuario = Usuario.builder()
                .id(userId)
                .fullName("Matheus Santos")
                .email("matheus.alves.santos@al.infnet.edu.br")
                .passwordHash("$2a$12$hash")
                .tokenVersion(2)
                .isActive(true)
                .build();

        UserPrincipal principal = new UserPrincipal(usuario);

        String token = jwtTokenProvider.gerarToken(principal);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validarToken(token)).isTrue();
        assertThat(jwtTokenProvider.extrairUsuarioId(token)).isEqualTo(userId);

        Claims claims = jwtTokenProvider.extrairClaims(token);
        assertThat(claims.getIssuer()).isEqualTo(ISSUER);
        assertThat(claims.get("email", String.class)).isEqualTo("matheus.alves.santos@al.infnet.edu.br");
        assertThat(claims.get("tokenVersion", Integer.class)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deve rejeitar token adulterado ou malformado")
    void deveRejeitarTokenInvalido() {
        assertThat(jwtTokenProvider.validarToken("token.invalido.adulterado")).isFalse();
    }
}