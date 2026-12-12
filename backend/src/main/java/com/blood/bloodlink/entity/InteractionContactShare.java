package com.blood.bloodlink.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "interaction_contact_shares")
public class InteractionContactShare {
    @Embeddable
    public record Key(Long interactionId, Long userId) implements Serializable {}

    @EmbeddedId
    private Key key;
    @Column(length = 30)
    private String phone;
    @Column(length = 254)
    private String contactEmail;
    @Column(nullable = false)
    private Instant updatedAt;

    protected InteractionContactShare() {}

    public InteractionContactShare(Key key, String phone, String contactEmail) {
        this.key = key;
        replace(phone, contactEmail);
    }

    public void replace(String phone, String contactEmail) {
        this.phone = phone;
        this.contactEmail = contactEmail;
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Key getKey() { return key; }
    public String getPhone() { return phone; }
    public String getContactEmail() { return contactEmail; }
}
