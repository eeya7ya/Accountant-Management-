package com.ams.domain;

import java.math.BigDecimal;

public class Item {
    public enum Type { GOODS, SERVICE }

    public long id;
    public long tenantId;
    public String sku;
    public String name;
    public String description;
    public Type type = Type.GOODS;
    public String unit;
    public BigDecimal salePrice = BigDecimal.ZERO;
    public BigDecimal purchasePrice = BigDecimal.ZERO;
    public BigDecimal taxPercent = new BigDecimal("16.00");
    public boolean active = true;
}
