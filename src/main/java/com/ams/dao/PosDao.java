package com.ams.dao;

import com.ams.domain.PosTransaction;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

public class PosDao {

    public static final Sql.RowMapper<PosTransaction> MAP = (ResultSet rs) -> {
        PosTransaction t = new PosTransaction();
        t.id = rs.getLong("id");
        t.tenantId = rs.getLong("tenant_id");
        long s = rs.getLong("source_id"); if (!rs.wasNull()) t.sourceId = s;
        t.externalId = rs.getString("external_id");
        t.occurredAt = Sql.odt(rs, "occurred_at");
        t.terminal = rs.getString("terminal");
        t.cashier = rs.getString("cashier");
        int ic = rs.getInt("item_count"); if (!rs.wasNull()) t.itemCount = ic;
        t.subtotal = rs.getBigDecimal("subtotal");
        t.taxAmount = rs.getBigDecimal("tax_amount");
        t.total = rs.getBigDecimal("total");
        t.paymentMethod = rs.getString("payment_method");
        return t;
    };

    public long save(PosTransaction tx) {
        return Sql.tx(c -> {
            long id = Sql.insertReturningId(
                "INSERT INTO pos_transactions(tenant_id,source_id,external_id,occurred_at,terminal,cashier,item_count,subtotal,tax_amount,total,payment_method,raw_payload) " +
                "VALUES(?,?,?,?,?,?,?,?,?,?,?,?::jsonb) " +
                "ON CONFLICT (tenant_id, source_id, external_id) DO UPDATE SET subtotal=EXCLUDED.subtotal RETURNING id",
                tx.tenantId, tx.sourceId, tx.externalId, tx.occurredAt, tx.terminal, tx.cashier,
                tx.itemCount, tx.subtotal, tx.taxAmount, tx.total, tx.paymentMethod, tx.rawPayload);
            int n = 1;
            for (PosTransaction.Item it : tx.items) {
                Sql.update(
                    "INSERT INTO pos_transaction_items(pos_tx_id,line_no,sku,description,quantity,unit_price,line_total) VALUES(?,?,?,?,?,?,?)",
                    id, n++, it.sku, it.description, it.quantity, it.unitPrice, it.lineTotal);
            }
            return id;
        });
    }

    public List<PosTransaction> recent(long tenantId, int limit) {
        return Sql.list("SELECT * FROM pos_transactions WHERE tenant_id=? ORDER BY occurred_at DESC LIMIT " + limit,
                MAP, tenantId);
    }

    public List<PosTransaction> betweenDates(long tenantId, OffsetDateTime from, OffsetDateTime to) {
        return Sql.list(
            "SELECT * FROM pos_transactions WHERE tenant_id=? AND occurred_at >= ? AND occurred_at < ? ORDER BY occurred_at",
            MAP, tenantId, from, to);
    }
}
