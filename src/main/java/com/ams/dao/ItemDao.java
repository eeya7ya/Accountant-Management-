package com.ams.dao;

import com.ams.domain.Item;
import com.ams.domain.Session;

import java.sql.ResultSet;
import java.util.List;

public class ItemDao {

    public static final Sql.RowMapper<Item> MAP = (ResultSet rs) -> {
        Item i = new Item();
        i.id = rs.getLong("id");
        i.tenantId = rs.getLong("tenant_id");
        i.sku = rs.getString("sku");
        i.name = rs.getString("name");
        i.description = rs.getString("description");
        String t = rs.getString("type");
        i.type = t == null ? Item.Type.GOODS : Item.Type.valueOf(t);
        i.unit = rs.getString("unit");
        i.salePrice = rs.getBigDecimal("sale_price");
        i.purchasePrice = rs.getBigDecimal("purchase_price");
        i.taxPercent = rs.getBigDecimal("tax_percent");
        i.active = rs.getBoolean("active");
        return i;
    };

    public List<Item> list(String search) {
        long t = Session.tenantId();
        if (search == null || search.isBlank()) {
            return Sql.list("SELECT * FROM items WHERE tenant_id=? AND active=true ORDER BY name", MAP, t);
        }
        String like = "%" + search.trim().toLowerCase() + "%";
        return Sql.list(
                "SELECT * FROM items WHERE tenant_id=? AND active=true " +
                "AND (LOWER(name) LIKE ? OR LOWER(COALESCE(sku,'')) LIKE ?) ORDER BY name",
                MAP, t, like, like);
    }

    public long create(Item i) {
        return Sql.insertReturningId(
                "INSERT INTO items(tenant_id,sku,name,description,type,unit,sale_price,purchase_price,tax_percent,active) " +
                "VALUES(?,?,?,?,?,?,?,?,?,?)",
                Session.tenantId(), i.sku, i.name, i.description, i.type, i.unit,
                i.salePrice, i.purchasePrice, i.taxPercent, i.active);
    }

    public void update(Item i) {
        Sql.update(
                "UPDATE items SET sku=?, name=?, description=?, type=?, unit=?, sale_price=?, " +
                "purchase_price=?, tax_percent=? WHERE id=? AND tenant_id=?",
                i.sku, i.name, i.description, i.type, i.unit, i.salePrice,
                i.purchasePrice, i.taxPercent, i.id, Session.tenantId());
    }

    public void deactivate(long id) {
        Sql.update("UPDATE items SET active=false WHERE id=? AND tenant_id=?", id, Session.tenantId());
    }
}
