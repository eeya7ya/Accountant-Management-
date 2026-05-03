package com.ams.payment;

import java.math.BigDecimal;

/**
 * Provider-neutral charge request. The UI never handles raw PAN.
 * For Stripe: pass `paymentMethodToken` from Stripe Elements / mobile SDK.
 * For other gateways: adapt as needed.
 */
public final class GatewayCharge {
    public BigDecimal amount;
    public String currency = "JOD";
    public String description;
    public String customerEmail;
    public String paymentMethodToken;
    public String idempotencyKey;

    public GatewayCharge withAmount(BigDecimal a) { this.amount = a; return this; }
    public GatewayCharge withCurrency(String c) { this.currency = c; return this; }
    public GatewayCharge withDescription(String d) { this.description = d; return this; }
    public GatewayCharge withEmail(String e) { this.customerEmail = e; return this; }
    public GatewayCharge withToken(String t) { this.paymentMethodToken = t; return this; }
    public GatewayCharge withIdempotencyKey(String k) { this.idempotencyKey = k; return this; }
}
