package com.ams.service;

import com.ams.dao.BillDao;
import com.ams.domain.Bill;
import com.ams.domain.BillLine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class BillService {

    private final BillDao dao = new BillDao();

    public List<Bill> list() {
        dao.rollOverdue(LocalDate.now());
        return dao.list();
    }

    public Bill byId(long id) { return dao.byId(id); }

    public void save(Bill b) {
        if (b.vendorId == 0) throw new RuntimeException("Vendor is required");
        if (b.number == null || b.number.isBlank()) throw new RuntimeException("Number is required");
        if (b.issueDate == null) b.issueDate = LocalDate.now();
        recompute(b);
        if (b.status == null) b.status = Bill.Status.OPEN;
        if (b.status == Bill.Status.DRAFT) b.status = Bill.Status.OPEN;
        if (b.id == 0) b.id = dao.create(b); else dao.update(b);
    }

    private void recompute(Bill b) {
        BigDecimal subtotal = BigDecimal.ZERO;
        if (b.lines != null) {
            for (BillLine l : b.lines) {
                BigDecimal q = l.quantity == null  ? BigDecimal.ZERO : l.quantity;
                BigDecimal p = l.unitPrice == null ? BigDecimal.ZERO : l.unitPrice;
                BigDecimal lt = q.multiply(p);
                l.lineTotal = lt;
                subtotal = subtotal.add(lt);
            }
        }
        BigDecimal taxPct = b.taxPercent == null ? BigDecimal.ZERO : b.taxPercent;
        BigDecimal tax = subtotal.multiply(taxPct).divide(new BigDecimal("100"), 3, RoundingMode.HALF_EVEN);
        b.subtotal = subtotal;
        b.taxAmount = tax;
        b.total = subtotal.add(tax);
        if (b.paidAmount == null) b.paidAmount = BigDecimal.ZERO;
        if (b.paidAmount.compareTo(b.total) >= 0 && b.total.signum() > 0) b.status = Bill.Status.PAID;
        else if (b.paidAmount.signum() > 0) b.status = Bill.Status.PARTIAL;
        else if (b.status == null || b.status == Bill.Status.DRAFT) b.status = Bill.Status.OPEN;
    }
}
