package com.blood.bloodlink.repository;

import com.blood.bloodlink.entity.BloodRequest;
import com.blood.bloodlink.enums.BloodType;
import com.blood.bloodlink.enums.UrgencyLevel;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    String VISIBLE = "r.status = com.blood.bloodlink.enums.RequestStatus.OPEN and r.moderatedHidden = false"
            + " and r.requester.accountStatus = com.blood.bloodlink.enums.AccountStatus.ACTIVE";
    String FILTERS = " and (:bloodType is null or r.bloodType = :bloodType)"
            + " and (:city is null or r.city = :city)"
            + " and (:urgencyLevel is null or r.urgencyLevel = :urgencyLevel)";
    String OWNED = "r.requester.id = :requesterId";

    @EntityGraph(attributePaths = "requester")
    @Query("select r from BloodRequest r where " + VISIBLE + FILTERS)
    Page<BloodRequest> search(BloodType bloodType, String city, UrgencyLevel urgencyLevel, Pageable pageable);

    @Query("select count(r) from BloodRequest r where " + VISIBLE + FILTERS)
    long countVisible(BloodType bloodType, String city, UrgencyLevel urgencyLevel);

    @Query("select r from BloodRequest r where " + OWNED + FILTERS)
    Page<BloodRequest> searchOwned(long requesterId, BloodType bloodType, String city, UrgencyLevel urgencyLevel,
                                   Pageable pageable);

    @Query("select count(r) from BloodRequest r where " + OWNED + FILTERS)
    long countOwned(long requesterId, BloodType bloodType, String city, UrgencyLevel urgencyLevel);

    @EntityGraph(attributePaths = "requester")
    @Query("select r from BloodRequest r where r.id = :id and (" + OWNED + " or (" + VISIBLE + "))")
    Optional<BloodRequest> findReadable(long id, long requesterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from BloodRequest r where r.id = :id and " + OWNED)
    Optional<BloodRequest> lockOwned(long id, long requesterId);

    @Query("select r.requester.id from BloodRequest r where r.id = :id")
    Optional<Long> findOwnerId(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from BloodRequest r where r.id = :id")
    Optional<BloodRequest> lockById(long id);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            update interactions set status = 'CANCELLED', updated_at = :updatedAt
            where blood_request_id = :requestId and status = 'PENDING'
            """, nativeQuery = true)
    int cancelPendingInteractions(long requestId, LocalDateTime updatedAt);
}
