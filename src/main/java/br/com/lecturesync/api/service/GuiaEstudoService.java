package br.com.lecturesync.api.service;

import br.com.lecturesync.api.client.dto.PythonAiResponse;
import br.com.lecturesync.api.domain.entity.Flashcard;
import br.com.lecturesync.api.domain.entity.GuiaEstudo;
import br.com.lecturesync.api.domain.entity.KeyTopic;
import br.com.lecturesync.api.domain.entity.Transcricao;
import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.domain.enums.DificuldadeFlashcard;
import br.com.lecturesync.api.dto.response.GuiaEstudoResponse;
import br.com.lecturesync.api.dto.response.GuiaEstudoResumoResponse;
import br.com.lecturesync.api.exception.ResourceNotFoundException;
import br.com.lecturesync.api.repository.GuiaEstudoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GuiaEstudoService {

    private final GuiaEstudoRepository guiaEstudoRepository;

    @Transactional
    public GuiaEstudo criarGuiaAPartirDaIa(
            Transcricao transcricao,
            Usuario usuario,
            String disciplina,
            PythonAiResponse aiResponse
    ) {
        var dados = aiResponse.data();
        var telemetria = aiResponse.telemetry();

        // Monta o JSONB ai_metadata combinando telemetria do Gemini, disciplina e action_items
        Map<String, Object> aiMetadata = new HashMap<>();
        aiMetadata.put("disciplina", disciplina);
        if (telemetria != null) {
            aiMetadata.put("modeloUtilizado", telemetria.modelUsed());
            aiMetadata.put("tempoProcessamentoMs", telemetria.processingTimeMs());
            aiMetadata.put("totalChunksProcessados", telemetria.totalChunksProcessed());
            aiMetadata.put("totalInputTokens", telemetria.totalInputTokens());
            aiMetadata.put("totalOutputTokens", telemetria.totalOutputTokens());
        }
        if (dados.actionItems() != null) {
            aiMetadata.put("actionItems", dados.actionItems());
        }

        GuiaEstudo guia = GuiaEstudo.builder()
                .transcricao(transcricao)
                .usuario(usuario)
                .title(transcricao.getTitle())
                .executiveSummary(dados.executiveSummary())
                .aiMetadata(aiMetadata)
                .build();

        // Mapeia os Tópicos (KeyTopics) preservando a ordem cronológica dos chunks
        if (dados.topics() != null) {
            short ordem = 1;
            for (var topicoIa : dados.topics()) {
                KeyTopic keyTopic = KeyTopic.builder()
                        .topicOrder(ordem++)
                        .title(topicoIa.title())
                        .explanation(construirExplicacaoTopico(topicoIa))
                        .build();
                guia.adicionarKeyTopic(keyTopic);
            }
        }

        // Mapeia as Study Questions do Gemini para Flashcards
        if (dados.studyQuestions() != null) {
            for (var questaoIa : dados.studyQuestions()) {
                Flashcard flashcard = Flashcard.builder()
                        .frontQuestion(questaoIa.question())
                        .backAnswer(questaoIa.answer())
                        .difficulty(mapearDificuldade(questaoIa.difficulty()))
                        .build();
                guia.adicionarFlashcard(flashcard);
            }
        }

        return guiaEstudoRepository.save(guia);
    }

    @Transactional(readOnly = true)
    public Page<GuiaEstudoResumoResponse> listarGuiasDoUsuario(
            UUID usuarioId,
            String filtroDisciplinaOuTitulo,
            Pageable pageable
    ) {
        Page<GuiaEstudo> pagina = (filtroDisciplinaOuTitulo == null || filtroDisciplinaOuTitulo.isBlank())
                ? guiaEstudoRepository.findAllByUsuarioIdOrderByCreatedAtDesc(usuarioId, pageable)
                : guiaEstudoRepository.findAllByUsuarioIdAndTermo(
                    usuarioId,
                    filtroDisciplinaOuTitulo.trim(),
                    pageable
        );

        return pagina.map(guia -> {
            String disciplina = extrairDisciplina(guia.getAiMetadata());
            String resumoCurto = truncarResumo(guia.getExecutiveSummary(), 180);
            int totalFlashcards = guia.getFlashcards() != null ? guia.getFlashcards().size() : 0;

            return new GuiaEstudoResumoResponse(
                    guia.getId(),
                    guia.getTranscricao().getId(),
                    guia.getTitle(),
                    disciplina,
                    resumoCurto,
                    totalFlashcards,
                    totalFlashcards,
                    guia.getCreatedAt()
            );
        });
    }

    @Transactional(readOnly = true)
    public GuiaEstudoResponse buscarGuiaDetalhado(UUID guiaId, UUID usuarioId) {
        GuiaEstudo guia = guiaEstudoRepository.findByIdAndUsuarioId(guiaId, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Guia de estudo não encontrado para o ID: " + guiaId));

        List<GuiaEstudoResponse.TopicoDto> topicos = guia.getKeyTopics().stream()
                .map(t -> new GuiaEstudoResponse.TopicoDto(
                        t.getId(),
                        t.getTopicOrder(),
                        t.getTitle(),
                        t.getExplanation(),
                        t.getReferenceTimestamp()
                ))
                .toList();

        List<GuiaEstudoResponse.FlashcardDto> flashcards = guia.getFlashcards().stream()
                .map(f -> new GuiaEstudoResponse.FlashcardDto(
                        f.getId(),
                        f.getFrontQuestion(),
                        f.getBackAnswer(),
                        f.getDifficulty(),
                        f.getHint()
                ))
                .toList();

        return new GuiaEstudoResponse(
                guia.getId(),
                guia.getTranscricao().getId(),
                guia.getTitle(),
                extrairDisciplina(guia.getAiMetadata()),
                guia.getExecutiveSummary(),
                topicos,
                flashcards,
                extrairActionItems(guia.getAiMetadata()),
                guia.getAiMetadata(),
                guia.getCreatedAt()
        );
    }

    private String construirExplicacaoTopico(PythonAiResponse.TopicExtractionDto topicoIa) {
        StringBuilder sb = new StringBuilder(topicoIa.summary());
        if (topicoIa.keyConcepts() != null && !topicoIa.keyConcepts().isEmpty()) {
            sb.append("\n\n**Conceitos-chave:** ").append(String.join(", ", topicoIa.keyConcepts()));
        }
        if (topicoIa.codeOrFormulas() != null && !topicoIa.codeOrFormulas().isEmpty()) {
            sb.append("\n\n**Fórmulas / Código:**\n").append(String.join("\n", topicoIa.codeOrFormulas()));
        }
        return sb.toString();
    }

    private DificuldadeFlashcard mapearDificuldade(String difficulty) {
        if (difficulty == null) return DificuldadeFlashcard.MEDIUM;
        return switch (difficulty.toUpperCase()) {
            case "BASIC", "EASY" -> DificuldadeFlashcard.EASY;
            case "ADVANCED", "HARD" -> DificuldadeFlashcard.HARD;
            default -> DificuldadeFlashcard.MEDIUM;
        };
    }

    private String extrairDisciplina(Map<String, Object> metadata) {
        if (metadata != null && metadata.get("disciplina") instanceof String d) {
            return d;
        }
        return "Geral";
    }

    @SuppressWarnings("unchecked")
    private List<String> extrairActionItems(Map<String, Object> metadata) {
        if (metadata != null && metadata.get("actionItems") instanceof List<?> list) {
            return (List<String>) list;
        }
        return Collections.emptyList();
    }

    private String truncarResumo(String texto, int maxChars) {
        if (texto == null || texto.length() <= maxChars) return texto;
        return texto.substring(0, maxChars).trim() + "...";
    }
}