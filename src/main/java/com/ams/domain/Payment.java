package com.ams.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Payment {
    public enum Method { CASH, CARD, BANK_TRANSFER, CHEQUE, OTHER }
    public enum Status { PENDING, SUCCEEDED, FAILED, REFUNDED }

    public long id;
    public long tenantId;
    public long clientId;
    public Long invoiceId;
    public OffsetDateTime paidAt = OffsetDateTime.now();
    public BigDecimal amount = BigDecimal.ZERO;
    public String currency = "JOD";
    public Method method = Method.CASH;
    public String reference;
    public String gateway;
    public String gatewayTxnId;
    public Status status = Status.SUCCEEDED;
    public String notes;
    public Long createdBy;
}
