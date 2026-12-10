package com.github.felipeschwartz.parkingsystem.service.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory stand-in for the provider, for tests and local development. It keeps charges in a map, hands out
 * ids, and signs and verifies webhooks the way a real provider does (HMAC-SHA256 of the raw body, hex encoded, in
 * the {@code x-signature} header), so the webhook code path can be exercised without network access.
 *
 * <p>The webhook body is form encoded: {@code eventId=evt-1&externalId=fake-1}. Use {@link #approve},
 * {@link #reject}, {@link #expire} and {@link #refund} to simulate what the payer or the provider does, and
 * {@link #signature(String)} to sign a body.
 *
 * <p>Active unless {@code payment.gateway.provider} is set to something else.
 */
@Component
@ConditionalOnProperty(name = "payment.gateway.provider", havingValue = "fake", matchIfMissing = true)
public class FakePaymentGateway implements PaymentGateway {

    public static final String SIGNATURE_HEADER = "x-signature";

    private final String webhookSecret;
    private final AtomicLong sequence = new AtomicLong();
    private final Map<String, GatewayCharge> chargesById = new ConcurrentHashMap<>();
    private final Map<String, String> idByIdempotencyKey = new ConcurrentHashMap<>();

    public FakePaymentGateway(@Value("${payment.gateway.fake.webhook-secret:fake-webhook-secret}") String webhookSecret) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new IllegalArgumentException("payment.gateway.fake.webhook-secret must not be blank.");
        }
        this.webhookSecret = webhookSecret;
    }

    @Override
    public GatewayCharge createPixCharge(PixChargeRequest request) {
        String id = idByIdempotencyKey.computeIfAbsent(request.idempotencyKey(), key -> {
            long n = sequence.incrementAndGet();
            String externalId = "fake-" + n;
            chargesById.put(externalId, new GatewayCharge(
                    externalId,
                    ChargeStatus.PENDING,
                    "00020126FAKEPIX" + externalId + "5204000053039865406" + request.amount().toPlainString(),
                    "RkFLRS1RUi1DT0RF",
                    LocalDateTime.now().plus(request.ttl())));
            return externalId;
        });
        return chargesById.get(id);
    }

    @Override
    public GatewayCharge findCharge(String externalId) {
        GatewayCharge charge = externalId == null ? null : chargesById.get(externalId);
        if (charge == null) {
            throw new IllegalArgumentException("Unknown charge: " + externalId);
        }
        return charge;
    }

    @Override
    public WebhookNotification parseWebhook(Map<String, String> headers, String rawBody) {
        String received = header(headers, SIGNATURE_HEADER);
        if (received == null || rawBody == null) {
            throw new InvalidWebhookException("Missing webhook signature.");
        }
        byte[] expected = signature(rawBody).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, received.trim().toLowerCase().getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidWebhookException("Invalid webhook signature.");
        }
        Map<String, String> fields = form(rawBody);
        String eventId = fields.get("eventId");
        String externalId = fields.get("externalId");
        if (eventId == null || eventId.isBlank() || externalId == null || externalId.isBlank()) {
            throw new InvalidWebhookException("Webhook body needs eventId and externalId.");
        }
        return new WebhookNotification(eventId, externalId);
    }

    /** The signature a genuine provider would send for this body. */
    public String signature(String rawBody) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public GatewayCharge approve(String externalId) {
        return moveTo(externalId, ChargeStatus.APPROVED);
    }

    public GatewayCharge reject(String externalId) {
        return moveTo(externalId, ChargeStatus.REJECTED);
    }

    public GatewayCharge expire(String externalId) {
        return moveTo(externalId, ChargeStatus.EXPIRED);
    }

    public GatewayCharge refund(String externalId) {
        return moveTo(externalId, ChargeStatus.REFUNDED);
    }

    private GatewayCharge moveTo(String externalId, ChargeStatus status) {
        GatewayCharge current = findCharge(externalId);
        GatewayCharge updated = new GatewayCharge(current.externalId(), status, current.pixCopyPaste(),
                current.pixQrCodeBase64(), current.expiresAt());
        chargesById.put(externalId, updated);
        return updated;
    }

    private static String header(Map<String, String> headers, String name) {
        if (headers == null) {
            return null;
        }
        return headers.entrySet().stream()
                .filter(e -> e.getKey() != null && e.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private static Map<String, String> form(String body) {
        Map<String, String> fields = new HashMap<>();
        for (String pair : body.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                fields.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return fields;
    }
}
