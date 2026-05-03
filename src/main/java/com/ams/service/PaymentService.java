package com.ams.service;

import com.ams.dao.InvoiceDao;
import com.ams.dao.PaymentDao;
import com.ams.domain.Invoice;
import com.ams.domain.Payment;
import com.ams.domain.Session;
import com.ams.payment.GatewayCharge;
import com.ams.payment.GatewayResult;
import com.ams.payment.PaymentGateway;
import com.ams.payment.PaymentGatewayFactory;

import java.math.BigDecimal;
import java.util.List;

public class PaymentService {

    private final PaymentDao dao = new PaymentDao();
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final InvoiceService invoiceService = new InvoiceService();

    public List<Payment> list(Long clientId) { return dao.findAll(Session.tenantId(), clientId); }

    public Payment recordCash(long clientId, Long invoiceId, BigDecimal amount, String reference, String notes) {
        Payment p = base(clientId, invoiceId, amount);
        p.method = Payment.Method.CASH;
        p.reference = reference;
        p.notes = notes;
        return persist(p);
    }

    public Payment recordBankTransfer(long clientId, Long invoiceId, BigDecimal amount, String reference, String notes) {
        Payment p = base(clientId, invoiceId, amount);
        p.method = Payment.Method.BANK_TRANSFER;
        p.reference = reference;
        p.notes = notes;
        return persist(p);
    }

    /** Charge a card via the configured gateway. Returns the persisted Payment regardless of outcome. */
    public Payment chargeCard(long clientId, Long invoiceId, BigDecimal amount, GatewayCharge charge) {
        PaymentGateway gw = PaymentGatewayFactory.current();
        Payment p = base(clientId, invoiceId, amount);
        p.method = Payment.Method.CARD;
        p.gateway = gw.name();
        p.status = Payment.Status.PENDING;
        try {
            GatewayResult res = gw.charge(charge.withAmount(amount));
            p.gatewayTxnId = res.id();
            p.status = res.success() ? Payment.Status.SUCCEEDED : Payment.Status.FAILED;
            p.notes = res.message();
        } catch (Exception e) {
            p.status = Payment.Status.FAILED;
            p.notes = e.getMessage();
        }
        return persist(p);
    }

    private Payment base(long clientId, Long invoiceId, BigDecimal amount) {
        Payment p = new Payment();
        p.tenantId = Session.tenantId();
        p.createdBy = Session.userId();
        p.clientId = clientId;
        p.invoiceId = invoiceId;
        p.amount = amount;
        return p;
    }

    private Payment persist(Payment p) {
        p.id = dao.create(p);
        if (p.invoiceId != null && p.status == Payment.Status.SUCCEEDED) {
            Invoice inv = invoiceDao.byId(p.invoiceId);
            if (inv != null) {
                inv.paidAmount = dao.sumForInvoice(inv.id);
                invoiceService.applyStatus(inv);
                invoiceDao.updatePaidAmount(inv.id, inv.paidAmount, inv.status);
            }
        }
        return p;
    }
}
