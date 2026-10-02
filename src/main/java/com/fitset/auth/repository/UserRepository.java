package com.fitset.auth.repository;

import com.fitset.admin.dto.AdminUserSummaryResponse;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends Repository<SocialUser, UUID> {

    Optional<SocialUser> findById(UUID id);

    @Query("""
            select new com.fitset.admin.dto.AdminUserSummaryResponse(u.id, p.nickname, u.email, u.provider, u.createdAt)
            from SocialUser u left join UserProfile p on p.userId = u.id
            where :keyword is null
               or p.nickname like concat('%', :keyword, '%')
               or u.email like concat('%', :keyword, '%')
            order by u.createdAt desc, u.id desc""")
    Slice<AdminUserSummaryResponse> findPageByKeyword(@Param("keyword") String keyword, Pageable pageable);

    Optional<SocialUser> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    long count();

    SocialUser save(SocialUser user);

    void deleteById(UUID id);
}
