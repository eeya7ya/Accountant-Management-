package com.ams.dao;

import com.ams.domain.Tenant;

import java.sql.ResultSet;
import java.sql.SQLException;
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
            "INSERT INTO tenants(name,trn,country,currency,locale,gst_percent,address,phone,email,active) " +
            "VALUES(?,?,?,?,?,?,?,?,?,?)",
            t.name, t.trn, t.country, t.currency, t.locale,
            t.gstPercent, t.address, t.phone, t.email, t.active);
    }

    public void update(Tenant t) {
        Sql.update(
            "UPDATE tenants SET name=?, trn=?, country=?, currency=?, gst_percent=? WHERE id=?",
            t.name, t.trn, t.country, t.currency, t.gstPercent, t.id);
    }
}
