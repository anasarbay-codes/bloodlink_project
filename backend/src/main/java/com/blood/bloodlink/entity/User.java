package com.blood.bloodlink.entity;

import com.blood.bloodlink.enums.*;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "clerk_id", nullable = false, unique = true, length = 191, updatable = false)
    private String clerkId;
    @Column(nullable = false, length = 120)
    private String displayName;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Column(nullable = false, length = 10)
    private Role role;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Column(nullable = false, length = 12)
    private UserMode activeMode;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Column(nullable = false, length = 12)
    private AccountStatus accountStatus;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {}

    public User(String clerkId, String displayName, UserMode mode) {
        this.clerkId = clerkId;
        this.displayName = displayName;
        this.role = Role.USER;
        this.activeMode = mode;
        this.accountStatus = AccountStatus.ACTIVE;
        this.createdAt = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    }

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
    public Role getRole() { return role; }
    public UserMode getActiveMode() { return activeMode; }
    public AccountStatus getAccountStatus() { return accountStatus; }
    public Instant getCreatedAt() { return createdAt; }
}
