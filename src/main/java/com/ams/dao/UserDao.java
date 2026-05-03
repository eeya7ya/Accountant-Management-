package com.ams.dao;

import com.ams.domain.Role;
import com.ams.domain.User;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

public class UserDao {

    public static final Sql.RowMapper<User> MAP = (ResultSet rs) -> {
        User u = new User();
        u.id = rs.getLong("id");
        u.tenantId = rs.getLong("tenant_id");
        u.username = rs.getString("username");
        u.passwordHash = rs.getString("password_hash");
        u.fullName = rs.getString("full_name");
        u.email = rs.getString("email");
        u.role = Role.valueOf(rs.getString("role"));
        u.active = rs.getBoolean("active");
        u.lastLoginAt = Sql.odt(rs, "last_login_at");
        u.createdAt = Sql.odt(rs, "created_at");
        return u;
    };

    public User findByUsername(long tenantId, String username) {
        return Sql.one("SELECT * FROM users WHERE tenant_id=? AND username=? AND active=true",
                MAP, tenantId, username);
    }

    public User findByUsernameAcrossTenants(String username) {
        return Sql.one("SELECT * FROM users WHERE username=? AND active=true LIMIT 1", MAP, username);
    }

    public List<User> findAll(long tenantId) {
        return Sql.list("SELECT * FROM users WHERE tenant_id=? ORDER BY username", MAP, tenantId);
    }

    public long create(User u) {
        return Sql.insertReturningId(
                "INSERT INTO users(tenant_id,username,password_hash,full_name,email,role,active) " +
                "VALUES (?,?,?,?,?,?,?)",
                u.tenantId, u.username, u.passwordHash, u.fullName, u.email, u.role.name(), u.active);
    }

    public void touchLogin(long id) {
        Sql.update("UPDATE users SET last_login_at=? WHERE id=?", OffsetDateTime.now(), id);
    }

    public void audit(String username, Long userId, boolean success, String ip) {
        Sql.update("INSERT INTO login_audit(user_id, username, success, ip) VALUES (?,?,?,?)",
                userId, username, success, ip);
    }
}
