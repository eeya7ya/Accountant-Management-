package com.ams.payment;

import com.ams.config.AppConfig;
import com.stripe.Stripe;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Stripe sandbox adapter.
 *
 * Note: JOD is not supported by Stripe natively as of writing. For real Jordanian
 * card processing you must integrate a local gateway (e.g. MadfooatCom, JoPACC CliQ,
 * Network International) — implement PaymentGateway in that adapter and register it.
 *
 * In the meantime, with payment.stripe.currency=usd or aed, this works against the sandbox.
 */
public class StripeGateway implements PaymentGateway {

    public StripeGateway() {
        Stripe.apiKey = AppConfig.get().s("payment.stripe.secretKey");
    }

    @Override public String name() { return "stripe"; }

    @Override
    public GatewayResult charge(GatewayCharge charge) throws Exception {
        String currency = AppConfig.get().s("payment.stripe.currency", charge.currency).toLowerCase();
        long minor = toMinor(charge.amount, currency);

        PaymentIntentCreateParams.Builder b = PaymentIntentCreateParams.builder()
                .setAmount(minor)
                .setCurrency(currency)
                .setDescription(charge.description)
                .setReceiptEmail(charge.customerEmail)
                .setConfirm(true)
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .setAllowRedirects(PaymentIntentCreateParams.AutomaticPaymentMethods.AllowRedirects.NEVER)
                                .build());
        if (charge.paymentMethodToken != null) b.setPaymentMethod(charge.paymentMethodToken);

        RequestOptions opts = RequestOptions.builder()
                .setIdempotencyKey(charge.idempotencyKey != null ? charge.idempotencyKey : UUID.randomUUID().toString())
                .build();

        PaymentIntent intent = PaymentIntent.create(b.build(), opts);
        boolean ok = "succeeded".equalsIgnoreCase(intent.getStatus());
        return new GatewayResult(ok, intent.getId(), intent.getStatus(), intent.toJson());
    }

    @Override
    public GatewayResult refund(String gatewayTxnId, BigDecimal amount) throws Exception {
        String currency = AppConfig.get().s("payment.stripe.currency", "usd");
        RefundCreateParams.Builder b = RefundCreateParams.builder().setPaymentIntent(gatewayTxnId);
        if (amount != null) b.setAmount(toMinor(amount, currency));
        Refund r = Refund.create(b.build());
        boolean ok = "succeeded".equalsIgnoreCase(r.getStatus());
        return new GatewayResult(ok, r.getId(), r.getStatus(), r.toJson());
    }

    private static long toMinor(BigDecimal amount, String currency) {
        int digits = isZeroDecimal(currency) ? 0 : 2;
        return amount.setScale(digits, RoundingMode.HALF_EVEN).movePointRight(digits).longValueExact();
    }

    private static boolean isZeroDecimal(String c) {
        return switch (c.toLowerCase()) {
            case "jpy","krw","vnd","clp","pyg","rwf","ugx","vuv","xaf","xof","xpf","bif","djf","gnf","kmf","mga" -> true;
            default -> false;
        };
    }
}
