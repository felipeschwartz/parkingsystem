package com.github.felipeschwartz.parkingsystem.service.gateway;

import java.time.LocalDateTime;

/**
 * A charge as the provider sees it.
 *
 * @param externalId the provider's id; stored in {@code Payment.reference}
 * @param pixCopyPaste the "copia e cola" code
 * @param pixQrCodeBase64 the QR code image, base64 encoded
 */
public record GatewayCharge(
        String externalId,
        ChargeStatus status,
        String pixCopyPaste,
        String pixQrCodeBase64,
        LocalDateTime expiresAt
) {
}
