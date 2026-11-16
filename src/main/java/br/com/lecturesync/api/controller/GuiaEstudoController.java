package br.com.lecturesync.api.controller;

import br.com.lecturesync.api.dto.response.GuiaEstudoResponse;
import br.com.lecturesync.api.dto.response.GuiaEstudoResumoResponse;
import br.com.lecturesync.api.security.UserPrincipal;
import br.com.lecturesync.api.service.GuiaEstudoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/guias", "/api/v1/guias", "/api/v1/guides"})
@RequiredArgsConstructor
@Tag(name = "3. Guias de Estudo", description = "Consulta paginada e visualização detalhada dos guias gerados pela IA")
public class GuiaEstudoController {

    private final GuiaEstudoService guiaEstudoService;

    @GetMapping
    @Operation(summary = "Lista com paginação todos os guias de estudo gerados para o estudante autenticado")
    public ResponseEntity<Page<GuiaEstudoResumoResponse>> listarGuias(
            @RequestParam(required = false) String disciplina,
            @PageableDefault(size = 10, page = 0) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        Page<GuiaEstudoResumoResponse> pagina = guiaEstudoService.listarGuiasDoUsuario(
                userPrincipal.getId(),
                disciplina,
                pageable
        );
        return ResponseEntity.ok(pagina);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retorna o conteúdo detalhado de um guia de estudo (resumo executivo, tópicos e flashcards)")
    public ResponseEntity<GuiaEstudoResponse> buscarGuiaDetalhado(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        GuiaEstudoResponse response = guiaEstudoService.buscarGuiaDetalhado(id, userPrincipal.getId());
        return ResponseEntity.ok(response);
    }
}