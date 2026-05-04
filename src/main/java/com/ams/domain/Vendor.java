package com.ams.domain;

import java.math.BigDecimal;

public class Vendor {
    public long id;
    public long tenantId;
    public String code;
    public String name;
    public String trn;
    public String contactName;
    public String email;
    public String phone;
    public String address;
    public String city;
    public String notes;
    public BigDecimal openingBalance = BigDecimal.ZERO;
    public boolean active = true;
}
