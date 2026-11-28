package br.com.lecturesync.api.service;

import br.com.lecturesync.api.client.AiEngineClient;
import br.com.lecturesync.api.client.dto.PythonAiRequest;
import br.com.lecturesync.api.client.dto.PythonAiResponse;
import br.com.lecturesync.api.domain.entity.GuiaEstudo;
import br.com.lecturesync.api.domain.entity.Transcricao;
import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.domain.enums.StatusProcessamento;
import br.com.lecturesync.api.dto.request.NovaTranscricaoRequest;
import br.com.lecturesync.api.dto.response.TranscricaoResponse;
import br.com.lecturesync.api.exception.AiMicroserviceIntegrationException;
import br.com.lecturesync.api.exception.ResourceNotFoundException;
import br.com.lecturesync.api.repository.GuiaEstudoRepository;
import br.com.lecturesync.api.repository.TranscricaoRepository;
import br.com.lecturesync.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TranscricaoService {

    private final TranscricaoRepository transcricaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final GuiaEstudoRepository guiaEstudoRepository;
    private final GuiaEstudoService guiaEstudoService;
    private final AiEngineClient aiEngineClient;
    private final TransactionTemplate transactionTemplate;

    public TranscricaoResponse submeterEProcessar(NovaTranscricaoRequest request, UUID usuarioId) {
        // Etapa 1: Salva o estado inicial (PROCESSING) no PostgreSQL e libera a conexão do HikariCP
        Transcricao transcricaoInicial = transactionTemplate.execute(status -> {
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));

            Transcricao nova = Transcricao.builder()
                    .usuario(usuario)
                    .title(request.tituloAula().trim())
                    .rawContent(request.conteudoBruto())
                    .languageCode(request.idioma())
                    .status(StatusProcessamento.PROCESSING)
                    .build();

            return transcricaoRepository.save(nova);
        });

        // Etapa 2: Monta o contrato para o FastAPI e realiza a chamada HTTP em Virtual Thread
        PythonAiRequest aiRequest = new PythonAiRequest(
                transcricaoInicial.getId(),
                request.disciplina(),
                transcricaoInicial.getLanguageCode(),
                transcricaoInicial.getRawContent(),
                "gemini-3.5-flash-lite",
                PythonAiRequest.ChunkingConfigDto.padrao()
        );

        try {
            PythonAiResponse aiResponse = aiEngineClient.solicitarProcessamento(aiRequest);

            // Etapa 3: Persiste o Guia de Estudo consolidado e atualiza status para COMPLETED
            GuiaEstudo guiaGerado = transactionTemplate.execute(status -> {
                Transcricao transcricaoGerenciada = transcricaoRepository.findById(transcricaoInicial.getId())
                        .orElseThrow();
                Usuario usuarioGerenciado = usuarioRepository.getReferenceById(usuarioId);

                GuiaEstudo guia = guiaEstudoService.criarGuiaAPartirDaIa(
                        transcricaoGerenciada,
                        usuarioGerenciado,
                        request.disciplina(),
                        aiResponse
                );

                transcricaoGerenciada.setStatus(StatusProcessamento.COMPLETED);
                transcricaoRepository.save(transcricaoGerenciada);
                return guia;
            });

            return new TranscricaoResponse(
                    transcricaoInicial.getId(),
                    transcricaoInicial.getTitle(),
                    request.disciplina(),
                    StatusProcessamento.COMPLETED.name(),
                    guiaGerado.getId(),
                    transcricaoInicial.getCreatedAt()
            );

        } catch (AiMicroserviceIntegrationException ex) {
            // Em caso de falha no motor Python, marca a transcrição como FAILED antes de propagar o erro 502
            transactionTemplate.executeWithoutResult(status ->
                    transcricaoRepository.findById(transcricaoInicial.getId()).ifPresent(t -> {
                        t.setStatus(StatusProcessamento.FAILED);
                        transcricaoRepository.save(t);
                    })
            );
            throw ex;
        }
    }

    public TranscricaoResponse buscarPorId(UUID transcricaoId, UUID usuarioId) {
        Transcricao transcricao = transcricaoRepository.findByIdAndUsuarioId(transcricaoId, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Transcrição não encontrada para o ID: " + transcricaoId));

        GuiaEstudo guia = guiaEstudoRepository
                .findFirstByTranscricaoIdOrderByCreatedAtDesc(transcricao.getId())
                .orElse(null);

        String disciplina = (guia != null && guia.getAiMetadata().get("disciplina") instanceof String d)
                ? d
                : "Geral";

        return new TranscricaoResponse(
                transcricao.getId(),
                transcricao.getTitle(),
                disciplina,
                transcricao.getStatus().name(),
                guia != null ? guia.getId() : null,
                transcricao.getCreatedAt()
        );
    }
}