package com.ams.dao;

import com.ams.domain.Expense;
import com.ams.domain.ExpenseCategory;
import com.ams.domain.Session;

import java.sql.ResultSet;
import java.util.List;

public class ExpenseDao {

    public static final Sql.RowMapper<Expense> MAP = (ResultSet rs) -> {
        Expense e = new Expense();
        e.id = rs.getLong("id");
        e.tenantId = rs.getLong("tenant_id");
        long cat = rs.getLong("category_id"); e.categoryId = rs.wasNull() ? null : cat;
        long ven = rs.getLong("vendor_id");   e.vendorId   = rs.wasNull() ? null : ven;
        e.spentAt = rs.getDate("spent_at") == null ? null : rs.getDate("spent_at").toLocalDate();
        e.amount = rs.getBigDecimal("amount");
        e.currency = rs.getString("currency");
        e.description = rs.getString("description");
        String pm = rs.getString("payment_method");
        e.paymentMethod = pm == null ? Expense.Method.CASH : Expense.Method.valueOf(pm);
        e.reference = rs.getString("reference");
        try { e.categoryName = rs.getString("category_name"); } catch (Exception ignored) {}
        try { e.vendorName   = rs.getString("vendor_name");   } catch (Exception ignored) {}
        return e;
    };

    public static final Sql.RowMapper<ExpenseCategory> CAT = (ResultSet rs) -> {
        ExpenseCategory c = new ExpenseCategory();
        c.id = rs.getLong("id");
        c.tenantId = rs.getLong("tenant_id");
        c.name = rs.getString("name");
        c.active = rs.getBoolean("active");
        return c;
    };

    public List<Expense> list() {
        return Sql.list(
                "SELECT e.*, c.name AS category_name, v.name AS vendor_name " +
                "FROM expenses e " +
                "LEFT JOIN expense_categories c ON c.id=e.category_id " +
                "LEFT JOIN vendors v           ON v.id=e.vendor_id " +
                "WHERE e.tenant_id=? ORDER BY e.spent_at DESC, e.id DESC",
                MAP, Session.tenantId());
    }

    public List<ExpenseCategory> categories() {
        return Sql.list("SELECT * FROM expense_categories WHERE tenant_id=? AND active=true ORDER BY name",
                CAT, Session.tenantId());
    }

    public long create(Expense e) {
        return Sql.insertReturningId(
                "INSERT INTO expenses(tenant_id,category_id,vendor_id,spent_at,amount,currency," +
                "description,payment_method,reference) VALUES(?,?,?,?,?,?,?,?,?)",
                Session.tenantId(), e.categoryId, e.vendorId, e.spentAt, e.amount, e.currency,
                e.description, e.paymentMethod, e.reference);
    }

    public void update(Expense e) {
        Sql.update(
                "UPDATE expenses SET category_id=?, vendor_id=?, spent_at=?, amount=?, currency=?, " +
                "description=?, payment_method=?, reference=? WHERE id=? AND tenant_id=?",
                e.categoryId, e.vendorId, e.spentAt, e.amount, e.currency,
                e.description, e.paymentMethod, e.reference, e.id, Session.tenantId());
    }

    public void delete(long id) {
        Sql.update("DELETE FROM expenses WHERE id=? AND tenant_id=?", id, Session.tenantId());
    }
}
