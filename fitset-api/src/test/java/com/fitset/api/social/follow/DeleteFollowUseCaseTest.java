package com.fitset.api.social.follow;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteFollowUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks DeleteFollowUseCase deleteFollowUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    class 사용자는_팔로우를_취소할_수_있다 {

        @Test
        void 상대가_존재하면_팔로우_관계를_지운다() {
            deleteFollowUseCase.execute(new DeleteFollowUseCase.Input(me, target));

            verify(userProfileRepository).verifyExistsByUserId(target);
            verify(followRepository).deleteByFollowerIdAndFolloweeId(me, target);
        }

        @Test
        void 상대가_없으면_USER_NOT_FOUND_예외이고_지우지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userProfileRepository).verifyExistsByUserId(target);

            assertThatThrownBy(() -> deleteFollowUseCase.execute(new DeleteFollowUseCase.Input(me, target)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).deleteByFollowerIdAndFolloweeId(me, target);
        }
    }
}
