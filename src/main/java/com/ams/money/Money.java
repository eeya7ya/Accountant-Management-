package com.ams.money;

import com.ams.config.AppConfig;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/**
 * Immutable money type backed by BigDecimal. Designed for JOD (3 fils),
 * supports arbitrary currencies, banker's rounding, and high precision math.
 *
 * Never use double for monetary values.
 */
public final class Money implements Comparable<Money> {

    public static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;
    public static final MathContext MC = new MathContext(34, ROUNDING);

    private final BigDecimal amount;
    private final String currency;
    private final int scale;

    private Money(BigDecimal amount, String currency, int scale) {
        this.currency = Objects.requireNonNull(currency);
        this.scale = scale;
        this.amount = amount.setScale(scale, ROUNDING);
    }

    public static Money zero() {
        return of(BigDecimal.ZERO);
    }

    public static Money of(BigDecimal amount) {
        AppConfig c = AppConfig.get();
        return of(amount, c.s("app.currency", "JOD"),
                c.i("app.currency.fractionDigits", 3));
    }

    public static Money of(BigDecimal amount, String currency, int scale) {
        return new Money(amount, currency, scale);
    }

    public static Money of(String amount) { return of(new BigDecimal(amount)); }
    public static Money of(double amount) { return of(BigDecimal.valueOf(amount)); }

    public BigDecimal amount() { return amount; }
    public String currency() { return currency; }
    public int scale() { return scale; }

    public Money plus(Money o) { check(o); return new Money(amount.add(o.amount, MC), currency, scale); }
    public Money minus(Money o) { check(o); return new Money(amount.subtract(o.amount, MC), currency, scale); }
    public Money times(BigDecimal qty) { return new Money(amount.multiply(qty, MC), currency, scale); }
    public Money times(long qty) { return times(BigDecimal.valueOf(qty)); }
    public Money percentOf(BigDecimal percent) {
        return new Money(amount.multiply(percent, MC).divide(new BigDecimal(100), MC), currency, scale);
    }
    public Money negated() { return new Money(amount.negate(), currency, scale); }
    public boolean isZero() { return amount.signum() == 0; }
    public boolean isPositive() { return amount.signum() > 0; }
    public boolean isNegative() { return amount.signum() < 0; }

    private void check(Money o) {
        if (!currency.equals(o.currency))
            throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + o.currency);
    }

    @Override public int compareTo(Money o) { check(o); return amount.compareTo(o.amount); }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Money m)) return false;
        return scale == m.scale && currency.equals(m.currency) && amount.compareTo(m.amount) == 0;
    }

    @Override public int hashCode() { return Objects.hash(amount.stripTrailingZeros(), currency); }

    @Override public String toString() { return amount.toPlainString() + " " + currency; }

    public String formatted(Locale locale) {
        try {
            NumberFormat nf = NumberFormat.getCurrencyInstance(locale);
            nf.setCurrency(Currency.getInstance(currency));
            nf.setMinimumFractionDigits(scale);
            nf.setMaximumFractionDigits(scale);
            return nf.format(amount);
        } catch (Exception e) {
            return amount.toPlainString() + " " + currency;
        }
    }
}
