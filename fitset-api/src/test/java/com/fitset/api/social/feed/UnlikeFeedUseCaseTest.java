package com.fitset.api.social.feed;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UnlikeFeedUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @InjectMocks UnlikeFeedUseCase unlikeFeedUseCase;

    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UnlikeFeedUseCase.Input input = new UnlikeFeedUseCase.Input(liker, feedId);

    @Nested
    class 사용자는_피드_좋아요를_취소할_수_있다 {

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외이고_지우지_않는다() {
            given(feedRepository.existsById(feedId)).willReturn(false);

            assertThatThrownBy(() -> unlikeFeedUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).deleteByFeedIdAndUserId(any(), any());
        }

        @Test
        void 피드가_있으면_내_좋아요를_지운다() {
            given(feedRepository.existsById(feedId)).willReturn(true);

            unlikeFeedUseCase.execute(input);

            verify(feedLikeRepository).deleteByFeedIdAndUserId(feedId, liker);
        }
    }
}
