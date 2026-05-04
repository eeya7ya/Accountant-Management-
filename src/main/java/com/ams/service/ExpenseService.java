package com.ams.service;

import com.ams.dao.ExpenseDao;
import com.ams.domain.Expense;
import com.ams.domain.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ExpenseService {

    private final ExpenseDao dao = new ExpenseDao();

    public List<Expense> list() { return dao.list(); }
    public List<ExpenseCategory> categories() { return dao.categories(); }

    public void save(Expense e) {
        if (e.amount == null || e.amount.signum() <= 0)
            throw new RuntimeException("Amount must be positive");
        if (e.spentAt == null) e.spentAt = LocalDate.now();
        if (e.currency == null || e.currency.isBlank()) e.currency = "JOD";
        if (e.id == 0) e.id = dao.create(e); else dao.update(e);
    }

    public void delete(long id) { dao.delete(id); }
}
