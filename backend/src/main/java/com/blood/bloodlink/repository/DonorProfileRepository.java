package com.blood.bloodlink.repository;

import com.blood.bloodlink.entity.DonorProfile;
import com.blood.bloodlink.enums.BloodType;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    String VISIBLE = "p.available = true and p.published = true and p.moderatedHidden = false"
            + " and p.user.accountStatus = com.blood.bloodlink.enums.AccountStatus.ACTIVE";
    String FILTERED = VISIBLE + " and (:bloodType is null or p.bloodType = :bloodType)"
            + " and (:city is null or p.city = :city)";

    @EntityGraph(attributePaths = "user")
    @Query("select p from DonorProfile p where " + FILTERED)
    Page<DonorProfile> search(BloodType bloodType, String city, Pageable pageable);

    @Query("select count(p) from DonorProfile p where " + FILTERED)
    long countVisible(BloodType bloodType, String city);

    @EntityGraph(attributePaths = "user")
    @Query("select p from DonorProfile p where p.userId = :userId and " + VISIBLE)
    Optional<DonorProfile> visible(long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from DonorProfile p where p.userId = :userId")
    Optional<DonorProfile> lockByUserId(long userId);
}
