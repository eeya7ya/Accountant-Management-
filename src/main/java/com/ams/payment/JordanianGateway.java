package com.ams.payment;

import java.math.BigDecimal;

/**
 * Placeholder for a local Jordanian acquirer (MadfooatCom, JoPACC CliQ,
 * Network International, etc). Wire in vendor SDK when chosen.
 *
 * Configure with payment.gateway=jordanian in application.properties.
 */
public class JordanianGateway implements PaymentGateway {

    @Override public String name() { return "jordanian"; }

    @Override
    public GatewayResult charge(GatewayCharge charge) {
        return GatewayResult.fail("Jordanian gateway not configured. Implement com.ams.payment.JordanianGateway and set credentials.");
    }

    @Override
    public GatewayResult refund(String gatewayTxnId, BigDecimal amount) {
        return GatewayResult.fail("Jordanian gateway not configured.");
    }
}
