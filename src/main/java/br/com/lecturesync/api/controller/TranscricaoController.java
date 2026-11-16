package br.com.lecturesync.api.controller;

import br.com.lecturesync.api.dto.request.NovaTranscricaoRequest;
import br.com.lecturesync.api.dto.response.TranscricaoResponse;
import br.com.lecturesync.api.security.UserPrincipal;
import br.com.lecturesync.api.service.TranscricaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/transcricoes", "/api/v1/transcricoes", "/api/v1/lectures"})
@RequiredArgsConstructor
@Tag(name = "2. Transcrições", description = "Ingestão de transcrições de aulas e acionamento do motor de IA")
public class TranscricaoController {

    private final TranscricaoService transcricaoService;

    @PostMapping({"", "/sync"})
    @Operation(summary = "Registra uma transcrição de aula e dispara a geração do Guia de Estudo no serviço Python")
    public ResponseEntity<TranscricaoResponse> criarTranscricao(
            @Valid @RequestBody NovaTranscricaoRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TranscricaoResponse response = transcricaoService.submeterEProcessar(request, userPrincipal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma transcrição específica e o status do processamento na IA")
    public ResponseEntity<TranscricaoResponse> buscarTranscricao(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TranscricaoResponse response = transcricaoService.buscarPorId(id, userPrincipal.getId());
        return ResponseEntity.ok(response);
    }
}