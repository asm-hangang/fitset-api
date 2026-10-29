package com.fitset.api.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.user.profile.UserProfileRepository;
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
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LikeFeedUseCaseTest {

    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedVisibilityService feedVisibilityService;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks LikeFeedUseCase likeFeedUseCase;

    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
    private final LikeFeedUseCase.Input input = new LikeFeedUseCase.Input(liker, feedId);

    @BeforeEach
    void setUp() {
        given(feedVisibilityService.getVisibleFeed(liker, feedId)).willReturn(feed);
    }

    @Nested
    class 사용자는_보이는_피드에_좋아요를_누를_수_있다 {

        @Test
        void 처음_누르면_좋아요를_저장하고_이벤트를_발행한다() {
            // given
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(false);

            // when
            likeFeedUseCase.execute(input);

            // then
            ArgumentCaptor<FeedLike> likeCaptor = ArgumentCaptor.forClass(FeedLike.class);
            verify(feedLikeRepository).save(likeCaptor.capture());
            assertThat(likeCaptor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(likeCaptor.getValue().getUserId()).isEqualTo(liker);
            verify(eventPublisher).publishEvent(new FeedLikedEvent(feed, liker));
        }

        @Test
        void 이미_눌렀으면_다시_저장하지_않고_이벤트도_발행하지_않는다() {
            // given
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(true);

            // when
            likeFeedUseCase.execute(input);

            // then
            verify(feedLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> likeFeedUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드면_FEED_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND))
                    .given(feedVisibilityService).getVisibleFeed(liker, feedId);

            assertThatThrownBy(() -> likeFeedUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }
    }
}
