package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("토큰 발급")
class TokenIssuerTest {

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    JwtProvider jwtProvider;

    @InjectMocks
    TokenIssuer tokenIssuer;

    @BeforeEach
    void setUp() {
        given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
        given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
        given(jwtProvider.createAccessToken(any())).willReturn("access-jwt");
        given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
    }

    @Nested
    @DisplayName("토큰을 발급할 때")
    class Issue {

        @Test
        @DisplayName("처음 발급이면 새로 저장한다")
        void savesNewWhenFirstIssue() {
            // given
            UUID userId = UUID.randomUUID();
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            // when
            AuthToken issued = tokenIssuer.issue(userId);

            // then
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh-opaque");
            assertThat(issued.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(issued.accessToken()).isEqualTo("access-jwt");
        }

        @Test
        @DisplayName("이미 있으면 저장하지 않고 회전한다")
        void rotatesWithoutSavingWhenExists() {
            // given
            UUID userId = UUID.randomUUID();
            RefreshToken existing =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            // when
            tokenIssuer.issue(userId);

            // then
            assertThat(existing.getTokenValue()).isEqualTo("refresh-opaque");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
        }
    }
}
