package com.ams.dao;

import com.ams.domain.Invoice;
import com.ams.domain.InvoiceLine;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class InvoiceDao {

    public static final Sql.RowMapper<Invoice> MAP = (ResultSet rs) -> {
        Invoice i = new Invoice();
        i.id = rs.getLong("id");
        i.tenantId = rs.getLong("tenant_id");
        i.clientId = rs.getLong("client_id");
        i.number = rs.getString("number");
        Date d1 = rs.getDate("issue_date"); if (d1 != null) i.issueDate = d1.toLocalDate();
        Date d2 = rs.getDate("due_date"); if (d2 != null) i.dueDate = d2.toLocalDate();
        i.currency = rs.getString("currency");
        i.subtotal = rs.getBigDecimal("subtotal");
        i.discountAmount = rs.getBigDecimal("discount_amount");
        i.taxPercent = rs.getBigDecimal("tax_percent");
        i.taxAmount = rs.getBigDecimal("tax_amount");
        i.total = rs.getBigDecimal("total");
        i.paidAmount = rs.getBigDecimal("paid_amount");
        i.status = Invoice.Status.valueOf(rs.getString("status"));
        i.notes = rs.getString("notes");
        long cb = rs.getLong("created_by"); if (!rs.wasNull()) i.createdBy = cb;
        return i;
    };

    public static final Sql.RowMapper<InvoiceLine> LINE_MAP = (ResultSet rs) -> {
        InvoiceLine l = new InvoiceLine();
        l.id = rs.getLong("id");
        l.invoiceId = rs.getLong("invoice_id");
        l.lineNo = rs.getInt("line_no");
        l.description = rs.getString("description");
        l.quantity = rs.getBigDecimal("quantity");
        l.unitPrice = rs.getBigDecimal("unit_price");
        l.lineTotal = rs.getBigDecimal("line_total");
        return l;
    };

    public Invoice byId(long id) {
        Invoice inv = Sql.one("SELECT * FROM invoices WHERE id=?", MAP, id);
        if (inv != null) inv.lines = linesFor(id);
        return inv;
    }

    public List<InvoiceLine> linesFor(long invoiceId) {
        return Sql.list("SELECT * FROM invoice_lines WHERE invoice_id=? ORDER BY line_no", LINE_MAP, invoiceId);
    }

    public List<Invoice> findAll(long tenantId, Long clientId) {
        if (clientId != null) {
            return Sql.list("SELECT * FROM invoices WHERE tenant_id=? AND client_id=? ORDER BY issue_date DESC, id DESC",
                    MAP, tenantId, clientId);
        }
        return Sql.list("SELECT * FROM invoices WHERE tenant_id=? ORDER BY issue_date DESC, id DESC", MAP, tenantId);
    }

    public long save(Invoice inv) {
        return Sql.tx(c -> {
            try {
                long invId;
                if (inv.id == 0) {
                    invId = Sql.insertReturningId(
                        "INSERT INTO invoices(tenant_id,client_id,number,issue_date,due_date,currency,subtotal,discount_amount,tax_percent,tax_amount,total,paid_amount,status,notes,created_by) " +
                        "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        inv.tenantId, inv.clientId, inv.number, inv.issueDate, inv.dueDate, inv.currency,
                        inv.subtotal, inv.discountAmount, inv.taxPercent, inv.taxAmount, inv.total,
                        inv.paidAmount, inv.status.name(), inv.notes, inv.createdBy);
                    inv.id = invId;
                } else {
                    invId = inv.id;
                    Sql.update(
                        "UPDATE invoices SET client_id=?,number=?,issue_date=?,due_date=?,currency=?,subtotal=?,discount_amount=?,tax_percent=?,tax_amount=?,total=?,paid_amount=?,status=?,notes=? WHERE id=?",
                        inv.clientId, inv.number, inv.issueDate, inv.dueDate, inv.currency,
                        inv.subtotal, inv.discountAmount, inv.taxPercent, inv.taxAmount, inv.total,
                        inv.paidAmount, inv.status.name(), inv.notes, inv.id);
                    Sql.update("DELETE FROM invoice_lines WHERE invoice_id=?", invId);
                }
                int n = 1;
                for (InvoiceLine l : inv.lines) {
                    l.lineNo = n++;
                    l.invoiceId = invId;
                    Sql.update(
                        "INSERT INTO invoice_lines(invoice_id,line_no,description,quantity,unit_price,line_total) VALUES(?,?,?,?,?,?)",
                        invId, l.lineNo, l.description, l.quantity, l.unitPrice, l.lineTotal);
                }
                return invId;
            } catch (Exception e) { throw new RuntimeException(e); }
        });
    }

    public void updatePaidAmount(long invoiceId, java.math.BigDecimal paid, Invoice.Status status) {
        Sql.update("UPDATE invoices SET paid_amount=?, status=? WHERE id=?", paid, status.name(), invoiceId);
    }
}
