package com.github.felipeschwartz.parkingsystem.model.dto;

import com.github.felipeschwartz.parkingsystem.service.gateway.ChargeStatus;

import java.io.Serializable;
import java.time.LocalDateTime;

/** What the client needs to show a Pix payment: the copy-and-paste code and the QR code. */
public record PixChargeDTO(
        Long paymentId,
        String externalId,
        ChargeStatus status,
        String pixCopyPaste,
        String pixQrCodeBase64,
        LocalDateTime expiresAt
) implements Serializable {
}
