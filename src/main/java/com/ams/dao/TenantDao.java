package com.ams.dao;

import com.ams.domain.Tenant;

import java.sql.ResultSet;
import java.util.List;

public class TenantDao {

    public static final Sql.RowMapper<Tenant> MAP = (ResultSet rs) -> {
        Tenant t = new Tenant();
        t.id = rs.getLong("id");
        t.name = rs.getString("name");
        t.trn = rs.getString("trn");
        t.country = rs.getString("country");
        t.currency = rs.getString("currency");
        t.locale = rs.getString("locale");
        t.gstPercent = rs.getBigDecimal("gst_percent");
        t.address = rs.getString("address");
        t.phone = rs.getString("phone");
        t.email = rs.getString("email");
        t.active = rs.getBoolean("active");
        t.financialYearStart = rs.getString("financial_year_start");
        t.logoPath = rs.getString("logo_path");
        t.setupCompleted = rs.getBoolean("setup_completed");
        return t;
    };

    public Tenant byId(long id) {
        return Sql.one("SELECT * FROM tenants WHERE id=?", MAP, id);
    }

    public List<Tenant> all() {
        return Sql.list("SELECT * FROM tenants WHERE active=true ORDER BY name", MAP);
    }

    public long create(Tenant t) {
        return Sql.insertReturningId(
            "INSERT INTO tenants(name,trn,country,currency,locale,gst_percent,address,phone,email,active," +
            "financial_year_start,logo_path,setup_completed) " +
            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
            t.name, t.trn, t.country, t.currency, t.locale,
            t.gstPercent, t.address, t.phone, t.email, t.active,
            t.financialYearStart, t.logoPath, t.setupCompleted);
    }

    public void update(Tenant t) {
        Sql.update(
            "UPDATE tenants SET name=?, trn=?, country=?, currency=?, locale=?, gst_percent=?, " +
            "address=?, phone=?, email=?, financial_year_start=?, logo_path=?, setup_completed=? " +
            "WHERE id=?",
            t.name, t.trn, t.country, t.currency, t.locale, t.gstPercent,
            t.address, t.phone, t.email, t.financialYearStart, t.logoPath, t.setupCompleted,
            t.id);
    }

    public void markSetupCompleted(long id) {
        Sql.update("UPDATE tenants SET setup_completed=true WHERE id=?", id);
    }
}
