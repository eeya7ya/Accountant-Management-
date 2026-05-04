package com.ams.domain;

public class ExpenseCategory {
    public long id;
    public long tenantId;
    public String name;
    public boolean active = true;

    public ExpenseCategory() {}
    public ExpenseCategory(long id, String name) { this.id = id; this.name = name; }

    @Override public String toString() { return name == null ? "" : name; }
}
