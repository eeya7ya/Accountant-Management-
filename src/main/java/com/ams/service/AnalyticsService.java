package com.ams.service;

import com.ams.config.Database;
import com.ams.dao.Sql;
import com.ams.domain.Session;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsService {

    public record TimeSeriesPoint(String label, BigDecimal value) {}
    public record ClientRevenue(String name, BigDecimal total) {}
    public record AgingBucket(String label, BigDecimal amount) {}

    public List<TimeSeriesPoint> dailyRevenue(LocalDate from, LocalDate to) {
        long t = Session.tenantId();
        return Sql.list(
            "SELECT issue_date::date AS d, COALESCE(SUM(total),0) AS s " +
            "FROM invoices WHERE tenant_id=? AND status<>'VOID' AND issue_date BETWEEN ? AND ? " +
            "GROUP BY 1 ORDER BY 1",
            rs -> new TimeSeriesPoint(rs.getDate("d").toString(), rs.getBigDecimal("s")),
            t, from, to);
    }

    public List<TimeSeriesPoint> monthlyRevenue(LocalDate from, LocalDate to) {
        long t = Session.tenantId();
        return Sql.list(
            "SELECT to_char(issue_date,'YYYY-MM') AS m, COALESCE(SUM(total),0) AS s " +
            "FROM invoices WHERE tenant_id=? AND status<>'VOID' AND issue_date BETWEEN ? AND ? " +
            "GROUP BY 1 ORDER BY 1",
            rs -> new TimeSeriesPoint(rs.getString("m"), rs.getBigDecimal("s")),
            t, from, to);
    }

    public BigDecimal taxOwed(LocalDate from, LocalDate to) {
        long t = Session.tenantId();
        BigDecimal v = Sql.one(
            "SELECT COALESCE(SUM(tax_amount),0) AS s FROM invoices " +
            "WHERE tenant_id=? AND status<>'VOID' AND issue_date BETWEEN ? AND ?",
            rs -> rs.getBigDecimal("s"), t, from, to);
        return v == null ? BigDecimal.ZERO : v;
    }

    public List<ClientRevenue> topClients(LocalDate from, LocalDate to, int limit) {
        long t = Session.tenantId();
        return Sql.list(
            "SELECT c.name AS n, COALESCE(SUM(i.total),0) AS s FROM invoices i " +
            "JOIN clients c ON c.id = i.client_id " +
            "WHERE i.tenant_id=? AND i.status<>'VOID' AND i.issue_date BETWEEN ? AND ? " +
            "GROUP BY c.name ORDER BY s DESC LIMIT " + limit,
            rs -> new ClientRevenue(rs.getString("n"), rs.getBigDecimal("s")),
            t, from, to);
    }

    public List<AgingBucket> arAging() {
        long t = Session.tenantId();
        return Sql.list(
            "SELECT bucket, SUM(amount) AS amount FROM ( " +
            "  SELECT CASE " +
            "    WHEN due_date IS NULL OR due_date >= CURRENT_DATE THEN 'CURRENT' " +
            "    WHEN CURRENT_DATE - due_date BETWEEN 1 AND 30 THEN '1-30' " +
            "    WHEN CURRENT_DATE - due_date BETWEEN 31 AND 60 THEN '31-60' " +
            "    WHEN CURRENT_DATE - due_date BETWEEN 61 AND 90 THEN '61-90' " +
            "    ELSE '90+' END AS bucket, " +
            "    (total - paid_amount) AS amount " +
            "  FROM invoices WHERE tenant_id=? AND status IN ('ISSUED','PARTIAL','OVERDUE') " +
            ") x GROUP BY bucket",
            rs -> new AgingBucket(rs.getString("bucket"), rs.getBigDecimal("amount")),
            t);
    }
}
