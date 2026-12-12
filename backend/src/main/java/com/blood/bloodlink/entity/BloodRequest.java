package com.blood.bloodlink.entity;

import com.blood.bloodlink.dto.BloodRequestDto.RequestWrite;
import com.blood.bloodlink.enums.BloodType;
import com.blood.bloodlink.enums.RequestStatus;
import com.blood.bloodlink.enums.UrgencyLevel;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "blood_requests")
@DynamicUpdate
public class BloodRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false, updatable = false)
    private User requester;
    @Column(nullable = false, length = 120)
    private String title;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 6)
    private BloodType bloodType;
    @Column(nullable = false, length = 100)
    private String city;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 6)
    private UrgencyLevel urgencyLevel;
    @Column(length = 2000)
    private String description;
    @Column(length = 150)
    private String collectionCenter;
    @Column(length = 30)
    private String phone;
    @Column(length = 254)
    private String contactEmail;
    @Column(nullable = false)
    private boolean shareContact;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 9)
    private RequestStatus status;
    @Column(nullable = false, updatable = false)
    private boolean moderatedHidden;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected BloodRequest() {}

    public BloodRequest(User requester, RequestWrite values) {
        this.requester = requester;
        this.status = RequestStatus.OPEN;
        replace(values);
        this.createdAt = updatedAt;
    }

    public void replace(RequestWrite values) {
        title = values.title();
        bloodType = values.bloodType();
        city = values.city();
        urgencyLevel = values.urgencyLevel();
        description = values.description();
        collectionCenter = values.collectionCenter();
        phone = values.phone();
        contactEmail = values.contactEmail();
        shareContact = values.shareContact();
        touch();
    }

    public void finish(RequestStatus finalStatus) {
        status = finalStatus;
        touch();
    }

    private void touch() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() { return id; }
    public User getRequester() { return requester; }
    public String getTitle() { return title; }
    public BloodType getBloodType() { return bloodType; }
    public String getCity() { return city; }
    public UrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public String getDescription() { return description; }
    public String getCollectionCenter() { return collectionCenter; }
    public String getPhone() { return phone; }
    public String getContactEmail() { return contactEmail; }
    public boolean isShareContact() { return shareContact; }
    public RequestStatus getStatus() { return status; }
    public boolean isModeratedHidden() { return moderatedHidden; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
