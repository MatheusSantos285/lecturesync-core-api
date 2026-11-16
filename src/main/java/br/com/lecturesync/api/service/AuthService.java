package br.com.lecturesync.api.service;

import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.domain.enums.Role;
import br.com.lecturesync.api.dto.request.LoginRequest;
import br.com.lecturesync.api.dto.request.RegistroUsuarioRequest;
import br.com.lecturesync.api.dto.response.TokenResponse;
import br.com.lecturesync.api.exception.BusinessRuleException;
import br.com.lecturesync.api.repository.UsuarioRepository;
import br.com.lecturesync.api.security.JwtTokenProvider;
import br.com.lecturesync.api.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public TokenResponse registrar(RegistroUsuarioRequest request) {
        if (usuarioRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("Já existe uma conta cadastrada com o e-mail informado.");
        }

        Usuario novoUsuario = Usuario.builder()
                .fullName(request.nome().trim())
                .email(request.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.senha()))
                .tokenVersion(1)
                .isActive(true)
                .build();

        Usuario salvo = usuarioRepository.save(novoUsuario);
        UserPrincipal principal = new UserPrincipal(salvo);

        return construirTokenResponse(principal);
    }

    @Transactional(readOnly = true)
    public TokenResponse autenticar(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(),
                        request.senha()
                )
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return construirTokenResponse(principal);
    }

    private TokenResponse construirTokenResponse(UserPrincipal principal) {
        String accessToken = jwtTokenProvider.gerarToken(principal);

        return new TokenResponse(
                accessToken,
                "Bearer",
                jwtTokenProvider.getExpirationSeconds(),
                new TokenResponse.UsuarioResumoDto(
                        principal.getId(),
                        principal.getFullName(),
                        principal.getEmail(),
                        Role.ROLE_STUDENT
                )
        );
    }
}