package com.github.felipeschwartz.parkingsystem.service.gateway;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FakePaymentGatewayTest {

    private final FakePaymentGateway gateway = new FakePaymentGateway("secret");

    private PixChargeRequest request(String key, String amount) {
        return new PixChargeRequest(key, "payment-1", new BigDecimal(amount), "Parking", "driver@example.com",
                Duration.ofMinutes(30));
    }

    private Map<String, String> signed(String body) {
        return Map.of(FakePaymentGateway.SIGNATURE_HEADER, gateway.signature(body));
    }

    @Test
    void createShouldReturnAPendingChargeWithPixData() {
        GatewayCharge charge = gateway.createPixCharge(request("payment-1", "20.00"));

        assertEquals(ChargeStatus.PENDING, charge.status());
        assertNotNull(charge.externalId());
        assertTrue(charge.pixCopyPaste().contains(charge.externalId()));
        assertNotNull(charge.pixQrCodeBase64());
        assertTrue(charge.expiresAt().isAfter(LocalDateTime.now().plusMinutes(29)));
    }

    @Test
    void createShouldBeIdempotentPerKey() {
        GatewayCharge first = gateway.createPixCharge(request("payment-1", "20.00"));
        GatewayCharge retry = gateway.createPixCharge(request("payment-1", "20.00"));
        GatewayCharge other = gateway.createPixCharge(request("payment-2", "20.00"));

        assertEquals(first, retry);
        assertNotEquals(first.externalId(), other.externalId());
    }

    @Test
    void findShouldReflectWhatHappenedToTheCharge() {
        String id = gateway.createPixCharge(request("payment-1", "20.00")).externalId();

        gateway.approve(id);
        assertEquals(ChargeStatus.APPROVED, gateway.findCharge(id).status());
        gateway.refund(id);
        assertEquals(ChargeStatus.REFUNDED, gateway.findCharge(id).status());
    }

    @Test
    void simulatedOutcomesShouldMapToTheirStatuses() {
        String a = gateway.createPixCharge(request("a", "1.00")).externalId();
        String b = gateway.createPixCharge(request("b", "1.00")).externalId();

        assertEquals(ChargeStatus.REJECTED, gateway.reject(a).status());
        assertEquals(ChargeStatus.EXPIRED, gateway.expire(b).status());
    }

    @Test
    void findShouldRejectAnUnknownCharge() {
        assertThrows(IllegalArgumentException.class, () -> gateway.findCharge("nope"));
        assertThrows(IllegalArgumentException.class, () -> gateway.findCharge(null));
    }

    @Test
    void requestShouldRejectInvalidValues() {
        Duration ttl = Duration.ofMinutes(5);
        assertThrows(IllegalArgumentException.class, () -> new PixChargeRequest(" ", "r", BigDecimal.TEN, "d", "e", ttl));
        assertThrows(IllegalArgumentException.class, () -> new PixChargeRequest("k", "r", BigDecimal.ZERO, "d", "e", ttl));
        assertThrows(IllegalArgumentException.class, () -> new PixChargeRequest("k", "r", null, "d", "e", ttl));
        assertThrows(IllegalArgumentException.class, () -> new PixChargeRequest("k", "r", BigDecimal.TEN, "d", "e", Duration.ZERO));
    }

    @Test
    void parseWebhookShouldAcceptAGenuineSignature() {
        String body = "eventId=evt-1&externalId=fake-7";

        WebhookNotification notification = gateway.parseWebhook(signed(body), body);

        assertEquals(new WebhookNotification("evt-1", "fake-7"), notification);
    }

    @Test
    void parseWebhookShouldMatchTheHeaderNameIgnoringCase() {
        String body = "eventId=evt-1&externalId=fake-7";

        assertDoesNotThrow(() -> gateway.parseWebhook(Map.of("X-Signature", gateway.signature(body)), body));
    }

    @Test
    void parseWebhookShouldRejectAMissingSignature() {
        assertThrows(InvalidWebhookException.class, () -> gateway.parseWebhook(Map.of(), "eventId=1&externalId=2"));
        assertThrows(InvalidWebhookException.class, () -> gateway.parseWebhook(null, "eventId=1&externalId=2"));
    }

    @Test
    void parseWebhookShouldRejectABodyThatWasTamperedWith() {
        Map<String, String> headers = signed("eventId=evt-1&externalId=fake-7");

        assertThrows(InvalidWebhookException.class,
                () -> gateway.parseWebhook(headers, "eventId=evt-1&externalId=fake-8"));
    }

    @Test
    void parseWebhookShouldRejectASignatureMadeWithAnotherSecret() {
        String body = "eventId=evt-1&externalId=fake-7";
        Map<String, String> forged = Map.of("x-signature", new FakePaymentGateway("other").signature(body));

        assertThrows(InvalidWebhookException.class, () -> gateway.parseWebhook(forged, body));
    }

    @Test
    void parseWebhookShouldRejectABodyWithoutTheRequiredFields() {
        String body = "eventId=evt-1";

        assertThrows(InvalidWebhookException.class, () -> gateway.parseWebhook(signed(body), body));
    }

    @Test
    void aBlankSecretShouldBeRefused() {
        assertThrows(IllegalArgumentException.class, () -> new FakePaymentGateway(" "));
    }
}
