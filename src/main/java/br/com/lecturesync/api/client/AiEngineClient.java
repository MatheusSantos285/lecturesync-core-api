package br.com.lecturesync.api.client;

import br.com.lecturesync.api.client.dto.PythonAiRequest;
import br.com.lecturesync.api.client.dto.PythonAiResponse;
import br.com.lecturesync.api.exception.AiMicroserviceIntegrationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiEngineClient {

    private static final String PROCESS_TRANSCRIPTION_URI = "/internal/v1/transcriptions/process";

    private final RestClient aiWorkerRestClient;

    public PythonAiResponse solicitarProcessamento(PythonAiRequest payload) {
        log.info("Enviando transcrição [lecture_id={}] para processamento no AI Worker Python...", payload.lectureId());

        try {
            PythonAiResponse response = aiWorkerRestClient.post()
                    .uri(PROCESS_TRANSCRIPTION_URI)
                    .body(payload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        String responseBody = StreamUtils.copyToString(res.getBody(), StandardCharsets.UTF_8);
                        log.error("AI Worker retornou erro [status={}, lecture_id={}]. Body: {}",
                                res.getStatusCode(),
                                payload.lectureId(),
                                responseBody);

                        throw new AiMicroserviceIntegrationException(
                                "O motor de IA retornou status HTTP " + res.getStatusCode() +
                                        " ao processar a aula " + payload.lectureId()
                        );
                    })
                    .body(PythonAiResponse.class);

            if (response == null || response.data() == null) {
                throw new AiMicroserviceIntegrationException(
                        "O microsserviço de IA retornou um payload vazio para a aula " + payload.lectureId()
                );
            }

            log.info("Transcrição [lecture_id={}] processada com sucesso em {} ms ({} chunks).",
                    payload.lectureId(),
                    response.telemetry() != null ? response.telemetry().processingTimeMs() : 0,
                    response.telemetry() != null ? response.telemetry().totalChunksProcessed() : 0
            );
            return response;

        } catch (RestClientException ex) {
            throw new AiMicroserviceIntegrationException(
                    "O microsserviço de processamento de IA excedeu o tempo limite de resposta ou está indisponível. " +
                            "A transcrição foi salva e poderá ser reprocessada.",
                    ex
            );
        }
    }
}