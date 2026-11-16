package br.com.lecturesync.api.controller;

import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.dto.request.NovaTranscricaoRequest;
import br.com.lecturesync.api.exception.AiMicroserviceIntegrationException;
import br.com.lecturesync.api.exception.GlobalExceptionHandler;
import br.com.lecturesync.api.security.CustomUserDetailsService;
import br.com.lecturesync.api.security.JwtAuthenticationFilter;
import br.com.lecturesync.api.security.JwtTokenProvider;
import br.com.lecturesync.api.security.UserPrincipal;
import br.com.lecturesync.api.service.TranscricaoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TranscricaoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, TranscricaoControllerTest.SecurityArgResolverConfig.class})
class TranscricaoControllerTest {

    /**
     * Registra explicitamente o AuthenticationPrincipalArgumentResolver no slice WebMvc do Spring Boot 4
     * para que o @AuthenticationPrincipal não seja confundido com um @ModelAttribute.
     */
    @TestConfiguration
    static class SecurityArgResolverConfig implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new AuthenticationPrincipalArgumentResolver());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TranscricaoService transcricaoService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @BeforeEach
    void setUp() {
        Usuario u = Usuario.builder()
                .id(UUID.randomUUID())
                .fullName("Matheus Santos")
                .email("matheus.fsantos@infnet.edu.br")
                .passwordHash("hash")
                .tokenVersion(1)
                .isActive(true)
                .build();
        UserPrincipal userPrincipal = new UserPrincipal(u);

        var auth = new UsernamePasswordAuthenticationToken(
                userPrincipal,
                null,
                userPrincipal.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Deve retornar 400 Bad Request (RFC 7807) quando a transcrição tiver menos de 100 caracteres")
    void deveRetornar400QuandoTranscricaoForMuitoCurta() throws Exception {
        var requestInvalido = new NovaTranscricaoRequest(
                "Aula Curta",
                "Engenharia",
                "pt-BR",
                "Texto muito curto com menos de cem caracteres.",
                null
        );

        mockMvc.perform(post("/api/transcricoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestInvalido)))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Erro de Validação de Dados"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fields.conteudoBruto").exists());
    }

    @Test
    @DisplayName("Deve retornar 502 Bad Gateway no formato ProblemDetail (RFC 7807) quando o motor Python falhar")
    void deveRetornar502ProblemDetailQuandoMotorIaFalhar() throws Exception {
        var requestValido = new NovaTranscricaoRequest(
                "Arquitetura de Microsserviços e Padrão Saga",
                "Engenharia de Software Avançada",
                "pt-BR",
                "Hoje vamos discutir como gerenciar transações distribuídas utilizando o padrão Saga. " +
                        "Existem duas abordagens principais: Coreografia e Orquestração em sistemas distribuídos.",
                null
        );

        when(transcricaoService.submeterEProcessar(any(), any()))
                .thenThrow(new AiMicroserviceIntegrationException(
                        "O microsserviço de processamento de IA excedeu o tempo limite de resposta."
                ));

        mockMvc.perform(post("/api/transcricoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido)))
                .andDo(print())
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.type").value("https://lecturesync.com.br/errors/ai-engine-unavailable"))
                .andExpect(jsonPath("$.title").value("Falha no Motor de Inteligência Artificial"))
                .andExpect(jsonPath("$.status").value(502));
    }
}