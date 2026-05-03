package com.ams.domain;

import java.math.BigDecimal;

public class InvoiceLine {
    public long id;
    public long invoiceId;
    public int lineNo;
    public String description;
    public BigDecimal quantity = BigDecimal.ONE;
    public BigDecimal unitPrice = BigDecimal.ZERO;
    public BigDecimal lineTotal = BigDecimal.ZERO;
}
