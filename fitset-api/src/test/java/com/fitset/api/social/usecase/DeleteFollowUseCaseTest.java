package com.fitset.api.social.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
    }
}
