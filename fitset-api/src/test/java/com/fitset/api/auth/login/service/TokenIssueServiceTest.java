package com.fitset.api.auth.login.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
class TokenIssueServiceTest {

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    JwtProvider jwtProvider;

    @InjectMocks
    TokenIssueService tokenIssueService;

    @BeforeEach
    void setUp() {
        given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
        given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
        given(jwtProvider.createAccessToken(any())).willReturn("access-jwt");
        given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
    }

    @Nested
    class 사용자당_refresh_토큰은_하나만_유지한다 {

        @Test
        void 처음_발급이면_새로_저장한다() {
            // given
            UUID userId = UUID.randomUUID();
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            // when
            AuthToken issued = tokenIssueService.issue(userId);

            // then
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh-opaque");
            assertThat(issued.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(issued.accessToken()).isEqualTo("access-jwt");
        }

        @Test
        void 이미_있으면_저장하지_않고_회전한다() {
            // given
            UUID userId = UUID.randomUUID();
            RefreshToken existing =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            // when
            tokenIssueService.issue(userId);

            // then
            assertThat(existing.getTokenValue()).isEqualTo("refresh-opaque");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
        }
    }
}
