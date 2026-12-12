package com.blood.bloodlink.entity;

import com.blood.bloodlink.enums.InteractionStatus;
import com.blood.bloodlink.enums.InteractionType;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "interactions")
public class Interaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false, updatable = false)
    private User sender;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false, updatable = false)
    private User receiver;
    @Column(updatable = false)
    private Long bloodRequestId;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 12)
    private InteractionType type;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 9)
    private InteractionStatus status;
    @Column(updatable = false, length = 500)
    private String message;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected Interaction() {}

    public Interaction(User sender, User receiver, Long bloodRequestId, InteractionType type, String message) {
        this.sender = sender;
        this.receiver = receiver;
        this.bloodRequestId = bloodRequestId;
        this.type = type;
        this.status = InteractionStatus.PENDING;
        this.message = message;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.updatedAt = createdAt;
    }

    public Long getId() { return id; }
    public User getSender() { return sender; }
    public User getReceiver() { return receiver; }
    public Long getBloodRequestId() { return bloodRequestId; }
    public InteractionType getType() { return type; }
    public InteractionStatus getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
