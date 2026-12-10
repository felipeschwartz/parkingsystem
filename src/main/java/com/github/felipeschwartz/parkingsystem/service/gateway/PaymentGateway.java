package com.github.felipeschwartz.parkingsystem.service.gateway;

import java.util.Map;

/**
 * What the system needs from an external payment provider (Mercado Pago, in production).
 *
 * <p>The flow mirrors how the real providers work: a charge is created and its Pix data is shown to the payer;
 * later the provider calls our webhook with only the id of the charge that changed, and we ask the provider for
 * its current state with {@link #findCharge(String)} instead of trusting the notification body.
 */
public interface PaymentGateway {

    /**
     * Creates a Pix charge. Calling it again with the same {@link PixChargeRequest#idempotencyKey()} must return
     * the charge that already exists instead of creating a second one.
     */
    GatewayCharge createPixCharge(PixChargeRequest request);

    /** Reads the current state of a charge from the provider. */
    GatewayCharge findCharge(String externalId);

    /**
     * Authenticates a webhook call and extracts what it announces. Header names are matched case-insensitively.
     *
     * @param headers the HTTP headers of the call
     * @param rawBody the body exactly as received: signatures are computed over the raw bytes
     * @throws InvalidWebhookException when the signature is missing, wrong, or the body cannot be understood
     */
    WebhookNotification parseWebhook(Map<String, String> headers, String rawBody);
}
