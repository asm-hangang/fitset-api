package com.fitset.api.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.social.repository.BlockRepository;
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
class FeedVisibilityServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock BlockRepository blockRepository;
    @InjectMocks FeedVisibilityService feedVisibilityService;

    private final UUID author = UUID.randomUUID();
    private final UUID viewer = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();

    @Nested
    class 사용자에게_보이는_피드만_돌려준다 {

        @Test
        void 공개_피드면_그대로_돌려준다() {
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
        void 피드가_없으면_FEED_NOT_FOUND_예외() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedVisibilityService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 작성자와_차단_관계면_FEED_NOT_FOUND_예외() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(FeedFixture.benchFeed(author)));
            given(blockRepository.existsBetween(viewer, author)).willReturn(true);

            assertThatThrownBy(() -> feedVisibilityService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 남의_비공개_피드면_FEED_FORBIDDEN_예외() {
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
