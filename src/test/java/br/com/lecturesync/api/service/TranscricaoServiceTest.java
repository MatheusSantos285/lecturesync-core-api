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
import br.com.lecturesync.api.repository.GuiaEstudoRepository;
import br.com.lecturesync.api.repository.TranscricaoRepository;
import br.com.lecturesync.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TranscricaoServiceTest {

    @Mock
    private TranscricaoRepository transcricaoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private GuiaEstudoRepository guiaEstudoRepository;

    @Mock
    private GuiaEstudoService guiaEstudoService;

    @Mock
    private AiEngineClient aiEngineClient;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private TranscricaoService transcricaoService;

    private UUID usuarioId;
    private UUID transcricaoId;
    private Usuario usuarioMock;
    private NovaTranscricaoRequest requestValido;

    @BeforeEach
    void setUp() {
        usuarioId = UUID.randomUUID();
        transcricaoId = UUID.randomUUID();
        usuarioMock = Usuario.builder().id(usuarioId).email("aluno@infnet.edu.br").build();

        requestValido = new NovaTranscricaoRequest(
                "Arquitetura de Microsserviços e Padrão Saga",
                "Engenharia de Software Avançada",
                "pt-BR",
                "Hoje vamos discutir como gerenciar transações distribuídas utilizando o padrão Saga. " +
                        "Existem duas abordagens principais: Coreografia e Orquestração em sistemas distribuídos.",
                null
        );
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("Deve salvar transcrição como PROCESSING, acionar IA Python e atualizar para COMPLETED")
    void deveProcessarTranscricaoComSucesso() {
        when(transactionTemplate.execute(any(TransactionCallback.class)))
                .thenAnswer(inv -> ((TransactionCallback<?>) inv.getArgument(0)).doInTransaction(mock(TransactionStatus.class)));

        Transcricao transcricaoSalva = Transcricao.builder()
                .id(transcricaoId)
                .usuario(usuarioMock)
                .title(requestValido.tituloAula())
                .rawContent(requestValido.conteudoBruto())
                .languageCode("pt-BR")
                .status(StatusProcessamento.PROCESSING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuarioMock));
        when(transcricaoRepository.save(any(Transcricao.class))).thenReturn(transcricaoSalva);
        when(transcricaoRepository.findById(transcricaoId)).thenReturn(Optional.of(transcricaoSalva));
        when(usuarioRepository.getReferenceById(usuarioId)).thenReturn(usuarioMock);

        PythonAiResponse aiResponseMock = new PythonAiResponse(
                transcricaoId,
                "COMPLETED",
                new PythonAiResponse.ConsolidatedLectureDataDto("Resumo da aula", List.of(), List.of(), List.of()),
                new PythonAiResponse.ProcessingTelemetryDto(2, 3000, 800, 2450.0, "gemini-2.5-flash")
        );
        when(aiEngineClient.solicitarProcessamento(any(PythonAiRequest.class))).thenReturn(aiResponseMock);

        UUID guiaId = UUID.randomUUID();
        GuiaEstudo guiaMock = GuiaEstudo.builder().id(guiaId).build();
        when(guiaEstudoService.criarGuiaAPartirDaIa(any(), any(), any(), any())).thenReturn(guiaMock);

        TranscricaoResponse response = transcricaoService.submeterEProcessar(requestValido, usuarioId);

        assertThat(response.id()).isEqualTo(transcricaoId);
        assertThat(response.status()).isEqualTo(StatusProcessamento.COMPLETED.name());
        assertThat(response.guiaEstudoId()).isEqualTo(guiaId);
        assertThat(transcricaoSalva.getStatus()).isEqualTo(StatusProcessamento.COMPLETED);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("Deve atualizar status da transcrição para FAILED quando o microsserviço Python falhar")
    void deveMarcarTranscricaoComoFailedQuandoIaFalhar() {
        when(transactionTemplate.execute(any(TransactionCallback.class)))
                .thenAnswer(inv -> ((TransactionCallback<?>) inv.getArgument(0)).doInTransaction(mock(TransactionStatus.class)));

        doAnswer(inv -> {
            Consumer<TransactionStatus> consumer = inv.getArgument(0);
            consumer.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        Transcricao transcricaoSalva = Transcricao.builder()
                .id(transcricaoId)
                .usuario(usuarioMock)
                .title(requestValido.tituloAula())
                .rawContent(requestValido.conteudoBruto())
                .languageCode("pt-BR")
                .status(StatusProcessamento.PROCESSING)
                .build();

        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuarioMock));
        when(transcricaoRepository.save(any(Transcricao.class))).thenReturn(transcricaoSalva);
        when(transcricaoRepository.findById(transcricaoId)).thenReturn(Optional.of(transcricaoSalva));

        when(aiEngineClient.solicitarProcessamento(any(PythonAiRequest.class)))
                .thenThrow(new AiMicroserviceIntegrationException("Timeout no Worker Python"));

        assertThatThrownBy(() -> transcricaoService.submeterEProcessar(requestValido, usuarioId))
                .isInstanceOf(AiMicroserviceIntegrationException.class);

        assertThat(transcricaoSalva.getStatus()).isEqualTo(StatusProcessamento.FAILED);
    }
}