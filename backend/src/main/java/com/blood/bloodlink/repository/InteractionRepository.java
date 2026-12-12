package com.blood.bloodlink.repository;

import com.blood.bloodlink.entity.Interaction;
import com.blood.bloodlink.enums.InteractionStatus;
import com.blood.bloodlink.enums.InteractionType;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InteractionRepository extends JpaRepository<Interaction, Long> {
    interface Participants {
        long getSenderId();
        long getReceiverId();
        Long getBloodRequestId();
        InteractionType getType();
    }

    @EntityGraph(attributePaths = {"sender", "receiver"})
    Page<Interaction> findBySenderId(long senderId, Pageable pageable);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    Page<Interaction> findByReceiverId(long receiverId, Pageable pageable);

    long countBySenderId(long senderId);
    long countByReceiverId(long receiverId);

    @Query("""
            select i.sender.id as senderId, i.receiver.id as receiverId, i.bloodRequestId as bloodRequestId,
                   i.type as type
            from Interaction i where i.id = :id and (i.sender.id = :actorId or i.receiver.id = :actorId)
            """)
    Optional<Participants> findParticipants(long id, long actorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Interaction i where i.id = :id")
    Optional<Interaction> lockById(long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Interaction i set i.status = :status, i.updatedAt = :updatedAt
            where i.id = :id and i.status = com.blood.bloodlink.enums.InteractionStatus.PENDING
            """)
    int finishPending(long id, InteractionStatus status, Instant updatedAt);
}
