package com.ams.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Bill {
    public enum Status { DRAFT, OPEN, PARTIAL, PAID, VOID, OVERDUE }

    public long id;
    public long tenantId;
    public long vendorId;
    public String number;
    public LocalDate issueDate;
    public LocalDate dueDate;
    public String currency = "JOD";
    public BigDecimal subtotal = BigDecimal.ZERO;
    public BigDecimal taxPercent = new BigDecimal("16.00");
    public BigDecimal taxAmount = BigDecimal.ZERO;
    public BigDecimal total = BigDecimal.ZERO;
    public BigDecimal paidAmount = BigDecimal.ZERO;
    public Status status = Status.DRAFT;
    public String notes;
    public List<BillLine> lines = new ArrayList<>();
}
