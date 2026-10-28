package com.fitset.admin.social.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.fixture.social.FeedFixture;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminDeleteFeedUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock FeedDeletionService feedDeletionService;
    @InjectMocks AdminDeleteFeedUseCase adminDeleteFeedUseCase;

    private final UUID feedId = UUID.randomUUID();
    private final AdminDeleteFeedUseCase.Input input = new AdminDeleteFeedUseCase.Input(feedId);

    @Nested
    class 관리자는_누구의_피드든_삭제할_수_있다 {

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외이고_삭제하지_않는다() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminDeleteFeedUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedDeletionService, never()).deleteFeed(any());
        }

        @Test
        void 피드가_있으면_삭제한다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));

            adminDeleteFeedUseCase.execute(input);

            verify(feedDeletionService).deleteFeed(feed);
        }
    }
}
