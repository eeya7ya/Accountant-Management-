package com.ams.payment;

import java.math.BigDecimal;
import java.util.UUID;

public class NoopGateway implements PaymentGateway {
    @Override public String name() { return "none"; }

    @Override public GatewayResult charge(GatewayCharge charge) {
        return GatewayResult.ok("noop_" + UUID.randomUUID(), "Recorded without external gateway");
    }

    @Override public GatewayResult refund(String gatewayTxnId, BigDecimal amount) {
        return GatewayResult.ok("noop_refund_" + UUID.randomUUID(), "Refund recorded");
    }
}
