package br.com.lecturesync.api.service;

import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.domain.enums.Role;
import br.com.lecturesync.api.dto.request.RegistroUsuarioRequest;
import br.com.lecturesync.api.dto.response.TokenResponse;
import br.com.lecturesync.api.exception.BusinessRuleException;
import br.com.lecturesync.api.repository.UsuarioRepository;
import br.com.lecturesync.api.security.JwtTokenProvider;
import br.com.lecturesync.api.security.UserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Deve registrar novo estudante, aplicar hash na senha e retornar TokenResponse")
    void deveRegistrarNovoEstudanteComSucesso() {
        var request = new RegistroUsuarioRequest("Carlos Eduardo", "aluno@universidade.edu.br", "StrongPassword@2026");
        UUID geradoId = UUID.randomUUID();

        when(usuarioRepository.existsByEmailIgnoreCase(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.senha())).thenReturn("$2a$12$hashedPassword");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setId(geradoId);
            return u;
        });
        when(jwtTokenProvider.gerarToken(any(UserPrincipal.class))).thenReturn("jwt-token-mock");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(3600L);

        TokenResponse response = authService.registrar(request);

        assertThat(response.accessToken()).isEqualTo("jwt-token-mock");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.usuario().id()).isEqualTo(geradoId);
        assertThat(response.usuario().role()).isEqualTo(Role.ROLE_STUDENT);
        verify(usuarioRepository, times(1)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve lançar BusinessRuleException ao tentar registrar e-mail duplicado")
    void deveBloquearEmailDuplicado() {
        var request = new RegistroUsuarioRequest("Carlos Eduardo", "duplicado@universidade.edu.br", "StrongPassword@2026");
        when(usuarioRepository.existsByEmailIgnoreCase(request.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Já existe uma conta cadastrada");

        verify(usuarioRepository, never()).save(any());
    }
}