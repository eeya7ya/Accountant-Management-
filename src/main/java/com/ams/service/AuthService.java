package com.ams.service;

import com.ams.dao.TenantDao;
import com.ams.dao.UserDao;
import com.ams.domain.Role;
import com.ams.domain.Session;
import com.ams.domain.Tenant;
import com.ams.domain.User;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

public class AuthService {

    private final UserDao userDao = new UserDao();
    private final TenantDao tenantDao = new TenantDao();

    public Optional<User> login(String username, String password) {
        User u = userDao.findByUsernameAcrossTenants(username);
        boolean ok = u != null && BCrypt.checkpw(password, u.passwordHash);
        userDao.audit(username, u == null ? null : u.id, ok, null);
        if (!ok) return Optional.empty();
        userDao.touchLogin(u.id);
        Tenant t = tenantDao.byId(u.tenantId);
        Session.set(u, t);
        return Optional.of(u);
    }

    public void logout() { Session.clear(); }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(10));
    }

    public boolean canEdit() {
        User u = Session.user();
        return u != null && (u.role == Role.ADMIN || u.role == Role.ACCOUNTANT);
    }

    public boolean isAdmin() {
        User u = Session.user();
        return u != null && u.role == Role.ADMIN;
    }
}
