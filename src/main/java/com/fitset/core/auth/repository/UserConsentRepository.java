package com.fitset.core.auth.repository;

import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserConsentRepository extends JpaRepository<UserConsent, UUID> {

    @Query(
            """
            select c from UserConsent c
            where c.userId = :userId
              and c.createdAt = (
                  select max(o.createdAt) from UserConsent o
                  where o.userId = c.userId and o.type = c.type)""")
    UserConsents findLatestByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("delete from UserConsent c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
