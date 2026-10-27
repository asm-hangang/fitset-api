package com.fitset.core.domain.auth.repository;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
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
            select u
            from SocialUser u left join UserProfile p on p.userId = u.id
            where :keyword is null
               or p.nickname like concat('%', :keyword, '%')
               or u.email like concat('%', :keyword, '%')
            order by u.createdAt desc, u.id desc""")
    Slice<SocialUser> findPageByKeyword(@Param("keyword") String keyword, Pageable pageable);

    Optional<SocialUser> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    long count();

    SocialUser save(SocialUser user);

    void deleteById(UUID id);
}
