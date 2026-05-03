package com.ams.payment;

/**
 * Abstraction for any card-payment provider.
 * Implementations: StripeGateway (sandbox), JordanianGateway (placeholder), NoopGateway.
 *
 * To wire a new provider: implement this interface, register it in PaymentGatewayFactory.
 */
public interface PaymentGateway {
    String name();
    GatewayResult charge(GatewayCharge charge) throws Exception;
    GatewayResult refund(String gatewayTxnId, java.math.BigDecimal amount) throws Exception;
}
