package com.ams.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class PosTransaction {
    public long id;
    public long tenantId;
    public Long sourceId;
    public String externalId;
    public OffsetDateTime occurredAt;
    public String terminal;
    public String cashier;
    public Integer itemCount;
    public BigDecimal subtotal = BigDecimal.ZERO;
    public BigDecimal taxAmount = BigDecimal.ZERO;
    public BigDecimal total = BigDecimal.ZERO;
    public String paymentMethod;
    public String rawPayload;
    public List<Item> items = new ArrayList<>();

    public static class Item {
        public int lineNo;
        public String sku;
        public String description;
        public BigDecimal quantity = BigDecimal.ONE;
        public BigDecimal unitPrice = BigDecimal.ZERO;
        public BigDecimal lineTotal = BigDecimal.ZERO;
    }
}
