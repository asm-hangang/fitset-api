package com.fitset.api.social.block;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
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
class CreateBlockUseCaseTest {

    @Mock BlockRepository blockRepository;
    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks CreateBlockUseCase createBlockUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    class 사용자는_다른_사용자를_차단할_수_있다 {

        @Test
        void 처음_차단하면_저장하고_양방향_팔로우_관계를_지운다() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(false);

            // when
            createBlockUseCase.execute(new CreateBlockUseCase.Input(me, target));

            // then
            verify(blockRepository).save(any(Block.class));
            verify(followRepository).deleteByFollowerIdAndFolloweeId(me, target);
            verify(followRepository).deleteByFollowerIdAndFolloweeId(target, me);
        }

        @Test
        void 이미_차단_중이면_다시_저장하지_않는다() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(true);

            // when
            createBlockUseCase.execute(new CreateBlockUseCase.Input(me, target));

            // then
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        void 자기_자신이면_BLOCK_SELF_NOT_ALLOWED_예외() {
            CreateBlockUseCase.Input input = new CreateBlockUseCase.Input(me, me);

            assertThatThrownBy(() -> createBlockUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        void 상대가_없으면_USER_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userProfileRepository).verifyExistsByUserId(target);

            assertThatThrownBy(() -> createBlockUseCase.execute(new CreateBlockUseCase.Input(me, target)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(blockRepository, never()).save(any());
        }
    }
}
