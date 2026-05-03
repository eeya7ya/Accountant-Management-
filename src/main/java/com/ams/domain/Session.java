package com.ams.domain;

/** Per-process current user/tenant. */
public final class Session {
    private static volatile User user;
    private static volatile Tenant tenant;

    private Session() {}

    public static User user() { return user; }
    public static Tenant tenant() { return tenant; }
    public static long tenantId() { return tenant == null ? 0 : tenant.id; }
    public static Long userId() { return user == null ? null : user.id; }

    public static void set(User u, Tenant t) { user = u; tenant = t; }
    public static void clear() { user = null; tenant = null; }
}
