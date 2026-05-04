package com.ams.dao;

import com.ams.domain.Session;
import com.ams.domain.Vendor;

import java.sql.ResultSet;
import java.util.List;

public class VendorDao {

    public static final Sql.RowMapper<Vendor> MAP = (ResultSet rs) -> {
        Vendor v = new Vendor();
        v.id = rs.getLong("id");
        v.tenantId = rs.getLong("tenant_id");
        v.code = rs.getString("code");
        v.name = rs.getString("name");
        v.trn = rs.getString("trn");
        v.contactName = rs.getString("contact_name");
        v.email = rs.getString("email");
        v.phone = rs.getString("phone");
        v.address = rs.getString("address");
        v.city = rs.getString("city");
        v.notes = rs.getString("notes");
        v.openingBalance = rs.getBigDecimal("opening_balance");
        v.active = rs.getBoolean("active");
        return v;
    };

    public List<Vendor> list(String search) {
        long t = Session.tenantId();
        if (search == null || search.isBlank()) {
            return Sql.list("SELECT * FROM vendors WHERE tenant_id=? AND active=true ORDER BY name", MAP, t);
        }
        String like = "%" + search.trim().toLowerCase() + "%";
        return Sql.list(
                "SELECT * FROM vendors WHERE tenant_id=? AND active=true " +
                "AND (LOWER(name) LIKE ? OR LOWER(code) LIKE ?) ORDER BY name",
                MAP, t, like, like);
    }

    public Vendor byId(long id) {
        return Sql.one("SELECT * FROM vendors WHERE id=? AND tenant_id=?", MAP, id, Session.tenantId());
    }

    public long create(Vendor v) {
        return Sql.insertReturningId(
                "INSERT INTO vendors(tenant_id,code,name,trn,contact_name,email,phone,address,city,notes," +
                "opening_balance,active) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                Session.tenantId(), v.code, v.name, v.trn, v.contactName, v.email, v.phone,
                v.address, v.city, v.notes, v.openingBalance, v.active);
    }

    public void update(Vendor v) {
        Sql.update(
                "UPDATE vendors SET code=?, name=?, trn=?, contact_name=?, email=?, phone=?, " +
                "address=?, city=?, notes=?, opening_balance=? WHERE id=? AND tenant_id=?",
                v.code, v.name, v.trn, v.contactName, v.email, v.phone, v.address,
                v.city, v.notes, v.openingBalance, v.id, Session.tenantId());
    }

    public void deactivate(long id) {
        Sql.update("UPDATE vendors SET active=false WHERE id=? AND tenant_id=?", id, Session.tenantId());
    }
}
