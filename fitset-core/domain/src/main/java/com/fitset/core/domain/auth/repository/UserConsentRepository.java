package com.fitset.core.domain.auth.repository;

import com.fitset.core.domain.auth.UserConsent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserConsentRepository extends Repository<UserConsent, UUID> {

    @Query("""
            select c from UserConsent c
            where c.userId = :userId
              and c.createdAt = (
                  select max(o.createdAt) from UserConsent o
                  where o.userId = c.userId and o.type = c.type)""")
    List<UserConsent> findLatestByUserId(@Param("userId") UUID userId);

    boolean existsByUserIdAndVersion(UUID userId, String version);

    List<UserConsent> saveAll(Iterable<UserConsent> consents);

    @Modifying
    @Query("delete from UserConsent c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
