package com.fitset.core.domain.auth.token;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByUserId(UUID userId);

    Optional<RefreshToken> findByTokenValue(String tokenValue);

    default RefreshToken getByTokenValue(String tokenValue) {
        return findByTokenValue(tokenValue)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID));
    }

    void deleteByUserId(UUID userId);
}
