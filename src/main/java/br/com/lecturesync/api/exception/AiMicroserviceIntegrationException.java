package br.com.lecturesync.api.exception;

public class AiMicroserviceIntegrationException extends RuntimeException {
    public AiMicroserviceIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }

    public AiMicroserviceIntegrationException(String message) {
        super(message);
    }
}