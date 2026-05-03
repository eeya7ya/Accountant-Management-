package com.ams.dao;

import com.ams.domain.Payment;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class PaymentDao {

    public static final Sql.RowMapper<Payment> MAP = (ResultSet rs) -> {
        Payment p = new Payment();
        p.id = rs.getLong("id");
        p.tenantId = rs.getLong("tenant_id");
        p.clientId = rs.getLong("client_id");
        long inv = rs.getLong("invoice_id"); if (!rs.wasNull()) p.invoiceId = inv;
        p.paidAt = Sql.odt(rs, "paid_at");
        p.amount = rs.getBigDecimal("amount");
        p.currency = rs.getString("currency");
        p.method = Payment.Method.valueOf(rs.getString("method"));
        p.reference = rs.getString("reference");
        p.gateway = rs.getString("gateway");
        p.gatewayTxnId = rs.getString("gateway_txn_id");
        p.status = Payment.Status.valueOf(rs.getString("status"));
        p.notes = rs.getString("notes");
        long cb = rs.getLong("created_by"); if (!rs.wasNull()) p.createdBy = cb;
        return p;
    };

    public List<Payment> findAll(long tenantId, Long clientId) {
        if (clientId != null) {
            return Sql.list("SELECT * FROM payments WHERE tenant_id=? AND client_id=? ORDER BY paid_at DESC", MAP, tenantId, clientId);
        }
        return Sql.list("SELECT * FROM payments WHERE tenant_id=? ORDER BY paid_at DESC", MAP, tenantId);
    }

    public List<Payment> forInvoice(long invoiceId) {
        return Sql.list("SELECT * FROM payments WHERE invoice_id=? ORDER BY paid_at DESC", MAP, invoiceId);
    }

    public long create(Payment p) {
        return Sql.insertReturningId(
            "INSERT INTO payments(tenant_id,client_id,invoice_id,paid_at,amount,currency,method,reference,gateway,gateway_txn_id,status,notes,created_by) " +
            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
            p.tenantId, p.clientId, p.invoiceId, p.paidAt, p.amount, p.currency,
            p.method.name(), p.reference, p.gateway, p.gatewayTxnId, p.status.name(),
            p.notes, p.createdBy);
    }

    public BigDecimal sumForInvoice(long invoiceId) {
        return Sql.one("SELECT COALESCE(SUM(amount),0) AS s FROM payments WHERE invoice_id=? AND status='SUCCEEDED'",
                rs -> rs.getBigDecimal("s"), invoiceId);
    }
}
