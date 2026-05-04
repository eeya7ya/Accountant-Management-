package com.ams.service;

import com.ams.dao.VendorDao;
import com.ams.domain.Vendor;

import java.util.List;

public class VendorService {

    private final VendorDao dao = new VendorDao();

    public List<Vendor> list(String search) { return dao.list(search); }

    public Vendor byId(long id) { return dao.byId(id); }

    public void save(Vendor v) {
        if (v.code == null || v.code.isBlank()) throw new RuntimeException("Code is required");
        if (v.name == null || v.name.isBlank()) throw new RuntimeException("Name is required");
        if (v.id == 0) v.id = dao.create(v); else dao.update(v);
    }

    public void deactivate(long id) { dao.deactivate(id); }
}
