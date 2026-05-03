package com.ams.service;

import com.ams.dao.InvoiceDao;
import com.ams.dao.PaymentDao;
import com.ams.domain.Invoice;
import com.ams.domain.InvoiceLine;
import com.ams.domain.Session;
import com.ams.money.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class InvoiceService {

    private final InvoiceDao dao = new InvoiceDao();
    private final PaymentDao paymentDao = new PaymentDao();

    public List<Invoice> list(Long clientId) {
        return dao.findAll(Session.tenantId(), clientId);
    }

    public Invoice byId(long id) { return dao.byId(id); }

    /**
     * Recompute totals from lines using BigDecimal precision.
     * subtotal = sum(qty * unitPrice)
     * taxable = subtotal - discount
     * tax = taxable * (taxPercent / 100)
     * total = taxable + tax
     */
    public void recalc(Invoice inv) {
        Money subtotal = Money.zero();
        for (InvoiceLine l : inv.lines) {
            l.lineTotal = l.unitPrice.multiply(l.quantity, Money.MC)
                    .setScale(3, Money.ROUNDING);
            subtotal = subtotal.plus(Money.of(l.lineTotal));
        }
        Money discount = Money.of(inv.discountAmount == null ? BigDecimal.ZERO : inv.discountAmount);
        Money taxable = subtotal.minus(discount);
        Money tax = taxable.percentOf(inv.taxPercent == null ? BigDecimal.ZERO : inv.taxPercent);
        Money total = taxable.plus(tax);

        inv.subtotal = subtotal.amount();
        inv.taxAmount = tax.amount();
        inv.total = total.amount();
    }

    public Invoice save(Invoice inv) {
        inv.tenantId = Session.tenantId();
        if (inv.createdBy == null) inv.createdBy = Session.userId();
        if (inv.number == null || inv.number.isBlank()) {
            inv.number = nextInvoiceNumber();
        }
        recalc(inv);
        applyStatus(inv);
        dao.save(inv);
        return inv;
    }

    public String nextInvoiceNumber() {
        String yy = String.valueOf(LocalDate.now().getYear()).substring(2);
        long seed = System.currentTimeMillis() % 100000;
        return "INV-" + yy + "-" + String.format("%05d", seed);
    }

    public void applyStatus(Invoice inv) {
        BigDecimal paid = inv.id > 0 ? paymentDao.sumForInvoice(inv.id) : BigDecimal.ZERO;
        if (paid == null) paid = BigDecimal.ZERO;
        inv.paidAmount = paid;
        if (inv.status == Invoice.Status.DRAFT || inv.status == Invoice.Status.VOID) return;
        int cmp = paid.compareTo(inv.total);
        if (cmp >= 0) inv.status = Invoice.Status.PAID;
        else if (paid.signum() > 0) inv.status = Invoice.Status.PARTIAL;
        else if (inv.dueDate != null && inv.dueDate.isBefore(LocalDate.now())) inv.status = Invoice.Status.OVERDUE;
        else inv.status = Invoice.Status.ISSUED;
    }
}
