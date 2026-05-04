package com.ams.domain;

import java.math.BigDecimal;

public class Tenant {
    public long id;
    public String name;
    public String trn;
    public String country = "JO";
    public String currency = "JOD";
    public String locale = "en";
    public BigDecimal gstPercent = new BigDecimal("16.00");
    public String address;
    public String phone;
    public String email;
    public boolean active = true;
    /** MM-DD, e.g. "01-01" for January 1. */
    public String financialYearStart = "01-01";
    public String logoPath;
    public boolean setupCompleted = false;
}
