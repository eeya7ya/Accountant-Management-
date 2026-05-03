package com.ams.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Invoice {
    public enum Status { DRAFT, ISSUED, PARTIAL, PAID, VOID, OVERDUE }

    public long id;
    public long tenantId;
    public long clientId;
    public String number;
    public LocalDate issueDate = LocalDate.now();
    public LocalDate dueDate;
    public String currency = "JOD";
    public BigDecimal subtotal = BigDecimal.ZERO;
    public BigDecimal discountAmount = BigDecimal.ZERO;
    public BigDecimal taxPercent = new BigDecimal("16.00");
    public BigDecimal taxAmount = BigDecimal.ZERO;
    public BigDecimal total = BigDecimal.ZERO;
    public BigDecimal paidAmount = BigDecimal.ZERO;
    public Status status = Status.DRAFT;
    public String notes;
    public Long createdBy;
    public List<InvoiceLine> lines = new ArrayList<>();
}
