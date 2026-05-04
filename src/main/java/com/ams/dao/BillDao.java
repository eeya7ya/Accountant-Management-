package com.ams.dao;

import com.ams.domain.Bill;
import com.ams.domain.BillLine;
import com.ams.domain.Session;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BillDao {

    public static final Sql.RowMapper<Bill> MAP = (ResultSet rs) -> {
        Bill b = new Bill();
        b.id = rs.getLong("id");
        b.tenantId = rs.getLong("tenant_id");
        b.vendorId = rs.getLong("vendor_id");
        b.number = rs.getString("number");
        b.issueDate = rs.getDate("issue_date") == null ? null : rs.getDate("issue_date").toLocalDate();
        b.dueDate   = rs.getDate("due_date")   == null ? null : rs.getDate("due_date").toLocalDate();
        b.currency = rs.getString("currency");
        b.subtotal = rs.getBigDecimal("subtotal");
        b.taxPercent = rs.getBigDecimal("tax_percent");
        b.taxAmount  = rs.getBigDecimal("tax_amount");
        b.total      = rs.getBigDecimal("total");
        b.paidAmount = rs.getBigDecimal("paid_amount");
        b.status = Bill.Status.valueOf(rs.getString("status"));
        b.notes = rs.getString("notes");
        return b;
    };

    public static final Sql.RowMapper<BillLine> LINE = (ResultSet rs) -> {
        BillLine l = new BillLine();
        l.id = rs.getLong("id");
        l.billId = rs.getLong("bill_id");
        l.lineNo = rs.getInt("line_no");
        l.description = rs.getString("description");
        l.quantity = rs.getBigDecimal("quantity");
        l.unitPrice = rs.getBigDecimal("unit_price");
        l.lineTotal = rs.getBigDecimal("line_total");
        return l;
    };

    public List<Bill> list() {
        return Sql.list("SELECT * FROM bills WHERE tenant_id=? ORDER BY issue_date DESC, id DESC",
                MAP, Session.tenantId());
    }

    public Bill byId(long id) {
        Bill b = Sql.one("SELECT * FROM bills WHERE id=? AND tenant_id=?", MAP, id, Session.tenantId());
        if (b != null) {
            b.lines = new ArrayList<>(Sql.list(
                    "SELECT * FROM bill_lines WHERE bill_id=? ORDER BY line_no", LINE, id));
        }
        return b;
    }

    public long create(Bill b) {
        long id = Sql.insertReturningId(
                "INSERT INTO bills(tenant_id,vendor_id,number,issue_date,due_date,currency," +
                "subtotal,tax_percent,tax_amount,total,paid_amount,status,notes) " +
                "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Session.tenantId(), b.vendorId, b.number, b.issueDate, b.dueDate, b.currency,
                b.subtotal, b.taxPercent, b.taxAmount, b.total, b.paidAmount, b.status, b.notes);
        saveLines(id, b.lines);
        return id;
    }

    public void update(Bill b) {
        Sql.update(
                "UPDATE bills SET vendor_id=?, number=?, issue_date=?, due_date=?, currency=?, " +
                "subtotal=?, tax_percent=?, tax_amount=?, total=?, paid_amount=?, status=?, notes=? " +
                "WHERE id=? AND tenant_id=?",
                b.vendorId, b.number, b.issueDate, b.dueDate, b.currency,
                b.subtotal, b.taxPercent, b.taxAmount, b.total, b.paidAmount, b.status, b.notes,
                b.id, Session.tenantId());
        Sql.update("DELETE FROM bill_lines WHERE bill_id=?", b.id);
        saveLines(b.id, b.lines);
    }

    private void saveLines(long billId, List<BillLine> lines) {
        if (lines == null) return;
        int n = 1;
        for (BillLine l : lines) {
            l.billId = billId;
            l.lineNo = n++;
            BigDecimal qty = l.quantity == null ? BigDecimal.ZERO : l.quantity;
            BigDecimal price = l.unitPrice == null ? BigDecimal.ZERO : l.unitPrice;
            l.lineTotal = qty.multiply(price);
            Sql.insertReturningId(
                    "INSERT INTO bill_lines(bill_id,line_no,description,quantity,unit_price,line_total) " +
                    "VALUES(?,?,?,?,?,?)",
                    l.billId, l.lineNo, l.description, l.quantity, l.unitPrice, l.lineTotal);
        }
    }

    /** Auto-overdue any OPEN/PARTIAL bill past its due date. */
    public void rollOverdue(LocalDate today) {
        Sql.update(
                "UPDATE bills SET status='OVERDUE' WHERE tenant_id=? AND status IN ('OPEN','PARTIAL') " +
                "AND due_date IS NOT NULL AND due_date < ?",
                Session.tenantId(), today);
    }
}
