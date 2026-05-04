package com.ams.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Expense {
    public enum Method { CASH, CARD, BANK_TRANSFER, CHEQUE, OTHER }

    public long id;
    public long tenantId;
    public Long categoryId;
    public Long vendorId;
    public LocalDate spentAt = LocalDate.now();
    public BigDecimal amount = BigDecimal.ZERO;
    public String currency = "JOD";
    public String description;
    public Method paymentMethod = Method.CASH;
    public String reference;
    /** Joined display fields for table rendering. */
    public String categoryName;
    public String vendorName;
}
