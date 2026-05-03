package com.ams.service;

import com.ams.config.AppConfig;
import com.ams.dao.ClientDao;
import com.ams.domain.Client;
import com.ams.domain.Session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ClientService {

    private final ClientDao dao = new ClientDao();

    public List<Client> list(String search) {
        return dao.findAll(Session.tenantId(), search);
    }

    public Client byId(long id) { return dao.byId(id); }

    public Client save(Client c) {
        c.tenantId = Session.tenantId();
        if (c.folderPath == null || c.folderPath.isBlank()) {
            c.folderPath = clientFolder(c.code).toString();
        }
        ensureFolder(c.folderPath);
        if (c.id == 0) {
            c.id = dao.create(c);
        } else {
            dao.update(c);
        }
        return c;
    }

    public void deactivate(long id) { dao.deactivate(id); }

    public Path clientFolder(String code) {
        String root = AppConfig.get().s("storage.root", "./client-data");
        return Path.of(root, "tenant-" + Session.tenantId(), safe(code));
    }

    public Path attachmentFolder(Client c) {
        Path p = c.folderPath != null ? Path.of(c.folderPath) : clientFolder(c.code);
        ensureFolder(p.toString());
        return p;
    }

    private static String safe(String s) {
        if (s == null) return "client";
        return s.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static void ensureFolder(String path) {
        try { Files.createDirectories(Path.of(path)); }
        catch (IOException e) { throw new RuntimeException(e); }
    }
}
