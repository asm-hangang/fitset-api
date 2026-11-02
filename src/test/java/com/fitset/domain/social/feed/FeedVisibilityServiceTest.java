package com.fitset.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.domain.social.block.BlockRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 공개 범위 서비스")
class FeedVisibilityServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock BlockRepository blockRepository;
    @InjectMocks FeedVisibilityService feedVisibilityService;

    private final UUID author = UUID.randomUUID();
    private final UUID viewer = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();

    @Nested
    @DisplayName("보이는 피드를 조회할 때")
    class GetVisibleFeed {

        @Test
        @DisplayName("공개 피드면 그대로 돌려준다")
        void returnsFeedWhenPublic() {
            // given
            Feed feed = FeedFixture.benchFeed(author);
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
            given(blockRepository.existsBetween(viewer, author)).willReturn(false);

            // when
            Feed result = feedVisibilityService.getVisibleFeed(viewer, feedId);

            // then
            assertThat(result).isSameAs(feed);
        }

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedVisibilityService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenBlockedWithAuthor() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(FeedFixture.benchFeed(author)));
            given(blockRepository.existsBetween(viewer, author)).willReturn(true);

            assertThatThrownBy(() -> feedVisibilityService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenOthersPrivate() {
            given(feedRepository.findById(feedId))
                    .willReturn(Optional.of(FeedFixture.benchFeed(author, FeedVisibility.PRIVATE, false)));
            given(blockRepository.existsBetween(viewer, author)).willReturn(false);

            assertThatThrownBy(() -> feedVisibilityService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }
    }
}
