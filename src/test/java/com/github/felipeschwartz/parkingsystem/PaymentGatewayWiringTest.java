package com.github.felipeschwartz.parkingsystem;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.github.felipeschwartz.parkingsystem.service.gateway.FakePaymentGateway;
import com.github.felipeschwartz.parkingsystem.service.gateway.PaymentGateway;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PaymentGatewayWiringTest {

    @Autowired
    private PaymentGateway gateway;

    @Test
    void theFakeGatewayShouldBeTheDefault() {
        assertInstanceOf(FakePaymentGateway.class, gateway);
    }
}
