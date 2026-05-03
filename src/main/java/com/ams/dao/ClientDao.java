package com.ams.dao;

import com.ams.domain.Client;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ClientDao {

    public static final Sql.RowMapper<Client> MAP = (ResultSet rs) -> {
        Client c = new Client();
        c.id = rs.getLong("id");
        c.tenantId = rs.getLong("tenant_id");
        c.code = rs.getString("code");
        c.name = rs.getString("name");
        c.nameAr = rs.getString("name_ar");
        c.trn = rs.getString("trn");
        c.contactName = rs.getString("contact_name");
        c.email = rs.getString("email");
        c.phone = rs.getString("phone");
        c.address = rs.getString("address");
        c.city = rs.getString("city");
        c.notes = rs.getString("notes");
        c.folderPath = rs.getString("folder_path");
        c.openingBalance = rs.getBigDecimal("opening_balance");
        c.active = rs.getBoolean("active");
        return c;
    };

    public Client byId(long id) {
        return Sql.one("SELECT * FROM clients WHERE id=?", MAP, id);
    }

    public List<Client> findAll(long tenantId, String search) {
        if (search == null || search.isBlank()) {
            return Sql.list("SELECT * FROM clients WHERE tenant_id=? AND active=true ORDER BY name", MAP, tenantId);
        }
        String like = "%" + search.toLowerCase() + "%";
        return Sql.list(
            "SELECT * FROM clients WHERE tenant_id=? AND active=true AND " +
            "(LOWER(name) LIKE ? OR LOWER(code) LIKE ? OR LOWER(COALESCE(trn,'')) LIKE ?) " +
            "ORDER BY name",
            MAP, tenantId, like, like, like);
    }

    public long create(Client c) {
        return Sql.insertReturningId(
            "INSERT INTO clients(tenant_id,code,name,name_ar,trn,contact_name,email,phone,address,city,notes,folder_path,opening_balance,active) " +
            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            c.tenantId, c.code, c.name, c.nameAr, c.trn, c.contactName, c.email,
            c.phone, c.address, c.city, c.notes, c.folderPath, c.openingBalance, c.active);
    }

    public void update(Client c) {
        Sql.update(
            "UPDATE clients SET code=?,name=?,name_ar=?,trn=?,contact_name=?,email=?,phone=?,address=?,city=?,notes=?,folder_path=?,opening_balance=?,active=? WHERE id=?",
            c.code, c.name, c.nameAr, c.trn, c.contactName, c.email, c.phone,
            c.address, c.city, c.notes, c.folderPath, c.openingBalance, c.active, c.id);
    }

    public void deactivate(long id) {
        Sql.update("UPDATE clients SET active=false WHERE id=?", id);
    }
}
