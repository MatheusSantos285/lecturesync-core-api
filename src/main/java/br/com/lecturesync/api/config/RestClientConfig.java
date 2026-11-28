package br.com.lecturesync.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.Executors;

@Configuration
public class RestClientConfig {

    @Value("${lecturesync.ai-worker.base-url:http://localhost:8000}")
    private String aiWorkerBaseUrl;

    @Value("${lecturesync.ai-worker.internal-token:secret-token-from-env}")
    private String internalToken;

    @Value("${lecturesync.ai-worker.timeout-seconds:60}")
    private long timeoutSeconds;

    @Bean
    public RestClient aiWorkerRestClient() {
        // Força HTTP/1.1 para evitar o header "Upgrade: h2c" rejeitado pelo Uvicorn
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .executor(Executors.newVirtualThreadPerTaskExecutor())
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));

        return RestClient.builder()
                .baseUrl(aiWorkerBaseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("X-Internal-Token", internalToken)
                .build();
    }
}