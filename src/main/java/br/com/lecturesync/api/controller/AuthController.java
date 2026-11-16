package br.com.lecturesync.api.controller;

import br.com.lecturesync.api.dto.request.LoginRequest;
import br.com.lecturesync.api.dto.request.RegistroUsuarioRequest;
import br.com.lecturesync.api.dto.response.TokenResponse;
import br.com.lecturesync.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/auth", "/api/v1/auth"})
@RequiredArgsConstructor
@Tag(name = "1. Autenticação", description = "Endpoints públicos para registro e login stateless via JWT")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Cadastra um novo estudante e retorna o token JWT")
    public ResponseEntity<TokenResponse> registrar(@Valid @RequestBody RegistroUsuarioRequest request) {
        TokenResponse response = authService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica credenciais de estudante e retorna o token JWT")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse response = authService.autenticar(request);
        return ResponseEntity.ok(response);
    }
}