package com.fitset.api.social.follow;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowedEvent;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class CreateFollowUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock UserReachabilityService userReachabilityService;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks CreateFollowUseCase createFollowUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    class 사용자는_다른_사용자를_팔로우할_수_있다 {

        @Test
        void 처음_팔로우하면_저장하고_팔로우_이벤트를_발행한다() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(false);
            given(followRepository.save(any(Follow.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            createFollowUseCase.execute(new CreateFollowUseCase.Input(me, target));

            // then
            verify(followRepository).save(any(Follow.class));
            verify(eventPublisher).publishEvent(any(FollowedEvent.class));
        }

        @Test
        void 이미_팔로우_중이면_다시_저장하지_않는다() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(true);

            // when
            createFollowUseCase.execute(new CreateFollowUseCase.Input(me, target));

            // then
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void 자기_자신이면_FOLLOW_SELF_NOT_ALLOWED_예외() {
            CreateFollowUseCase.Input input = new CreateFollowUseCase.Input(me, me);

            assertThatThrownBy(() -> createFollowUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
            verify(followRepository, never()).save(any());
        }

        @Test
        void 차단_관계면_팔로우하지_않는다() {
            // given
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userReachabilityService).getReachableProfile(me, target);
            CreateFollowUseCase.Input input = new CreateFollowUseCase.Input(me, target);

            // when & then
            assertThatThrownBy(() -> createFollowUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(me);

            assertThatThrownBy(() -> createFollowUseCase.execute(new CreateFollowUseCase.Input(me, target)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(followRepository, never()).save(any());
        }
    }
}
