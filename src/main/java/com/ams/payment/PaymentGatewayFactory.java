package com.ams.payment;

import com.ams.config.AppConfig;

public final class PaymentGatewayFactory {
    private static volatile PaymentGateway cached;

    private PaymentGatewayFactory() {}

    public static PaymentGateway current() {
        if (cached != null) return cached;
        String mode = AppConfig.get().s("payment.gateway", "none").toLowerCase();
        cached = switch (mode) {
            case "stripe"    -> new StripeGateway();
            case "jordanian" -> new JordanianGateway();
            default          -> new NoopGateway();
        };
        return cached;
    }

    public static void reset() { cached = null; }
}
