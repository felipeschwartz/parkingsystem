package com.github.felipeschwartz.parkingsystem.service.gateway;

/**
 * @param eventId unique per notification; used to ignore a notification delivered more than once
 * @param externalId the charge that changed
 */
public record WebhookNotification(String eventId, String externalId) {
}
