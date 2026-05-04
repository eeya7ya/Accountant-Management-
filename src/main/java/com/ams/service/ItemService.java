package com.ams.service;

import com.ams.dao.ItemDao;
import com.ams.domain.Item;

import java.util.List;

public class ItemService {

    private final ItemDao dao = new ItemDao();

    public List<Item> list(String search) { return dao.list(search); }

    public void save(Item i) {
        if (i.name == null || i.name.isBlank()) throw new RuntimeException("Name is required");
        if (i.id == 0) i.id = dao.create(i); else dao.update(i);
    }

    public void deactivate(long id) { dao.deactivate(id); }
}
