package com.github.felipeschwartz.parkingsystem.service.gateway;

/** The webhook could not be authenticated or understood; the caller should answer 401/400 and do nothing else. */
public class InvalidWebhookException extends RuntimeException {
    public InvalidWebhookException(String message) {
        super(message);
    }
}
