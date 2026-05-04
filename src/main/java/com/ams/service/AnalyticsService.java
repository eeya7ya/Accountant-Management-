package com.ams.service;

import com.ams.dao.Sql;
import com.ams.domain.Session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AnalyticsService {

    public record TimeSeriesPoint(String label, BigDecimal value) {}
    public record ClientRevenue(String name, BigDecimal total) {}
    public record AgingBucket(String label, BigDecimal amount) {}
    public record CashFlowPoint(String label, BigDecimal incoming, BigDecimal outgoing) {
        public BigDecimal profit() { return incoming.subtract(outgoing); }
    }
    public record OpenOverdue(BigDecimal open, BigDecimal overdue) {
        public BigDecimal total() { return open.add(overdue); }
    }
    public record CategoryAmount(String label, BigDecimal amount) {}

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

    /** Open vs. overdue receivables (amount still due on customer invoices). */
    public OpenOverdue receivables() {
        long t = Session.tenantId();
        BigDecimal open = nz(Sql.one(
            "SELECT COALESCE(SUM(total - paid_amount),0) FROM invoices " +
            "WHERE tenant_id=? AND status IN ('ISSUED','PARTIAL') " +
            "AND (due_date IS NULL OR due_date >= CURRENT_DATE)",
            rs -> rs.getBigDecimal(1), t));
        BigDecimal overdue = nz(Sql.one(
            "SELECT COALESCE(SUM(total - paid_amount),0) FROM invoices " +
            "WHERE tenant_id=? AND status IN ('ISSUED','PARTIAL','OVERDUE') " +
            "AND due_date IS NOT NULL AND due_date < CURRENT_DATE",
            rs -> rs.getBigDecimal(1), t));
        return new OpenOverdue(open, overdue);
    }

    /** Open vs. overdue payables (amount still due on vendor bills). */
    public OpenOverdue payables() {
        long t = Session.tenantId();
        BigDecimal open = nz(Sql.one(
            "SELECT COALESCE(SUM(total - paid_amount),0) FROM bills " +
            "WHERE tenant_id=? AND status IN ('OPEN','PARTIAL') " +
            "AND (due_date IS NULL OR due_date >= CURRENT_DATE)",
            rs -> rs.getBigDecimal(1), t));
        BigDecimal overdue = nz(Sql.one(
            "SELECT COALESCE(SUM(total - paid_amount),0) FROM bills " +
            "WHERE tenant_id=? AND status IN ('OPEN','PARTIAL','OVERDUE') " +
            "AND due_date IS NOT NULL AND due_date < CURRENT_DATE",
            rs -> rs.getBigDecimal(1), t));
        return new OpenOverdue(open, overdue);
    }

    /** Monthly cash flow: incoming = customer payments, outgoing = expenses. */
    public List<CashFlowPoint> monthlyCashFlow(LocalDate from, LocalDate to) {
        long t = Session.tenantId();
        return Sql.list(
            "WITH months AS ( " +
            "  SELECT to_char(d,'YYYY-MM') AS m FROM generate_series(?::date, ?::date, '1 month') d " +
            "), " +
            "in_q AS ( " +
            "  SELECT to_char(paid_at,'YYYY-MM') AS m, COALESCE(SUM(amount),0) AS s " +
            "  FROM payments WHERE tenant_id=? AND status='SUCCEEDED' AND paid_at::date BETWEEN ? AND ? " +
            "  GROUP BY 1 " +
            "), " +
            "out_q AS ( " +
            "  SELECT to_char(spent_at,'YYYY-MM') AS m, COALESCE(SUM(amount),0) AS s " +
            "  FROM expenses WHERE tenant_id=? AND spent_at BETWEEN ? AND ? " +
            "  GROUP BY 1 " +
            ") " +
            "SELECT m.m AS label, COALESCE(in_q.s,0) AS incoming, COALESCE(out_q.s,0) AS outgoing " +
            "FROM months m LEFT JOIN in_q ON in_q.m=m.m LEFT JOIN out_q ON out_q.m=m.m " +
            "ORDER BY m.m",
            rs -> new CashFlowPoint(
                    rs.getString("label"),
                    rs.getBigDecimal("incoming"),
                    rs.getBigDecimal("outgoing")),
            from.withDayOfMonth(1), to, t, from, to, t, from, to);
    }

    /** Profit & loss snapshot for a date range. */
    public record ProfitLoss(BigDecimal income, BigDecimal expenses) {
        public BigDecimal profit() { return income.subtract(expenses); }
    }

    public ProfitLoss profitLoss(LocalDate from, LocalDate to) {
        long t = Session.tenantId();
        BigDecimal income = nz(Sql.one(
            "SELECT COALESCE(SUM(total),0) FROM invoices " +
            "WHERE tenant_id=? AND status<>'VOID' AND issue_date BETWEEN ? AND ?",
            rs -> rs.getBigDecimal(1), t, from, to));
        BigDecimal exp = nz(Sql.one(
            "SELECT COALESCE(SUM(amount),0) FROM expenses " +
            "WHERE tenant_id=? AND spent_at BETWEEN ? AND ?",
            rs -> rs.getBigDecimal(1), t, from, to));
        return new ProfitLoss(income, exp);
    }

    public List<CategoryAmount> expensesByCategory(LocalDate from, LocalDate to, int limit) {
        long t = Session.tenantId();
        return Sql.list(
            "SELECT COALESCE(c.name,'(uncategorized)') AS n, COALESCE(SUM(e.amount),0) AS s " +
            "FROM expenses e LEFT JOIN expense_categories c ON c.id=e.category_id " +
            "WHERE e.tenant_id=? AND e.spent_at BETWEEN ? AND ? " +
            "GROUP BY 1 ORDER BY s DESC LIMIT " + limit,
            rs -> new CategoryAmount(rs.getString("n"), rs.getBigDecimal("s")),
            t, from, to);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
