package com.blood.bloodlink.repository;

import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByClerkId(String clerkId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(long id);

    @Modifying(clearAutomatically = true)
    @Query("update User u set u.activeMode = :mode where u.clerkId = :subject and u.role = :role and u.accountStatus = :status")
    int changeMode(@Param("subject") String subject, @Param("mode") UserMode mode,
                   @Param("role") Role role, @Param("status") AccountStatus status);

    @Modifying(clearAutomatically = true)
    @Query("update User u set u.role = :target where u.id = :id and u.role = :source and u.accountStatus = :status")
    int promote(@Param("id") long id, @Param("source") Role source,
                @Param("target") Role target, @Param("status") AccountStatus status);
}
