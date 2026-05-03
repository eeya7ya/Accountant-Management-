package com.ams.domain;

import java.time.OffsetDateTime;

public class User {
    public long id;
    public long tenantId;
    public String username;
    public String passwordHash;
    public String fullName;
    public String email;
    public Role role;
    public boolean active = true;
    public OffsetDateTime lastLoginAt;
    public OffsetDateTime createdAt;
}
