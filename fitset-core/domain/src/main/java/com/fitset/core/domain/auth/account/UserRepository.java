package com.fitset.core.domain.auth.account;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.stats.DailySignup;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends Repository<SocialUser, UUID> {

    Optional<SocialUser> findById(UUID id);

    default SocialUser getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    @Query("""
            select u
            from SocialUser u left join UserProfile p on p.userId = u.id
            where :keyword is null
               or p.nickname like concat('%', :keyword, '%')
               or u.email like concat('%', :keyword, '%')
            order by u.createdAt desc, u.id desc""")
    Slice<SocialUser> findPageByKeyword(@Param("keyword") @Nullable String keyword, Pageable pageable);

    Optional<SocialUser> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    default SocialUser getByProviderAndProviderUserId(AuthProvider provider, String providerUserId) {
        return findByProviderAndProviderUserId(provider, providerUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    long count();

    @Query("""
            select new com.fitset.core.domain.stats.DailySignup(cast(u.createdAt + 9 hour as LocalDate), count(u))
            from SocialUser u
            where u.createdAt >= :since
            group by cast(u.createdAt + 9 hour as LocalDate)""")
    List<DailySignup> findDailySignupsSince(@Param("since") Instant since);

    SocialUser save(SocialUser user);

    void deleteById(UUID id);
}
