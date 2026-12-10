package com.blood.bloodlink.entity;

import com.blood.bloodlink.dto.DonorDto.Write;
import com.blood.bloodlink.enums.BloodType;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "donor_profiles")
@DynamicUpdate
public class DonorProfile {
    @Id
    private Long userId;
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 6)
    private BloodType bloodType;
    @Column(nullable = false, length = 100)
    private String city;
    @Column(length = 30)
    private String phone;
    @Column(length = 254)
    private String contactEmail;
    private LocalDate lastDonationDate;
    private boolean shareContact;
    private boolean available;
    private boolean published;
    private boolean moderatedHidden;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected DonorProfile() {}

    public DonorProfile(User user, Write values) {
        this.user = user;
        this.published = true;
        replace(values);
        this.createdAt = updatedAt;
    }

    public void replace(Write values) {
        bloodType = values.bloodType();
        city = values.city();
        phone = values.phone();
        contactEmail = values.contactEmail();
        lastDonationDate = values.lastDonationDate();
        shareContact = values.shareContact();
        if (values.available() != null) available = values.available();
        touch();
    }

    public void changeAvailability(boolean value) {
        if (available != value) {
            available = value;
            touch();
        }
    }

    public void changeVisibility(boolean value) {
        if (published != value) {
            published = value;
            touch();
        }
    }

    private void touch() { updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS); }

    public Long getUserId() { return userId; }
    public User getUser() { return user; }
    public BloodType getBloodType() { return bloodType; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public String getContactEmail() { return contactEmail; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public boolean isShareContact() { return shareContact; }
    public boolean isAvailable() { return available; }
    public boolean isPublished() { return published; }
    public boolean isModeratedHidden() { return moderatedHidden; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
