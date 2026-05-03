package com.ams.dao;

import com.ams.config.Database;

import java.sql.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Tiny JDBC helper to keep DAOs short and exception-safe. */
public final class Sql {

    private Sql() {}

    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    public static <T> List<T> list(String sql, RowMapper<T> mapper, Object... args) {
        try (Connection c = Database.conn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(mapper.map(rs));
                return out;
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static <T> T one(String sql, RowMapper<T> mapper, Object... args) {
        List<T> r = list(sql, mapper, args);
        return r.isEmpty() ? null : r.get(0);
    }

    public static int update(String sql, Object... args) {
        try (Connection c = Database.conn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            return ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static long insertReturningId(String sql, Object... args) {
        try (Connection c = Database.conn();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, args);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
                throw new SQLException("No generated key");
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static <T> T tx(Function<Connection, T> work) {
        try (Connection c = Database.conn()) {
            c.setAutoCommit(false);
            try {
                T r = work.apply(c);
                c.commit();
                return r;
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a instanceof LocalDate ld) ps.setDate(i + 1, Date.valueOf(ld));
            else if (a instanceof OffsetDateTime odt) ps.setObject(i + 1, odt);
            else if (a instanceof Enum<?> en) ps.setString(i + 1, en.name());
            else ps.setObject(i + 1, a);
        }
    }

    public static OffsetDateTime odt(ResultSet rs, String col) throws SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toInstant().atOffset(java.time.ZoneOffset.UTC);
    }
}
